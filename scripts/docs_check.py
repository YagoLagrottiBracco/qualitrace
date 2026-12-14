#!/usr/bin/env python3
# /// script
# requires-python = ">=3.12"
# dependencies = []
# ///
"""Check the repository documentation (run by ``task docs:check``).

Checks:

* relative links and anchors in Markdown files resolve;
* every ADR has a valid ``status`` in its front matter and is listed in the ADR index;
* the glossary has enough well-formed entries, no duplicates and every mandatory term.

The script uses the standard library only, so it runs before any project toolchain exists.
External links are not fetched: the check stays offline and deterministic.
"""

from __future__ import annotations

import argparse
import os
import re
from collections.abc import Iterator, Sequence
from dataclasses import dataclass
from pathlib import Path
from urllib.parse import unquote

GLOSSARY_PATH = "docs/domain/glossary.md"
ADR_DIR = "docs/architecture/adr"
ADR_INDEX = f"{ADR_DIR}/README.md"

# Mandatory glossary terms from the master prompt, section 2.3.
MANDATORY_GLOSSARY_TERMS: tuple[str, ...] = (
    "Lot",
    "Production Step",
    "Genealogy",
    "Quarantine",
    "Release",
    "Recall",
    "Inspection Template",
    "Critical Item",
    "Nonconformity",
    "Corrective Action / CAPA",
    "Effectiveness Check",
    "SOP",
    "Chunk",
    "Citation",
    "Severity",
)

# Generated or third-party content: links there are not ours to fix.
IGNORED_DIRS = frozenset(
    {
        ".angular",
        ".git",
        ".gradle",
        ".idea",
        ".mypy_cache",
        ".pytest_cache",
        ".ruff_cache",
        ".venv",
        "__pycache__",
        "build",
        "coverage",
        "dist",
        "mutants",
        "node_modules",
        "playwright-report",
        "storybook-static",
        "test-results",
    }
)
EXTERNAL_PREFIXES = ("http://", "https://", "mailto:", "tel:", "ftp://", "data:", "//")

FENCE = re.compile(r"^ {0,3}(`{3,}|~{3,})")
INLINE_CODE = re.compile(r"(`+).+?\1")
# Matches the "](target)" part of inline links and images. Looking only at
# this part, and not at the link text, also catches the outer target of
# links that wrap an image, such as badges: [![alt](image)](target).
INLINE_LINK = re.compile(r"\]\(\s*<?([^)\s>]+)>?(?:\s+[\"'(][^)]*)?\s*\)")
REFERENCE_DEFINITION = re.compile(r"^ {0,3}\[[^\]]+\]:\s*<?([^\s>]+)>?")
HTML_TARGET = re.compile(
    r"""<(?:a|img|source)\b[^>]*?\b(?:href|src)\s*=\s*["']([^"']+)["']""", re.IGNORECASE
)
HTML_ANCHOR = re.compile(r"""<a\b[^>]*?\b(?:id|name)\s*=\s*["']([^"']+)["']""", re.IGNORECASE)
HEADING = re.compile(r"^ {0,3}#{1,6}\s+(.*?)(?:\s+#+)?\s*$")
LINK_TEXT = re.compile(r"!?\[([^\]]*)\]\([^)]*\)")
HTML_TAG = re.compile(r"<[^>]+>")
NOT_SLUG_CHARACTER = re.compile(r"[^\w\- ]")
ADR_FILE = re.compile(r"^\d{4}-[a-z0-9-]+\.md$")
VALID_STATUS = re.compile(
    r"^(proposed|accepted|rejected|deprecated|superseded by \[?ADR-\d{4}\b.*)$"
)
GLOSSARY_ENTRY = re.compile(
    r"^- \*\*(?P<term>[^*]+)\*\* \((?P<synonym>[^)]+)\): (?P<definition>\S.*)$"
)
MALFORMED_ENTRY = "malformed entry, expected: - **Term** (Português): definition"


@dataclass(frozen=True, order=True)
class Problem:
    """A documentation problem. Line 0 means the file itself is missing."""

    path: str
    line: int
    message: str

    def __str__(self) -> str:
        return f"{self.path}:{self.line}: {self.message}"


