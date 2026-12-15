# Contributing to QualiTrace

QualiTrace is a study and portfolio project with a strict workflow. The rules below apply to every change. The reasons behind them are in [ADR-0015](docs/architecture/adr/0015-commit-branch-and-release-conventions.md) and in the [master prompt](docs/spec/master-prompt.pt-BR.md).

## Before you start

You need [Git](https://git-scm.com), [Docker](https://docs.docker.com/engine/install/), [Task](https://taskfile.dev) and [uv](https://docs.astral.sh/uv/) to run the stack, plus JDK 25 and Node.js 26.15.0 to develop. The [local setup guide](docs/operations/local-setup.md) gives the exact versions and how to install them.

After cloning, install the Git hooks once. They check whitespace, YAML, merge markers and private keys before each commit, and the commit message after it:

```bash
task setup
```

Every check required before a commit runs with:

```bash
task verify
```

Code, identifiers, commits and documentation are written in English.

## Branches

The project follows gitflow:

```mermaid
flowchart LR
  feature["feature/fase-N-name"] -->|"pull request + owner approval"| develop["develop"]
  develop -->|"cut release/0.(N+1).0"| release["release branch"]
  release -->|"merge + tag v0.(N+1).0"| main["main"]
  release -->|"merge back"| develop
```

- Branch from `develop`: `feature/fase-N-<name>` for a phase, `feature/<name>` for anything else.
- Never commit directly to `main` or `develop`. Both branches are protected.
- Open pull requests against `develop`. After review, they are merged with a merge commit; squash and rebase merges are disabled.

## Commits

Each commit holds one logical change, and `task verify` passes before it. Messages follow [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/):

```text
type(scope): imperative summary of at most 72 characters

Why the change was made, when the summary does not make it obvious.
```

| Type | Use it for |
| --- | --- |
| `test` | A failing test (red) |
| `feat` | New behavior that makes the tests pass (green) |
| `fix` | A bug fix, after a failing test that shows the bug |
| `refactor` | A change that keeps the behavior, with the tests still green |
| `docs` | Documentation only |
| `style` | Formatting only |
| `build`, `ci`, `chore`, `perf`, `revert` | Build tooling, pipelines, maintenance, performance and reverts |

Scopes: `traceability`, `quality`, `knowledge`, `gateway`, `web`, `infra`, `contracts`, `ci`, `deps`, `tooling`, `repo`, `release`, `domain`, `architecture`, `adr`, `spec`, `progress`, `learning`, `testing`, `operations` and `docs`.

The `commit-msg` hook and CI check every message with `scripts/commit_msg_check.py`. Merge and revert messages written by GitHub or Git are exempt.

## Test-driven development

Every behavior goes through the cycle in separate commits:

1. **Red** (`test`): write the test that describes the behavior, run it, and watch it fail for the right reason. If the code under test does not exist yet, add a compile-only skeleton (signatures without logic) so that each test fails on its own. A red commit is exempt only from the test step of `task verify`: `task check` runs every other step, and it must pass.
2. **Green** (`feat` or `fix`): write the least code that makes the test pass.
3. **Refactor** (`refactor`): improve the code while the tests stay green.

Test rules (master prompt §6.3): internal ports get fakes, not mocks; each test checks one behavior and its name describes it; clocks are injected; tests never sleep to synchronize and never depend on each other's order. [ADR-0014](docs/architecture/adr/0014-testing-strategy-and-test-doubles.md) records the details, and the [testing strategy](docs/testing/strategy.md) the targets and the test commands.

## Hybrid learning mode

The project owner implements the `domain/` packages of Traceability and Quality, and the Knowledge taxonomy and classification rules (master prompt §9). For those parts, the behaviors are written first in `docs/domain/behaviors/`, followed by the failing tests with skeletons. The owner implements them, then asks for a review.

Until the owner's implementation turns those tests green, every commit on the phase branch is exempt from the test step, like a red commit: `task check` passes, and the only failing tests are the ones that the phase report lists as waiting for the owner. Java skeleton classes carry `@SuppressWarnings("DoNotCallSuggester")`, because every one of their methods throws; remove it when you implement the class. [ADR-0015](docs/architecture/adr/0015-commit-branch-and-release-conventions.md#red-commits) has the details.

## Definition of done

A change is done when:

- [ ] domain and application tests exist and were written before the code, as the history shows;
- [ ] adapters with persistence, messaging or HTTP have integration tests;
- [ ] OpenAPI and JSON Schema contracts are updated and exported;
- [ ] database changes are new versioned migrations, and no applied migration was edited;
- [ ] the documentation is updated: service README, glossary for new terms, ADR for new decisions;
- [ ] `task verify` passes;
- [ ] the use case has logs, metrics and a trace span;
- [ ] for UI: Storybook stories cover every state, with accessibility checks and feature tests.

## Pull requests

Fill in the template. A phase pull request links its report in `docs/progress/` and waits for the owner's approval, which is the phase gate.

CI must pass. The **CI OK** check sums up every job: commit messages, docs, the Java, Python and web checks, the local stack and the security scans ([CI/CD](docs/operations/ci-cd.md)). Dependabot's pull requests follow the same rules: their commit messages fit the conventions, and they are merged only when CI is green.

## Releases

At the end of each approved phase:

1. Cut `release/0.(N+1).0` from `develop`.
2. Move the `Unreleased` entries of the [changelog](CHANGELOG.md) to the new version.
3. Merge the release branch into `main` and tag it: `git tag -a v0.(N+1).0`.
4. Merge the release branch back into `develop`.

## Filesystems without Unix permissions

On NTFS or exFAT, Git cannot read the executable bit (`core.filemode=false`). Stage executable files explicitly, for example `git add --chmod=+x gradlew`.

## Security

Report vulnerabilities privately, as described in the [security policy](SECURITY.md).
