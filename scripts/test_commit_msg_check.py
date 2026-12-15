"""Tests for commit_msg_check.

Run from the repository root with ``task test:unit``, or directly:

    uv run --no-project python -m unittest discover --start-directory scripts --pattern 'test_*.py'
"""

from __future__ import annotations

import contextlib
import io
import os
import subprocess
import tempfile
import unittest
from pathlib import Path
from unittest import mock

import commit_msg_check
from commit_msg_check import CommitProblems, check_message

HEADER_FORMAT = "header must follow 'type(scope): summary'"


class HeaderTest(unittest.TestCase):
    def test_header_with_known_type_and_scope_passes(self) -> None:
        self.assertEqual(
            check_message("feat(quality): open a nonconformity on critical failure\n"), []
        )

    def test_breaking_change_marker_is_accepted(self) -> None:
        self.assertEqual(check_message("feat(traceability)!: change the lot code format\n"), [])

    def test_header_without_scope_is_rejected(self) -> None:
        self.assertEqual(check_message("docs: add the documentation index\n"), [HEADER_FORMAT])

    def test_header_without_summary_is_rejected(self) -> None:
        self.assertEqual(check_message("docs(domain):\n"), [HEADER_FORMAT])

    def test_unknown_type_is_rejected(self) -> None:
        self.assertEqual(
            check_message("feature(quality): add templates\n"), ["unknown type: feature"]
        )

    def test_unknown_scope_is_rejected(self) -> None:
        self.assertEqual(check_message("feat(billing): add invoices\n"), ["unknown scope: billing"])

    def test_summary_of_72_characters_passes(self) -> None:
        self.assertEqual(check_message("docs(domain): " + "a" * 72 + "\n"), [])

    def test_summary_longer_than_72_characters_is_rejected(self) -> None:
        self.assertEqual(
            check_message("docs(domain): " + "a" * 73 + "\n"),
            ["summary has 73 characters; the limit is 72"],
        )

    def test_summary_ending_with_a_period_is_rejected(self) -> None:
        self.assertEqual(
            check_message("docs(domain): add the glossary.\n"), ["summary ends with a period"]
        )

    def test_summary_starting_with_an_uppercase_letter_is_rejected(self) -> None:
        self.assertEqual(
            check_message("docs(domain): Add the glossary\n"),
            ["summary starts with an uppercase letter"],
        )

    def test_every_problem_of_a_header_is_reported(self) -> None:
        self.assertEqual(
            check_message("feature(billing): Add invoices.\n"),
            [
                "unknown type: feature",
                "unknown scope: billing",
                "summary ends with a period",
                "summary starts with an uppercase letter",
            ],
        )

    def test_empty_message_is_rejected(self) -> None:
        self.assertEqual(check_message("\n\n"), ["message is empty"])


class BodyTest(unittest.TestCase):
    def test_body_after_a_blank_line_passes(self) -> None:
        message = "fix(tooling): check image links\n\nThe badge links were skipped.\n"
        self.assertEqual(check_message(message), [])

    def test_body_without_a_blank_line_is_rejected(self) -> None:
        message = "fix(tooling): check image links\nThe badge links were skipped.\n"
        self.assertEqual(
            check_message(message), ["a blank line must separate the header from the body"]
        )

    def test_comment_lines_are_ignored(self) -> None:
        message = (
            "# Please enter the commit message.\nfix(tooling): check image links\n# a comment\n"
        )
        self.assertEqual(check_message(message), [])

    def test_text_below_the_scissors_line_is_ignored(self) -> None:
        message = (
            "fix(tooling): check image links\n"
            "# ------------------------ >8 ------------------------\n"
            "diff --git a/x b/x\n"
        )
        self.assertEqual(check_message(message), [])


class ExemptionTest(unittest.TestCase):
    def test_pull_request_merge_is_exempt(self) -> None:
        message = "Merge pull request #1 from owner/feature/fase-0-discovery\n\nPhase 0\n"
        self.assertEqual(check_message(message), [])

    def test_branch_merge_is_exempt(self) -> None:
        self.assertEqual(check_message("Merge branch 'develop' into feature/fase-1\n"), [])

    def test_revert_generated_by_git_is_exempt(self) -> None:
        message = 'Revert "feat(quality): open nonconformities"\n\nThis reverts commit abc123.\n'
        self.assertEqual(check_message(message), [])


class GitRepositoryTestCase(unittest.TestCase):
    """Gives each test an empty Git repository, isolated from the user's Git configuration."""

    def setUp(self) -> None:
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.repository = Path(temporary.name)
        self.environment = {
            **os.environ,
            "GIT_CONFIG_GLOBAL": os.devnull,
            "GIT_CONFIG_NOSYSTEM": "1",
            "GIT_AUTHOR_NAME": "Test",
            "GIT_AUTHOR_EMAIL": "test@example.com",
            "GIT_COMMITTER_NAME": "Test",
            "GIT_COMMITTER_EMAIL": "test@example.com",
        }
        patcher = mock.patch.dict(os.environ, self.environment, clear=True)
        patcher.start()
        self.addCleanup(patcher.stop)
        self.git("init", "--quiet", "--initial-branch=main")

    def git(self, *arguments: str) -> str:
        completed = subprocess.run(
            ["git", *arguments],
            cwd=self.repository,
            check=True,
            capture_output=True,
            text=True,
        )
        return completed.stdout.strip()

    def commit(self, message: str) -> str:
        self.git("commit", "--quiet", "--allow-empty", "--no-verify", "--message", message)
        return self.git("rev-parse", "HEAD")


class RangeTest(GitRepositoryTestCase):
    def test_range_reports_only_the_commits_that_break_the_conventions(self) -> None:
        base = self.commit("chore(repo): initial commit")
        self.commit("docs(domain): add the glossary")
        bad = self.commit("Add the event storming")
        self.assertEqual(
            commit_msg_check.check_range(f"{base}..HEAD", self.repository),
            [CommitProblems(bad, "Add the event storming", [HEADER_FORMAT])],
        )

    def test_range_without_problems_returns_an_empty_list(self) -> None:
        base = self.commit("chore(repo): initial commit")
        self.commit("docs(domain): add the glossary")
        self.assertEqual(commit_msg_check.check_range(f"{base}..HEAD", self.repository), [])


class MainTest(GitRepositoryTestCase):
    def run_main(self, *arguments: str) -> tuple[int, str]:
        output = io.StringIO()
        with contextlib.redirect_stdout(output):
            code = commit_msg_check.main(list(arguments))
        return code, output.getvalue()

    def write_message(self, message: str) -> str:
        path = self.repository / "COMMIT_EDITMSG"
        path.write_text(message, encoding="utf-8")
        return str(path)

    def test_valid_message_file_exits_with_zero(self) -> None:
        code, _ = self.run_main(self.write_message("docs(domain): add the glossary\n"))
        self.assertEqual(code, 0)

    def test_invalid_message_file_exits_with_one_and_lists_each_problem(self) -> None:
        code, output = self.run_main(self.write_message("feat(billing): add invoices\n"))
        self.assertEqual(code, 1)
        self.assertIn("unknown scope: billing", output)

    def test_range_with_a_bad_commit_exits_with_one_and_names_it(self) -> None:
        base = self.commit("chore(repo): initial commit")
        bad = self.commit("Add the event storming")
        code, output = self.run_main(
            "--range", f"{base}..HEAD", "--repository", str(self.repository)
        )
        self.assertEqual(code, 1)
        self.assertIn(bad[:7], output)
        self.assertIn(HEADER_FORMAT, output)


if __name__ == "__main__":
    unittest.main()
