# Amendments to the master prompt

The [master prompt](master-prompt.pt-BR.md) is the project's source of truth. This file records later decisions by the project owner that amend or clarify it. If an amendment and the master prompt disagree, the amendment wins. Each entry names the sections of the master prompt it changes.

## 2026-12-14: kickoff answers

The owner's answers to the kickoff questions, verbatim (pt-BR):

> 1: nesta pasta mesmo.
>
> 2: pode criar, não privado, aberto, tem que ter tudo redondo, readme, usar gitflow e conventional commits, juntamente com atomic design no front e atomic commits, sabe?
>
> 3: você pode escolher, mas quero o mais recente e melhor possível.
>
> 4: você decide o melhor caminho.
>
> 5: pode instalar tudo que quiser e precisar.

| ID | Decision | Changes |
| --- | --- | --- |
| A1 | The repository stays in the owner's original working folder. That folder is on an NTFS partition mounted through ntfs-3g, where Git cannot read the executable bit (`core.filemode=false`). Executable files such as `gradlew` and shell scripts are therefore staged with `git add --chmod=+x`. | §7 |
| A2 | The repository is public on GitHub, and complete and polished from its first push: README, license, contribution guide, changelog, security policy and templates. | §11 |
| A3 | Branching follows gitflow: `main`, `develop`, `feature/*`, `release/*` and `hotfix/*`. Each phase runs on `feature/fase-N-<name>`, branched from `develop`. After the owner approves a phase, its branch is merged into `develop` and released to `main` through a `release/*` branch and a tag. Details in [ADR-0015](../architecture/adr/0015-commit-branch-and-release-conventions.md). | §8.1 (branch per phase, merge to `main`), §12.3 |
| A4 | Commits follow Conventional Commits and are atomic: each commit holds one logical change. | §8.1 |
| A5 | The frontend design system follows Atomic Design: atoms, molecules, organisms and templates live in `shared/ui`, and pages are feature routes. [ADR-0009](../architecture/adr/0009-frontend-stack-angular-tailwind-storybook.md) records the details. | §3.2 (frontend structure), §8.4 |
| A6 | Open technology choices go to the most recent stable option that fits best. The JVM build uses Gradle with the Kotlin DSL ([ADR-0003](../architecture/adr/0003-monorepo-layout-and-taskfile.md)). | §4 |
| A7 | Red tests, decided by Claude Code on the owner's delegation. Tests for code that does not exist yet ship with compile-only skeletons, so each test fails on its own. Red `test(...)` commits are exempt only from the test step of `task verify`. Details in [ADR-0015](../architecture/adr/0015-commit-branch-and-release-conventions.md). | §6.1 vs §13 (red commit vs green `task verify`), §9 step 2 |
| A8 | Claude Code may install any tool it needs on the owner's machine. [ADR-0002](../architecture/adr/0002-verified-versions-and-update-policy.md) records the installed versions. | §0 |

## 2026-12-14: phase 0 gate

The owner's answer at the phase 0 gate, verbatim (pt-BR):

> aprovado, aceito as recomendações, pode seguir para a fase 1

The owner accepted the recommendation of each of the 13 open questions. The [decision log](../domain/invariants.md#decision-log) records them all. Two of them change the master prompt:

| ID | Decision | Changes |
| --- | --- | --- |
| A9 | A production step and a recall change several `Lot` aggregates in one local transaction, with optimistic locking, as a documented exception to "one aggregate per transaction" ([OQ-3](../domain/invariants.md#oq-3-operations-that-change-several-lots)). An ADR in phase 2 records the exception. | §3.3 |
| A10 | Quality also consumes `LotReleased`, so its lot snapshot reflects releases ([OQ-11](../domain/invariants.md#oq-11-lot-events-consumed-by-quality)). | §5.2 (consumed events) |

## 2026-12-15: phase 1 gate

The owner's answer at the phase 1 gate, verbatim (pt-BR):

> aprovado, aceito as recomendações, pode seguir para a fase 2

The owner approved phase 1 and accepted the recommendation of each of the other three [questions in the phase 1 report](../progress/fase-1.md#questions-for-the-owner):

| ID | Decision | Changes |
| --- | --- | --- |
| A11 | `develop` is the repository's default branch. Dependabot reads its configuration from the default branch and opens its pull requests against it, so its updates, security updates included, reach `main` only through a release, like any other change. Visitors land on `develop`, the unreleased state; the [releases](https://github.com/YagoLagrottiBracco/qualitrace/releases) point to `main`. | None: a repository setting that completes A3 |
| A12 | JaCoCo, coverage.py through pytest-cov, and Vitest's V8 provider measure the coverage targets, as [ADR-0014](../architecture/adr/0014-testing-strategy-and-test-doubles.md) proposed. | §4 |
| A13 | markdownlint-cli2 checks the Markdown files and actionlint checks the GitHub Actions workflows, in `task lint` and in CI. An ADR in phase 2 records them. | §4, §7 (`task lint`) |
