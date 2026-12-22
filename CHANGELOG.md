# Changelog

All notable changes to QualiTrace are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Lint of the Markdown files with markdownlint-cli2, and of the GitHub Actions workflows with actionlint and ShellCheck (amendment A13). `task lint`, CI and the Git hooks run both, and ADR-0020 records their settings.

### Fixed

- The JVM image builds in CI no longer download every Gradle dependency again on each run, which once met the rate limit of Maven Central. They start from the dependencies that the Java job saved, and download only what changed since (ADR-0021).

## [0.2.0] - 2026-12-15

Phase 1: skeleton and local infrastructure.

### Added

- The monorepo of the master prompt (§7): a Gradle build with the Kotlin DSL and convention plugins for the JVM services, the Knowledge project with uv, and the Angular workspace. Task remains the single entry point.
- Service skeletons with liveness and readiness probes: the gateway (Spring Cloud Gateway Server Web MVC), Traceability and Quality (Spring Boot, with virtual threads), and Knowledge (FastAPI).
- Architecture tests that fail the build on a layer violation: ArchUnit in Traceability and Quality, import-linter in Knowledge, and eslint-plugin-boundaries for the Atomic Design levels of the web app.
- Code quality checks: Spotless with google-java-format and Error Prone for Java; Ruff and mypy in strict mode for Python, in Knowledge and in the repository scripts; Prettier, ESLint, angular-eslint and typescript-eslint for the web app.
- The web app with Tailwind CSS tokens in `@theme`, Storybook with its accessibility addon, and a first component, the button atom.
- The local stack in Docker Compose, with the profiles `core` (PostgreSQL with pgvector, RabbitMQ, Keycloak and the four services), `observability` (OpenTelemetry Collector, Jaeger, Prometheus and Grafana) and `ai` (Ollama). `task up`, `down`, `reset`, `ps` and `logs` drive it, and `task env:init` generates its secrets into `.env`.
- Container images for the JVM services and Knowledge: multi-stage builds that run as an unprivileged user and apply the operating system's security updates.
- One database and one user per service, created by an init script, and the Keycloak realm `qualitrace`, with the five roles, a public web client that requires PKCE, and five demo users.
- Git hooks, through pre-commit, and a commit message check that enforces the conventions of ADR-0015, in the hooks and in CI.
- A CI workflow on GitHub Actions: commit messages, docs, the Java, Python and web checks, the build of the images, the start of the `core` profile, and scans with Trivy and OSV-Scanner. A single `CI OK` check sums up the jobs.
- Dependabot for GitHub Actions, Gradle, npm, uv, the Dockerfiles, the Compose file and the pre-commit hooks, with grouped updates and a three-day cooldown.
- Architecture decision records 0004 (database per service), 0007 (Keycloak with OIDC and PKCE), 0008 (API gateway), 0009 (frontend stack), 0014 (testing strategy and test doubles), 0018 (Java formatting and static analysis) and 0019 (local environment), and the verified versions of every new component in ADR-0002.
- The local setup guide, the runbook, the CI/CD guide, the testing strategy, and a README for each service and for the web app.
- The tasks of later phases (`test:e2e`, `contracts:export`, `contracts:check`, `demo:seed` and `ai:eval`), which name the phase that brings each one.
- The phase 1 report, and the owner's answers at its gate in amendments A11 to A13 to the master prompt: `develop` becomes the default branch, and the coverage tools, markdownlint-cli2 and actionlint are approved.

### Changed

- `task verify` covers every stack: formatting and lint, type checks, architecture tests, the docs check, and the unit and integration tests. `task check` runs every step except the tests, for red commits.
- The README opens with a four-command quick start, and the contribution guide names every tool a contributor needs.

## [0.1.0] - 2026-12-14

Phase 0: discovery and domain.

### Added

- Domain discovery (phase 0): the ubiquitous-language glossary, a textual event storming, the invariants review with 13 open questions, the context map, and an index of the documentation.
- Architecture decision records 0001 (hexagonal architecture and tactical DDD), 0002 (verified versions and update policy), 0003 (monorepo layout, Taskfile and Gradle) and 0015 (commit, branch and release conventions), with a MADR template and an index.
- `task verify`, `task test:unit` and `task docs:check`. The docs check validates relative links and anchors, ADR statuses and the ADR index, and the glossary's format, size and mandatory terms.
- The master prompt and its amendments, versioned as the project's specification, and `CLAUDE.md` for AI-assisted sessions.
- Repository foundations: README, MIT license, contribution guide, security policy, and pull request and issue templates.
- The phase 0 report, the first of the per-phase reports in `docs/progress/`.
- The owner's decisions on the 13 open questions of phase 0, in the invariants' decision log, and amendments A9 and A10 to the master prompt. The glossary gains Pending Release and Positive Release.

[Unreleased]: https://github.com/YagoLagrottiBracco/qualitrace/compare/v0.2.0...develop
[0.2.0]: https://github.com/YagoLagrottiBracco/qualitrace/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/YagoLagrottiBracco/qualitrace/releases/tag/v0.1.0
