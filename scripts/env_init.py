#!/usr/bin/env python3
# /// script
# requires-python = ">=3.12"
# dependencies = []
# ///
"""Create or complete the local .env file from .env.example.

A key with an empty value in .env.example is a secret, and it gets a new
random value. Every other key keeps the example's value. An existing .env
keeps every value it has: only the keys it lacks are appended.

Usage:
    env_init.py [--example PATH] [--env PATH]
"""

from __future__ import annotations

import argparse
import os
import re
import secrets
import sys
from collections.abc import Callable, Sequence
from pathlib import Path

Generator = Callable[[], str]

# A line of .env.example: an upper-case key, then "=" and an optional value.
EXAMPLE_ENTRY = re.compile(r"^(?P<key>[A-Z][A-Z0-9_]*)=(?P<value>.*)$")
# A key of an existing .env, which people may write with "export" or spaces.
ENV_KEY = re.compile(r"^\s*(?:export\s+)?(?P<key>[A-Za-z_][A-Za-z0-9_]*)\s*=")
ADDED_HEADER = "# Added from .env.example by env_init.py"


def new_secret() -> str:
    """Return a random secret that is safe in URLs, JSON and env files."""
    return secrets.token_urlsafe(32)


def render_env(example: str, generate: Generator = new_secret) -> str:
    """Return a new .env: the example with each empty value replaced by a secret."""
    lines = []
    for number, line in enumerate(example.splitlines(), start=1):
        entry = _parse_example_line(number, line)
        if entry is None:
            lines.append(line)
        else:
            key, value = entry
            lines.append(f"{key}={value or generate()}")
    return "".join(f"{line}\n" for line in lines)


def missing_entries(example: str, env: str, generate: Generator = new_secret) -> list[str]:
    """Return the KEY=value lines of the example whose keys the env lacks."""
    present = {match["key"] for line in env.splitlines() if (match := ENV_KEY.match(line))}
    missing = []
    for number, line in enumerate(example.splitlines(), start=1):
        entry = _parse_example_line(number, line)
        if entry is not None and entry[0] not in present:
            key, value = entry
            missing.append(f"{key}={value or generate()}")
    return missing


def _parse_example_line(number: int, line: str) -> tuple[str, str] | None:
    """Return the key and value of an example line, or None for a comment or blank line."""
    stripped = line.strip()
    if not stripped or stripped.startswith("#"):
        return None
    match = EXAMPLE_ENTRY.match(line)
    if match is None:
        raise ValueError(f"line {number}: expected KEY=value, got {line!r}")
    return match["key"], match["value"]


def _create(path: Path, content: str) -> None:
    # Only the owner may read the secrets, where the file system keeps permissions.
    descriptor = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
    with os.fdopen(descriptor, "w", encoding="utf-8") as file:
        file.write(content)


def main(argv: Sequence[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Create or complete .env from .env.example.")
    parser.add_argument("--example", type=Path, default=Path(".env.example"))
    parser.add_argument("--env", type=Path, default=Path(".env"))
    args = parser.parse_args(argv)

    example = args.example.read_text(encoding="utf-8")
    try:
        if not args.env.exists():
            _create(args.env, render_env(example))
            print(f"{args.env}: created from {args.example}, with new secrets")
            return 0
        current = args.env.read_text(encoding="utf-8")
        missing = missing_entries(example, current)
    except ValueError as error:
        print(f"{args.example}: {error}", file=sys.stderr)
        return 1

    if not missing:
        print(f"{args.env}: up to date")
        return 0
    separator = "\n" if current and not current.endswith("\n") else ""
    with args.env.open("a", encoding="utf-8") as file:
        file.write(f"{separator}\n{ADDED_HEADER}\n" + "".join(f"{line}\n" for line in missing))
    keys = ", ".join(line.split("=", 1)[0] for line in missing)
    print(f"{args.env}: added {keys}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
