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

from collections.abc import Callable, Sequence

Generator = Callable[[], str]


def new_secret() -> str:
    """Return a random secret that is safe in URLs, JSON and env files."""
    raise NotImplementedError


def render_env(example: str, generate: Generator = new_secret) -> str:
    """Return a new .env: the example with each empty value replaced by a secret."""
    raise NotImplementedError


def missing_entries(example: str, env: str, generate: Generator = new_secret) -> list[str]:
    """Return the KEY=value lines of the example whose keys the env lacks."""
    raise NotImplementedError


def main(argv: Sequence[str] | None = None) -> int:
    raise NotImplementedError


if __name__ == "__main__":
    raise SystemExit(main())
