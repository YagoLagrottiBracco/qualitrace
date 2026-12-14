"""Tests for docs_check.

Run from the repository root with ``task test:unit``, or directly:

    uv run --no-project python -m unittest discover --start-directory scripts --pattern 'test_*.py'
"""

from __future__ import annotations

import contextlib
import io
import tempfile
import textwrap
import unittest
from pathlib import Path

import docs_check
from docs_check import Problem

ADR_INDEX = "docs/architecture/adr/README.md"
GLOSSARY = "docs/domain/glossary.md"


class DocsTestCase(unittest.TestCase):
    """Gives each test an empty repository root in a temporary directory."""

    def setUp(self) -> None:
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)

    def write(self, relative: str, content: str) -> None:
        path = self.root / relative
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(textwrap.dedent(content).lstrip("\n"), encoding="utf-8")


class SlugifyTest(unittest.TestCase):
    def test_slug_keeps_accented_letters_and_drops_punctuation(self) -> None:
        self.assertEqual(
            docs_check.slugify("Não conformidade (NC) — fluxo"),
            "não-conformidade-nc--fluxo",
        )

    def test_slug_ignores_code_and_emphasis_markers(self) -> None:
        self.assertEqual(docs_check.slugify("The `Lot` **aggregate**"), "the-lot-aggregate")

    def test_slug_keeps_only_the_text_of_links(self) -> None:
        self.assertEqual(
            docs_check.slugify("See [ADR-0001](0001-x.md) first"),
            "see-adr-0001-first",
        )


class LinkCheckTest(DocsTestCase):
    def test_broken_relative_link_is_reported_with_its_line(self) -> None:
        self.write(
            "README.md",
            """
            # Title

            See [the guide](docs/guide.md).
            """,
        )
        self.assertEqual(
            docs_check.check_links(self.root),
            [Problem("README.md", 3, "broken link: docs/guide.md")],
        )

    def test_existing_relative_link_passes(self) -> None:
        self.write("README.md", "See [the guide](docs/guide.md).\n")
        self.write("docs/guide.md", "# Guide\n")
        self.assertEqual(docs_check.check_links(self.root), [])

    def test_link_to_a_directory_passes(self) -> None:
        self.write("README.md", "See [the docs](docs/).\n")
        self.write("docs/guide.md", "# Guide\n")
        self.assertEqual(docs_check.check_links(self.root), [])

    def test_link_is_resolved_from_the_folder_of_its_file(self) -> None:
        self.write("docs/a/one.md", "[two](../b/two.md)\n")
        self.write("docs/b/two.md", "# Two\n")
        self.assertEqual(docs_check.check_links(self.root), [])

    def test_root_relative_link_is_resolved_from_the_repository_root(self) -> None:
        self.write("docs/a/one.md", "[license](/LICENSE)\n")
        self.write("LICENSE", "MIT\n")
        self.assertEqual(docs_check.check_links(self.root), [])

    def test_encoded_spaces_are_decoded(self) -> None:
        self.write("README.md", "[notes](my%20notes.md)\n")
        self.write("my notes.md", "# Notes\n")
        self.assertEqual(docs_check.check_links(self.root), [])

    def test_link_leaving_the_repository_is_reported(self) -> None:
        self.write("README.md", "[outside](../outside.md)\n")
        self.assertEqual(
            docs_check.check_links(self.root),
            [Problem("README.md", 1, "link leaves the repository: ../outside.md")],
        )

    def test_missing_anchor_in_another_file_is_reported(self) -> None:
        self.write("README.md", "[lot](docs/glossary.md#lot)\n")
        self.write("docs/glossary.md", "# Glossary\n\n## Batch\n")
        self.assertEqual(
            docs_check.check_links(self.root),
            [Problem("README.md", 1, "missing anchor: docs/glossary.md#lot")],
        )

    def test_existing_anchor_in_another_file_passes(self) -> None:
        self.write("README.md", "[lot](docs/glossary.md#lot)\n")
        self.write("docs/glossary.md", "# Glossary\n\n## Lot\n")
        self.assertEqual(docs_check.check_links(self.root), [])

    def test_anchor_in_the_same_file_uses_github_slugs(self) -> None:
        self.write(
            "README.md",
            """
            [flow](#não-conformidade-nc--fluxo)

            ## Não conformidade (NC) — fluxo
            """,
        )
        self.assertEqual(docs_check.check_links(self.root), [])

    def test_repeated_headings_get_numbered_anchors(self) -> None:
        self.write(
            "README.md",
            """
            [second notes](#notes-1)

            ## Notes

            ## Notes
            """,
        )
        self.assertEqual(docs_check.check_links(self.root), [])

    def test_html_anchor_is_a_valid_target(self) -> None:
        self.write("README.md", '[custom](#custom)\n\n<a id="custom"></a>\n')
        self.assertEqual(docs_check.check_links(self.root), [])

    def test_links_in_code_blocks_and_inline_code_are_ignored(self) -> None:
        self.write(
            "README.md",
            """
            ```markdown
            [broken](missing.md)
            ```

            Write `[broken](missing.md)` to link a file.
            """,
        )
        self.assertEqual(docs_check.check_links(self.root), [])

    def test_external_links_are_not_checked(self) -> None:
        self.write(
            "README.md",
            "[site](https://example.com/missing) and [mail](mailto:team@example.com)\n",
        )
        self.assertEqual(docs_check.check_links(self.root), [])

    def test_reference_definitions_and_html_sources_are_checked(self) -> None:
        self.write(
            "README.md",
            """
            See the [guide][g].

            [g]: docs/guide.md

            <img src="img/logo.png" alt="Logo">
            """,
        )
        self.assertEqual(
            docs_check.check_links(self.root),
            [
                Problem("README.md", 3, "broken link: docs/guide.md"),
                Problem("README.md", 5, "broken link: img/logo.png"),
            ],
        )

    def test_link_wrapping_an_image_checks_both_targets(self) -> None:
        self.write("README.md", "[![Logo](img/logo.png)](docs/missing.md)\n")
        self.write("img/logo.png", "not really a PNG")
        self.assertEqual(
            docs_check.check_links(self.root),
            [Problem("README.md", 1, "broken link: docs/missing.md")],
        )

    def test_files_in_ignored_directories_are_skipped(self) -> None:
        self.write("node_modules/package/README.md", "[broken](missing.md)\n")
        self.assertEqual(docs_check.check_links(self.root), [])