def slugify(heading: str) -> str:
    """Return the anchor GitHub generates for a Markdown heading."""
    text = LINK_TEXT.sub(r"\1", heading)
    text = HTML_TAG.sub("", text)
    text = text.replace("`", "").replace("*", "")
    text = NOT_SLUG_CHARACTER.sub("", text.strip().lower())
    return text.replace(" ", "-")


def check_links(root: Path) -> list[Problem]:
    """Report relative links and anchors that do not resolve."""
    root = root.resolve()
    anchors_by_file: dict[Path, set[str]] = {}
    problems: list[Problem] = []
    for path in _markdown_files(root):
        relative = path.relative_to(root).as_posix()
        for line_number, target in _links(path.read_text(encoding="utf-8")):
            message = _check_target(root, path, target, anchors_by_file)
            if message is not None:
                problems.append(Problem(relative, line_number, message))
    return sorted(problems)


def check_adrs(root: Path) -> list[Problem]:
    """Report ADRs without a valid status and ADRs missing from the index."""
    adrs = _adr_files(root)
    problems: list[Problem] = []
    for adr in adrs:
        relative = f"{ADR_DIR}/{adr.name}"
        status = _front_matter_status(adr.read_text(encoding="utf-8"))
        if status is None:
            problems.append(Problem(relative, 1, "missing status in front matter"))
        elif not VALID_STATUS.match(status[1]):
            problems.append(Problem(relative, status[0], f"invalid status: {status[1]}"))
    if adrs:
        problems.extend(_check_adr_index(root, adrs))
    return sorted(problems)


def check_glossary(
    root: Path,
    min_terms: int = 30,
    mandatory: Sequence[str] = MANDATORY_GLOSSARY_TERMS,
) -> list[Problem]:
    """Report a glossary that is missing, too small, malformed or without mandatory terms."""
    path = root / GLOSSARY_PATH
    if not path.is_file():
        return [Problem(GLOSSARY_PATH, 0, "glossary not found")]
    problems: list[Problem] = []
    terms: set[str] = set()
    for line_number, line in _content_lines(path.read_text(encoding="utf-8")):
        if not line.startswith("- **"):
            continue
        entry = GLOSSARY_ENTRY.match(line)
        if entry is None:
            problems.append(Problem(GLOSSARY_PATH, line_number, MALFORMED_ENTRY))
            continue
        term = entry.group("term").strip()
        if term.casefold() in terms:
            problems.append(Problem(GLOSSARY_PATH, line_number, f"duplicate term: {term}"))
            continue
        terms.add(term.casefold())
    if len(terms) < min_terms:
        problems.append(
            Problem(
                GLOSSARY_PATH,
                1,
                f"glossary entries: {len(terms)}; at least {min_terms} are required",
            )
        )
    problems.extend(
        Problem(GLOSSARY_PATH, 1, f"mandatory term missing: {term}")
        for term in mandatory
        if term.casefold() not in terms
    )
    return sorted(problems)


def main(argv: Sequence[str] | None = None) -> int:
    """Run every check, print the problems and return the exit code."""
    parser = argparse.ArgumentParser(description="Check the repository documentation.")
    parser.add_argument(
        "--root",
        type=Path,
        default=Path(__file__).resolve().parent.parent,
        help="repository root (default: the parent of the scripts folder)",
    )
    parser.add_argument(
        "--min-glossary-terms",
        type=int,
        default=30,
        help="minimum number of glossary entries (default: 30)",
    )
    args = parser.parse_args(argv)
    root: Path = args.root.resolve()

    problems = sorted(
        [*check_links(root), *check_adrs(root), *check_glossary(root, args.min_glossary_terms)]
    )
    for problem in problems:
        print(problem)
    if problems:
        print(f"docs:check failed: {len(problems)} problem(s)")
        return 1
    print(f"docs:check passed: {_summary(root)}")
    return 0


def _content_lines(text: str) -> Iterator[tuple[int, str]]:
    """Yield (line number, line) for every line outside fenced code blocks."""
    fence: str | None = None
    for line_number, line in enumerate(text.splitlines(), start=1):
        if fence is None:
            opening = FENCE.match(line)
            if opening:
                fence = opening.group(1)
                continue
            yield line_number, line
        else:
            stripped = line.strip()
            if stripped and set(stripped) == {fence[0]} and len(stripped) >= len(fence):
                fence = None


