#!/usr/bin/env python3
# /// script
# requires-python = ">=3.12"
# dependencies = []
# ///
"""Check commit messages against the conventions of ADR-0015.

Usage:
    commit_msg_check.py MESSAGE_FILE    check one message, as the commit-msg hook does
    commit_msg_check.py --range REVS    check every commit in a revision range, as CI does
"""

from __future__ import annotations

import argparse
import re
import subprocess
import sys
from collections.abc import Sequence
from dataclasses import dataclass
from pathlib import Path

# The types and scopes of ADR-0015. A new scope is added there first, then here.
TYPES = frozenset(
    {"feat", "fix", "test", "refactor", "docs", "style", "build", "ci", "chore", "perf", "revert"}
)
SCOPES = frozenset(
    {
        # Services and apps.
        "traceability",
        "quality",
        "knowledge",
        "gateway",
        "web",
        # Cross-cutting work.
        "infra",
        "contracts",
        "ci",
        "deps",
        "tooling",
        "repo",
        "release",
        # Documentation.
        "domain",
        "architecture",
        "adr",
        "spec",
        "progress",
        "learning",
        "testing",
        "operations",
        "docs",
    }
)
MAX_SUMMARY_LENGTH = 72

HEADER = re.compile(r"^(?P<type>[a-z]+)\((?P<scope>[a-z0-9-]+)\)!?: (?P<summary>\S.*)$")
# Merges and reverts keep the messages that GitHub and Git write for them.
EXEMPT_HEADER = re.compile(
    r'^(Merge (pull request|branch|remote-tracking branch|tag|commit) |Revert ".+"$)'
)
# Git writes this line in verbose commits; everything below it is a diff.
SCISSORS = "# ------------------------ >8 ------------------------"

HEADER_FORMAT_PROBLEM = "header must follow 'type(scope): summary'"


@dataclass(frozen=True)
class CommitProblems:
    """A commit that breaks the conventions, with what is wrong."""

    commit: str
    header: str
    problems: list[str]


def check_message(message: str) -> list[str]:
    """Return the problems of a commit message; an empty list means it follows the conventions."""
    lines = _meaningful_lines(message)
    if not lines:
        return ["message is empty"]
    header = lines[0]
    if EXEMPT_HEADER.match(header):
        return []
    problems = _header_problems(header)
    if len(lines) > 1 and lines[1]:
        problems.append("a blank line must separate the header from the body")
    return problems


def check_range(revisions: str, repository: Path) -> list[CommitProblems]:
    """Return the commits of a revision range, such as base..head, that break the conventions."""
    log = subprocess.run(
        ["git", "log", "--no-merges", "--reverse", "--format=%H%x00%B%x1e", revisions],
        cwd=repository,
        check=True,
        capture_output=True,
        text=True,
    ).stdout
    failures: list[CommitProblems] = []
    for record in log.split("\x1e"):
        commit, separator, message = record.strip("\n").partition("\x00")
        if not separator:
            continue
        problems = check_message(message)
        if problems:
            lines = _meaningful_lines(message)
            failures.append(CommitProblems(commit, lines[0] if lines else "", problems))
    return failures


def _meaningful_lines(message: str) -> list[str]:
    """Return the message lines Git keeps: no comments, no verbose diff, no outer blank lines."""
    lines: list[str] = []
    for line in message.splitlines():
        if line.rstrip() == SCISSORS:
            break
        if not line.startswith("#"):
            lines.append(line.rstrip())
    while lines and not lines[0]:
        lines.pop(0)
    while lines and not lines[-1]:
        lines.pop()
    return lines


def _header_problems(header: str) -> list[str]:
    match = HEADER.match(header)
    if not match:
        return [HEADER_FORMAT_PROBLEM]
    problems: list[str] = []
    if match["type"] not in TYPES:
        problems.append(f"unknown type: {match['type']}")
    if match["scope"] not in SCOPES:
        problems.append(f"unknown scope: {match['scope']}")
    summary = match["summary"]
    if len(summary) > MAX_SUMMARY_LENGTH:
        problems.append(
            f"summary has {len(summary)} characters; the limit is {MAX_SUMMARY_LENGTH}"
        )
    if summary.endswith("."):
        problems.append("summary ends with a period")
    if summary[0].isupper():
        problems.append("summary starts with an uppercase letter")
    return problems


def main(argv: Sequence[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Check commit messages against the conventions of ADR-0015."
    )
    parser.add_argument(
        "message_file", nargs="?", type=Path, help="file that holds one commit message"
    )
    parser.add_argument(
        "--range", dest="revisions", help="revision range to check, such as origin/develop..HEAD"
    )
    parser.add_argument(
        "--repository", type=Path, default=Path(), help="repository to read the range from"
    )
    arguments = parser.parse_args(argv)
    if (arguments.message_file is None) == (arguments.revisions is None):
        parser.error("give either a message file or --range")

    if arguments.revisions is not None:
        failures = check_range(arguments.revisions, arguments.repository)
        for failure in failures:
            print(f"{failure.commit[:7]} {failure.header}")
            for problem in failure.problems:
                print(f"  - {problem}")
        if failures:
            print(f"{len(failures)} commit(s) break the conventions of ADR-0015")
            return 1
        print(f"commit messages in {arguments.revisions} follow the conventions")
        return 0

    problems = check_message(arguments.message_file.read_text(encoding="utf-8"))
    if problems:
        print("The commit message breaks the conventions of ADR-0015:")
        for problem in problems:
            print(f"  - {problem}")
        print("Expected, for example: feat(quality): open a nonconformity on critical failure")
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
