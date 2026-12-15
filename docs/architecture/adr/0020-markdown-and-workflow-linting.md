---
status: accepted
date: 2026-12-15
decision-makers: project owner (amendment A13), Claude Code
---

# ADR-0020: Markdown and workflow linting with markdownlint-cli2 and actionlint

## Context and Problem Statement

The documentation is a deliverable of the project (§11): dozens of Markdown files, rendered by GitHub, with tables, diagrams and links between them. The CI workflow is code as well, but GitHub reports a mistake in it only when the workflow runs, and a mistake in the shell script of a step only when that step fails. In phases 0 and 1, markdownlint-cli2 and actionlint ran by hand and found real problems, such as broken tables and headings. At the phase 1 gate, the owner approved both tools for `task lint` and CI ([amendment A13](../../spec/amendments.md#2026-12-15-phase-1-gate)).

How do the two linters run, with which settings, and how are they kept up to date?

## Decision Drivers

- The same check on a developer's machine and in CI, through Task ([ADR-0003](0003-monorepo-layout-and-taskfile.md)).
- Pinned versions that Dependabot updates ([ADR-0002](0002-verified-versions-and-update-policy.md)).
- No new tool to install: the project already needs Node.js, Docker and uv.
- Feedback before a push: a problem shows up when the commit is made.
- Few exceptions to the rules, each one explained where it is configured.

## Considered Options

1. pre-commit hooks pinned to a commit, run by the tasks, by the commit hook and by CI
2. The tools run directly by the Taskfile (`npx markdownlint-cli2@…` and `docker run rhysd/actionlint:…`), with their versions written in it
3. Marketplace actions, in CI only

## Decision Outcome

Chosen option: "pre-commit hooks", because one pinned entry in `.pre-commit-config.yaml` serves the commit hook, the tasks and CI, and Dependabot's pre-commit ecosystem updates it.

- **markdownlint-cli2** runs from its `markdownlint-cli2` hook, on Node.js. [`.markdownlint-cli2.jsonc`](../../../.markdownlint-cli2.jsonc) keeps markdownlint's default rules with two changes: lines have no length limit (MD013), because a paragraph stays on one line, and a heading may repeat under different parents (MD024), as "Added" does under each release of the changelog. The pull request template starts at heading level 2, because GitHub shows the title of the pull request above it. The master prompt is not checked: it stays as the owner wrote it.
- **actionlint** runs from its `actionlint-docker` hook. The image bundles ShellCheck, which checks the shell scripts of the workflow steps, so every machine and CI get the same findings. [`.github/actionlint.yaml`](../../../.github/actionlint.yaml) declares the `ubuntu-26.04` runner label, which GitHub offers but actionlint 1.7.12 does not know yet.
- `task docs:lint` and `task ci:lint` run one hook each on every file of the repository. `task lint` runs both, so `task check` and `task verify` include them. The docs job of CI runs the two tasks, on the Node.js version of `apps/web/.nvmrc`.
- After `task setup`, the commit hook runs them on the files of each commit.
- The tasks start pre-commit through `uvx`, at the version that ADR-0002 records, so they work before `task setup`.

### Consequences

- Good, because style problems and workflow mistakes fail before a review, in the same way everywhere.
- Good, because Dependabot updates both linters together with the other hooks.
- Good, because ShellCheck now reads the scripts of the workflow, which no other check did.
- Bad, because `task lint` needs Docker running, for actionlint. `task verify` and `task up` already need it.
- Bad, because the first run installs the environments of the hooks, which takes about a minute, and the docs job of CI pays that time on every run.
- Bad, because actionlint learns new runner labels only with its releases: until then, a new label needs a line in `.github/actionlint.yaml`.

### Confirmation

- `task lint` and the docs job of CI run both linters.
- A heading without a space after `#` failed `task docs:lint` with MD018, and a reference to a step that does not exist failed `task ci:lint`. Both checks were made when the tasks were added.
- Reviews reject an exception to a rule that does not give its reason.

## Pros and Cons of the Options

### pre-commit hooks

- Good, because the version lives in one place for the commit hook, the tasks and CI, and Dependabot updates it.
- Good, because the commit hook reports a problem before CI does.
- Bad, because the tasks depend on pre-commit, which sets up an environment for each hook on its first run.

### Tools run directly by the Taskfile

- Good, because nothing sits between the task and the linter.
- Bad, because Dependabot does not read versions in the Taskfile, so they would age unnoticed.
- Bad, because the commit hook would need the same versions written a second time.

### Marketplace actions, in CI only

- Good, because a developer's machine needs nothing.
- Bad, because problems show up only after a push, and `task verify` would no longer cover everything that CI checks.

## More Information

- [markdownlint's rules](https://github.com/DavidAnson/markdownlint/blob/main/doc/Rules.md), [markdownlint-cli2](https://github.com/DavidAnson/markdownlint-cli2), [actionlint](https://github.com/rhysd/actionlint) with its [checks](https://github.com/rhysd/actionlint/blob/main/docs/checks.md), and [ShellCheck](https://www.shellcheck.net).
- markdownlint-cli2 was preferred to markdownlint-cli because the author of the markdownlint library writes it, and the markdownlint extension for VS Code reads the same configuration file.
- Revisit if the Docker image of actionlint becomes a problem, for example through Docker Hub's pull limits. The `actionlint` hook builds the same version from source, without ShellCheck.