def _links(text: str) -> Iterator[tuple[int, str]]:
    """Yield (line number, target) for inline, reference and HTML links outside code."""
    for line_number, line in _content_lines(text):
        prose = INLINE_CODE.sub(" ", line)
        for pattern in (INLINE_LINK, HTML_TARGET):
            for match in pattern.finditer(prose):
                yield line_number, match.group(1)
        definition = REFERENCE_DEFINITION.match(prose)
        if definition:
            yield line_number, definition.group(1)


def _anchors(text: str) -> set[str]:
    """Return the anchors of a Markdown file: heading slugs and explicit HTML anchors."""
    anchors: set[str] = set()
    occurrences: dict[str, int] = {}
    for _, line in _content_lines(text):
        heading = HEADING.match(line)
        if heading:
            slug = slugify(heading.group(1))
            count = occurrences.get(slug, 0)
            anchors.add(slug if count == 0 else f"{slug}-{count}")
            occurrences[slug] = count + 1
        anchors.update(HTML_ANCHOR.findall(line))
    return anchors


def _check_target(
    root: Path, source: Path, target: str, anchors_by_file: dict[Path, set[str]]
) -> str | None:
    """Return a problem message for a link target, or None when it resolves."""
    if target.startswith(EXTERNAL_PREFIXES):
        return None
    path_part, _, anchor = target.partition("#")
    path_part = unquote(path_part.split("?", 1)[0])
    resolved = source
    if path_part:
        base = root if path_part.startswith("/") else source.parent
        resolved = (base / path_part.lstrip("/")).resolve()
        if not resolved.is_relative_to(root):
            return f"link leaves the repository: {target}"
        if not resolved.exists():
            return f"broken link: {target}"
    if anchor and resolved.is_file() and resolved.suffix.lower() == ".md":
        if resolved not in anchors_by_file:
            anchors_by_file[resolved] = _anchors(resolved.read_text(encoding="utf-8"))
        if unquote(anchor) not in anchors_by_file[resolved]:
            return f"missing anchor: {target}"
    return None


def _markdown_files(root: Path) -> list[Path]:
    """Return the Markdown files under root, skipping generated and third-party folders."""
    files: list[Path] = []
    for directory, subdirectories, filenames in os.walk(root):
        subdirectories[:] = sorted(name for name in subdirectories if name not in IGNORED_DIRS)
        files.extend(
            Path(directory, name) for name in sorted(filenames) if name.lower().endswith(".md")
        )
    return files


def _adr_files(root: Path) -> list[Path]:
    adr_dir = root / ADR_DIR
    if not adr_dir.is_dir():
        return []
    return sorted(
        path for path in adr_dir.iterdir() if path.is_file() and ADR_FILE.match(path.name)
    )


def _front_matter_status(text: str) -> tuple[int, str] | None:
    """Return (line number, value) of the front matter's status, or None when absent."""
    lines = text.splitlines()
    if not lines or lines[0].strip() != "---":
        return None
    for line_number, line in enumerate(lines[1:], start=2):
        if line.strip() == "---":
            return None
        key, separator, value = line.partition(":")
        if separator and key.strip() == "status":
            return line_number, value.split(" #", 1)[0].strip()
    return None


def _check_adr_index(root: Path, adrs: Sequence[Path]) -> list[Problem]:
    index = root / ADR_INDEX
    if not index.is_file():
        return [Problem(ADR_INDEX, 0, "ADR index not found")]
    listed = {
        Path(unquote(target.partition("#")[0])).name
        for _, target in _links(index.read_text(encoding="utf-8"))
    }
    return [
        Problem(ADR_INDEX, 1, f"ADR not listed in index: {adr.name}")
        for adr in adrs
        if adr.name not in listed
    ]


def _summary(root: Path) -> str:
    files = _markdown_files(root)
    links = sum(
        1
        for path in files
        for _, target in _links(path.read_text(encoding="utf-8"))
        if not target.startswith(EXTERNAL_PREFIXES)
    )
    glossary = root / GLOSSARY_PATH
    terms = sum(
        1
        for _, line in _content_lines(glossary.read_text(encoding="utf-8"))
        if GLOSSARY_ENTRY.match(line)
    )
    return (
        f"{len(files)} Markdown files, {links} relative links, "
        f"{len(_adr_files(root))} ADRs, {terms} glossary terms"
    )


if __name__ == "__main__":
    raise SystemExit(main())
