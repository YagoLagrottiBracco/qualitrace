"""Tests for env_init.

Run from the repository root with ``task test:unit``, or directly:

    uv run --no-project python -m unittest discover --start-directory scripts --pattern 'test_*.py'
"""

from __future__ import annotations

import contextlib
import io
import re
import tempfile
import unittest
from collections.abc import Iterator
from pathlib import Path

import env_init
from env_init import missing_entries, new_secret, render_env


def numbered_secrets() -> Iterator[str]:
    number = 0
    while True:
        number += 1
        yield f"secret-{number}"


def generator() -> env_init.Generator:
    secrets = numbered_secrets()
    return lambda: next(secrets)


class NewSecretTest(unittest.TestCase):
    def test_secret_is_long_and_safe_in_urls_json_and_env_files(self) -> None:
        self.assertRegex(new_secret(), r"^[A-Za-z0-9_-]{32,}$")

    def test_each_secret_is_different(self) -> None:
        self.assertNotEqual(new_secret(), new_secret())


class RenderEnvTest(unittest.TestCase):
    def test_empty_value_gets_a_secret(self) -> None:
        self.assertEqual(render_env("DB_PASSWORD=\n", generator()), "DB_PASSWORD=secret-1\n")

    def test_each_empty_value_gets_its_own_secret(self) -> None:
        self.assertEqual(
            render_env("A_PASSWORD=\nB_PASSWORD=\n", generator()),
            "A_PASSWORD=secret-1\nB_PASSWORD=secret-2\n",
        )

    def test_value_of_the_example_is_kept(self) -> None:
        self.assertEqual(render_env("DB_USER=qualitrace\n", generator()), "DB_USER=qualitrace\n")

    def test_comments_and_blank_lines_are_kept(self) -> None:
        example = "# Database\n\nDB_PASSWORD=\n"
        self.assertEqual(render_env(example, generator()), "# Database\n\nDB_PASSWORD=secret-1\n")

    def test_line_that_is_not_a_key_value_pair_is_rejected(self) -> None:
        with self.assertRaisesRegex(ValueError, r"line 2: expected KEY=value"):
            render_env("A=1\nnot a pair\n", generator())

    def test_key_with_lowercase_letters_is_rejected(self) -> None:
        with self.assertRaisesRegex(ValueError, r"line 1: expected KEY=value"):
            render_env("db_password=\n", generator())


class MissingEntriesTest(unittest.TestCase):
    def test_key_missing_from_the_env_is_returned(self) -> None:
        example = "A_PASSWORD=\nB_USER=qualitrace\n"
        self.assertEqual(
            missing_entries(example, "A_PASSWORD=kept\n", generator()), ["B_USER=qualitrace"]
        )

    def test_missing_secret_gets_a_new_value(self) -> None:
        self.assertEqual(missing_entries("A_PASSWORD=\n", "", generator()), ["A_PASSWORD=secret-1"])

    def test_key_present_in_the_env_is_not_returned_even_when_empty(self) -> None:
        self.assertEqual(missing_entries("A_PASSWORD=\n", "A_PASSWORD=\n", generator()), [])

    def test_key_with_export_prefix_or_spaces_counts_as_present(self) -> None:
        env = "export A_PASSWORD=kept\n  B_USER = other\n"
        self.assertEqual(missing_entries("A_PASSWORD=\nB_USER=qualitrace\n", env, generator()), [])


class MainTest(unittest.TestCase):
    def setUp(self) -> None:
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.example = Path(directory.name) / ".env.example"
        self.env = Path(directory.name) / ".env"
        self.example.write_text("# Secrets\nA_PASSWORD=\nB_USER=qualitrace\n", encoding="utf-8")

    def run_main(self) -> tuple[int, str]:
        output = io.StringIO()
        with contextlib.redirect_stdout(output):
            status = env_init.main(["--example", str(self.example), "--env", str(self.env)])
        return status, output.getvalue()

    def test_missing_env_is_created_from_the_example(self) -> None:
        status, output = self.run_main()

        self.assertEqual(status, 0)
        self.assertRegex(
            self.env.read_text(encoding="utf-8"),
            r"^# Secrets\nA_PASSWORD=[A-Za-z0-9_-]{32,}\nB_USER=qualitrace\n$",
        )
        self.assertIn("created", output)

    def test_existing_env_gets_only_the_missing_keys(self) -> None:
        self.env.write_text("A_PASSWORD=kept\n", encoding="utf-8")

        status, output = self.run_main()

        self.assertEqual(status, 0)
        self.assertEqual(
            self.env.read_text(encoding="utf-8"),
            "A_PASSWORD=kept\n\n# Added from .env.example by env_init.py\nB_USER=qualitrace\n",
        )
        self.assertIn("B_USER", output)

    def test_complete_env_is_left_unchanged(self) -> None:
        self.env.write_text("A_PASSWORD=kept\nB_USER=other\n", encoding="utf-8")

        status, output = self.run_main()

        self.assertEqual(status, 0)
        self.assertEqual(self.env.read_text(encoding="utf-8"), "A_PASSWORD=kept\nB_USER=other\n")
        self.assertIn("up to date", output)

    def test_env_without_final_newline_gets_one_before_the_new_keys(self) -> None:
        self.env.write_text("A_PASSWORD=kept", encoding="utf-8")

        self.run_main()

        self.assertTrue(
            re.match(r"^A_PASSWORD=kept\n\n# Added", self.env.read_text(encoding="utf-8")),
        )

    def test_malformed_example_fails_without_writing_the_env(self) -> None:
        self.example.write_text("not a pair\n", encoding="utf-8")
        errors = io.StringIO()

        with contextlib.redirect_stderr(errors):
            status, _ = self.run_main()

        self.assertEqual(status, 1)
        self.assertFalse(self.env.exists())
        self.assertIn("line 1: expected KEY=value", errors.getvalue())


if __name__ == "__main__":
    unittest.main()
