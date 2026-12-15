---
status: accepted
date: 2026-12-14
decision-makers: project owner (gitflow, Conventional Commits, atomic commits); Claude Code, on the owner's delegation (red-commit rule and details)
---

# ADR-0015: Commit, branch and release conventions

## Context and Problem Statement

The Git history is part of the portfolio: it must show the TDD cycles (master prompt §6.1) and be easy to review. The owner chose gitflow, Conventional Commits and atomic commits ([amendments A3 and A4](../../spec/amendments.md)). Two rules of the master prompt conflict: §6.1 asks for a red commit with failing tests, while §13 requires a green `task verify` before every commit. The hybrid mode adds a second problem. In Java, a test that references a class that does not exist does not compile, and then the whole test module fails to compile instead of listing the expected failures (§9, step 3).

Which branching, commit and release rules does the project follow, and how do red commits fit them?

## Decision Drivers

- The history shows each red → green → refactor cycle.
- Each commit is one logical change that can be reviewed and reverted on its own.
- `main` and `develop` are always green.
- Approving a phase stays an explicit act of the owner (§12.3).

## Considered Options

- Branching: gitflow, chosen by the owner; GitHub flow; trunk-based development.
- Merging pull requests: merge commits; squash merges; rebase merges.
- Red tests: (a) compile-only skeletons, with red commits exempt from the test step only; (b) tests alone, with the owner creating the types from the compile errors; (c) disabled tests in red commits.

## Decision Outcome

Chosen options: **gitflow**, **merge commits** and **compile-only skeletons with a test-step exemption for red commits**.

### Branches

| Branch | Created from | Merged into | Purpose |
| --- | --- | --- | --- |
| `main` | — | — | Released states only; every merge into it is tagged. |
| `develop` | `main` | — | Integration branch; always green. |
| `feature/fase-N-<name>` | `develop` | `develop` | One branch per phase (amendment A3). Work outside a phase uses `feature/<name>`. |
| `release/X.Y.Z` | `develop` | `main` and `develop` | Release preparation: version and changelog. |
| `hotfix/X.Y.Z` | `main` | `main` and `develop` | Urgent fixes to a release. |

A phase runs like this:

1. Work happens on `feature/fase-N-<name>`. Before each commit, `task verify` passes.
2. The phase report is written, and a pull request to `develop` is opened.
3. The owner reviews it. Approval is the phase gate, and the pull request is merged.
4. `release/0.(N+1).0` is cut from `develop`, merged into `main` with the tag `v0.(N+1).0`, and merged back into `develop`. Phase 8 releases `v1.0.0`.

Pull requests are merged with **merge commits** only. Squash and rebase merges are disabled in the repository settings, because they would erase the red, green and refactor history. `main` and `develop` are protected: changes arrive through pull requests, and force pushes and deletion are blocked.

### Commits

- Format: [Conventional Commits 1.0.0](https://www.conventionalcommits.org/en/v1.0.0/), `type(scope): summary`. The summary is in English, in the imperative mood and up to 72 characters. The body explains why.
- Types: `feat`, `fix`, `test`, `refactor`, `docs`, `style`, `build`, `ci`, `chore`, `perf` and `revert`.
- Scopes:
  - services and apps: `traceability`, `quality`, `knowledge`, `gateway`, `web`;
  - cross-cutting work: `infra`, `contracts`, `ci`, `deps`, `tooling`, `repo`, `release`;
  - documentation: `domain`, `architecture`, `adr`, `spec`, `progress`, `learning`, `testing`, `operations`, `docs` (for changes that span several areas).
- Atomic: one logical change per commit, and every commit leaves the repository consistent, with `task verify` passing. Red commits, and the commits that follow them while the owner implements in the hybrid mode, are the only exception (below).
- TDD cycle (§6.1): `test(scope)` is red, `feat(scope)` or `fix(scope)` is green, and `refactor(scope)` follows when it helps. A commit that mixes tests and implementation explains why in its body.
- Commits made with Claude Code end with a `Co-Authored-By` trailer that names the model.

### Red commits

- Tests for code that does not exist yet ship with **compile-only skeletons**: the public types and signatures the tests need, with no logic. Java methods throw `UnsupportedOperationException`, and Python functions raise `NotImplementedError`. Each test then fails on its own, for the expected reason, and `task test:unit` lists the failures.
- A red `test(...)` commit is exempt **only from the test step** of `task verify`. Formatting, linting, compilation, type checking, architecture tests and documentation checks still pass. The phase report lists the expected failing tests.
- Java skeleton classes suppress Error Prone's `DoNotCallSuggester` check at class level, with a comment, because every one of their methods throws. This is the one exception to the narrowest-scope rule of [ADR-0018](0018-java-formatting-and-static-analysis.md). The suppression goes away with the implementation.
- The tips of `develop` and `main` are always green, because a feature branch is merged only when `task verify` passes in full.
- In the hybrid mode, skeletons are a proposal. The owner may change any signature while implementing, as long as the behaviors in `docs/domain/behaviors/` still hold.
- In the hybrid mode, the red tests wait for the owner (§9, step 4). Until the owner's implementation turns them all green, every commit on the phase branch, the owner's included, has the same exemption as a red commit: `task check` passes, and the only failing tests are the ones that the phase report lists as waiting for the owner. The pull request stays a draft while its CI fails on those tests.

### Releases and changelog

- Versions follow [Semantic Versioning 2.0.0](https://semver.org/spec/v2.0.0.html), and stay at `0.x` until phase 8.
- `CHANGELOG.md` follows [Keep a Changelog 1.1.0](https://keepachangelog.com/en/1.1.0/). Entries go under `Unreleased` on feature branches and move to their version on the release branch.
- Tags are annotated (`git tag -a vX.Y.Z`).

### Consequences

- Good, because the history tells the story of each feature through its TDD cycle, and every commit can be reviewed on its own.
- Good, because each phase gate maps to a pull request, so approvals are visible on GitHub.
- Bad, because gitflow adds ceremony for a single developer: release branches and merges back into `develop`.
- Bad, because red commits stay in the history, so `git bisect` must skip commits whose subject starts with `test(`.

### Confirmation

- Repository settings: merge commits only; `main` and `develop` protected.
- Phase 1 adds a commit-message check, as a pre-commit hook and in CI, for the Conventional Commits format.
- Reviews check that commits are atomic and follow the TDD sequence.

## Pros and Cons of the Options

### Branching

- Gitflow is good because it gives explicit release points that match a phase-gated plan. It is bad because it needs more branches and merges than trunk-based development.
- GitHub flow and trunk-based development are good because they need less ceremony. They are bad here because they have no release branch to prepare a phase release, and the owner chose gitflow.

### Merging pull requests

- Merge commits are good because they keep every commit and show where each phase was merged. They are bad because the history is not linear.
- Squash merges are bad because they destroy the TDD history.
- Rebase merges are bad because they rewrite commits and lose the point where a phase was merged.

### Red tests

- Compile-only skeletons with a test-step exemption are good because tests fail one by one and nothing is disabled. They are bad because someone proposes the shape of the API before the owner implements it.
- Tests alone are good because the owner designs every type. They are bad because the tests already define the API, so little design is left, and whole modules fail to compile.
- Disabled tests are ruled out: §13 forbids disabling tests to make the pipeline pass.

## More Information

- Vincent Driessen, [A successful Git branching model](https://nvie.com/posts/a-successful-git-branching-model/) (gitflow).
- The day-to-day version of these rules is in the [contribution guide](../../../CONTRIBUTING.md).