class AdrCheckTest(DocsTestCase):
    def write_adr(self, name: str, status: str | None = "accepted") -> None:
        front_matter = "" if status is None else f"---\nstatus: {status}\ndate: 2026-12-14\n---\n\n"
        self.write(f"docs/architecture/adr/{name}", f"{front_matter}# {name}\n")

    def test_adr_with_valid_status_listed_in_the_index_passes(self) -> None:
        self.write_adr("0001-first.md")
        self.write(ADR_INDEX, "- [ADR-0001](0001-first.md)\n")
        self.assertEqual(docs_check.check_adrs(self.root), [])

    def test_adr_without_status_is_reported(self) -> None:
        self.write_adr("0001-first.md", status=None)
        self.write(ADR_INDEX, "- [ADR-0001](0001-first.md)\n")
        self.assertEqual(
            docs_check.check_adrs(self.root),
            [Problem("docs/architecture/adr/0001-first.md", 1, "missing status in front matter")],
        )

    def test_status_after_other_front_matter_keys_is_found(self) -> None:
        self.write(
            "docs/architecture/adr/0001-first.md",
            "---\ndate: 2026-12-14\nstatus: accepted\n---\n\n# First\n",
        )
        self.write(ADR_INDEX, "- [ADR-0001](0001-first.md)\n")
        self.assertEqual(docs_check.check_adrs(self.root), [])

    def test_status_outside_the_front_matter_is_not_read(self) -> None:
        self.write(
            "docs/architecture/adr/0001-first.md",
            "---\ndate: 2026-12-14\n---\n\nstatus: accepted\n",
        )
        self.write(ADR_INDEX, "- [ADR-0001](0001-first.md)\n")
        self.assertEqual(
            docs_check.check_adrs(self.root),
            [Problem("docs/architecture/adr/0001-first.md", 1, "missing status in front matter")],
        )

    def test_adr_with_unknown_status_is_reported_at_the_status_line(self) -> None:
        self.write_adr("0001-first.md", status="approved")
        self.write(ADR_INDEX, "- [ADR-0001](0001-first.md)\n")
        self.assertEqual(
            docs_check.check_adrs(self.root),
            [Problem("docs/architecture/adr/0001-first.md", 2, "invalid status: approved")],
        )

    def test_superseded_status_naming_the_new_adr_passes(self) -> None:
        self.write_adr("0001-first.md", status="superseded by ADR-0002")
        self.write_adr("0002-second.md")
        self.write(ADR_INDEX, "- [ADR-0001](0001-first.md)\n- [ADR-0002](0002-second.md)\n")
        self.assertEqual(docs_check.check_adrs(self.root), [])

    def test_adr_missing_from_the_index_is_reported(self) -> None:
        self.write_adr("0001-first.md")
        self.write(ADR_INDEX, "# Decisions\n")
        self.assertEqual(
            docs_check.check_adrs(self.root),
            [Problem(ADR_INDEX, 1, "ADR not listed in index: 0001-first.md")],
        )

    def test_missing_index_is_reported_when_adrs_exist(self) -> None:
        self.write_adr("0001-first.md")
        self.assertEqual(
            docs_check.check_adrs(self.root),
            [Problem(ADR_INDEX, 0, "ADR index not found")],
        )

    def test_template_is_not_treated_as_an_adr(self) -> None:
        self.write("docs/architecture/adr/template.md", "---\nstatus: {status}\n---\n")
        self.write(ADR_INDEX, "# Decisions\n")
        self.assertEqual(docs_check.check_adrs(self.root), [])


