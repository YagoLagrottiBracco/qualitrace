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
"""

from __future__ import annotations

from collections.abc import Sequence
from dataclasses import dataclass
from pathlib import Path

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
    raise NotImplementedError("docs_check.slugify")


def check_links(root: Path) -> list[Problem]:
    """Report relative links and anchors that do not resolve."""
    raise NotImplementedError("docs_check.check_links")


def check_adrs(root: Path) -> list[Problem]:
    """Report ADRs without a valid status and ADRs missing from the index."""
    raise NotImplementedError("docs_check.check_adrs")


def check_glossary(
    root: Path,
    min_terms: int = 30,
    mandatory: Sequence[str] = MANDATORY_GLOSSARY_TERMS,
) -> list[Problem]:
    """Report a glossary that is missing, too small, malformed or without mandatory terms."""
    raise NotImplementedError("docs_check.check_glossary")


def main(argv: Sequence[str] | None = None) -> int:
    """Run every check, print the problems and return the exit code."""
    raise NotImplementedError("docs_check.main")


if __name__ == "__main__":
    raise SystemExit(main())
