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

import sys
from collections.abc import Sequence
from dataclasses import dataclass
from pathlib import Path


@dataclass(frozen=True)
class CommitProblems:
    """A commit that breaks the conventions, with what is wrong."""

    commit: str
    header: str
    problems: list[str]


def check_message(message: str) -> list[str]:
    """Return the problems of a commit message; an empty list means it follows the conventions."""
    raise NotImplementedError


def check_range(revisions: str, repository: Path) -> list[CommitProblems]:
    """Return the commits of a revision range, such as base..head, that break the conventions."""
    raise NotImplementedError


def main(argv: Sequence[str] | None = None) -> int:
    raise NotImplementedError


if __name__ == "__main__":
    sys.exit(main())