class GlossaryCheckTest(DocsTestCase):
    @staticmethod
    def entries(*terms: str) -> str:
        return "".join(f"- **{term}** (Termo): Definition of {term}.\n" for term in terms)

    def test_glossary_with_enough_entries_and_mandatory_terms_passes(self) -> None:
        self.write(GLOSSARY, "# Glossary\n\n" + self.entries("Lot", "Recall", "Plant"))
        self.assertEqual(
            docs_check.check_glossary(self.root, min_terms=3, mandatory=["Lot", "Recall"]),
            [],
        )

    def test_glossary_below_the_minimum_is_reported(self) -> None:
        self.write(GLOSSARY, self.entries("Lot"))
        self.assertEqual(
            docs_check.check_glossary(self.root, min_terms=2, mandatory=[]),
            [Problem(GLOSSARY, 1, "glossary entries: 1; at least 2 are required")],
        )

    def test_missing_mandatory_term_is_reported(self) -> None:
        self.write(GLOSSARY, self.entries("Lot"))
        self.assertEqual(
            docs_check.check_glossary(self.root, min_terms=1, mandatory=["Lot", "Recall"]),
            [Problem(GLOSSARY, 1, "mandatory term missing: Recall")],
        )

    def test_duplicate_term_is_reported_ignoring_case(self) -> None:
        self.write(GLOSSARY, self.entries("Lot", "lot"))
        self.assertEqual(
            docs_check.check_glossary(self.root, min_terms=1, mandatory=[]),
            [Problem(GLOSSARY, 2, "duplicate term: lot")],
        )

    def test_malformed_entry_is_reported(self) -> None:
        self.write(GLOSSARY, "- **Lot**: an entry without the Portuguese synonym.\n")
        self.assertEqual(
            docs_check.check_glossary(self.root, min_terms=0, mandatory=[]),
            [Problem(GLOSSARY, 1, "malformed entry, expected: - **Term** (Português): definition")],
        )

    def test_entries_inside_code_blocks_are_not_counted(self) -> None:
        self.write(
            GLOSSARY,
            "```\n- **Example** (Exemplo): shown as code.\n```\n" + self.entries("Lot"),
        )
        self.assertEqual(
            docs_check.check_glossary(self.root, min_terms=2, mandatory=[]),
            [Problem(GLOSSARY, 1, "glossary entries: 1; at least 2 are required")],
        )

    def test_missing_glossary_is_reported(self) -> None:
        self.assertEqual(
            docs_check.check_glossary(self.root),
            [Problem(GLOSSARY, 0, "glossary not found")],
        )


class MainTest(DocsTestCase):
    def run_main(self) -> tuple[int, str]:
        output = io.StringIO()
        with contextlib.redirect_stdout(output):
            code = docs_check.main(["--root", str(self.root)])
        return code, output.getvalue()

    def write_valid_glossary(self) -> None:
        terms = [*docs_check.MANDATORY_GLOSSARY_TERMS, *(f"Extra Term {n}" for n in range(30))]
        self.write(GLOSSARY, "".join(f"- **{term}** (Termo): Definition.\n" for term in terms))

    def test_valid_documentation_exits_with_zero_and_a_summary(self) -> None:
        self.write_valid_glossary()
        self.write("README.md", "See the [glossary](docs/domain/glossary.md).\n")
        code, output = self.run_main()
        self.assertEqual(code, 0)
        self.assertIn("docs:check passed", output)

    def test_invalid_documentation_exits_with_one_and_lists_each_problem(self) -> None:
        self.write_valid_glossary()
        self.write("README.md", "[missing](missing.md)\n")
        code, output = self.run_main()
        self.assertEqual(code, 1)
        self.assertIn("README.md:1: broken link: missing.md", output)


if __name__ == "__main__":
    unittest.main()
