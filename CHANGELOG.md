# Changelog

All notable changes to QualiTrace are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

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

[Unreleased]: https://github.com/YagoLagrottiBracco/qualitrace/compare/v0.1.0...develop
[0.1.0]: https://github.com/YagoLagrottiBracco/qualitrace/releases/tag/v0.1.0
