# QualiTrace: instructions for Claude Code

The specification is the master prompt plus its amendments. Read both before acting. If they disagree, the amendments win.

@docs/spec/master-prompt.pt-BR.md
@docs/spec/amendments.md

## Working agreements

This is a summary; the specification above is authoritative.

- Talk to the owner in Portuguese (pt-BR). Write code, identifiers, commits and technical documentation in English.
- Work phase by phase (§12). At the end of a phase: run `task verify`, write `docs/progress/fase-N.md`, commit, open the pull request to `develop`, then stop and wait for approval.
- Branching, commits and releases follow ADR-0015: gitflow, Conventional Commits, atomic commits. Never commit directly to `main` or `develop`.
- TDD: red (`test`), green (`feat` or `fix`) and refactor (`refactor`) are separate commits. Run `task verify` before every commit; red commits are exempt only from its test step.
- Hybrid learning mode (§9): the owner implements `domain/` in Traceability and Quality, and the Knowledge taxonomy and classification rules. Write the behaviors and failing tests, with compile-only skeletons, then stop. Do not rewrite the owner's code unless asked.
- Never invent a version number: check the official source and record it in ADR-0002.
- No technology outside §4 without an ADR and the owner's approval.

## Environment notes

- The working tree is on an NTFS partition (ntfs-3g) and `core.filemode=false`. Stage executables with `git add --chmod=+x <file>`.
- This repository's local Git config uses the owner's GitHub noreply email, which keeps the personal address out of public history. Do not change it.
- Task and uv are installed in `~/.local/bin`.

## Current state

The latest report in `docs/progress/` describes where the project stands.
