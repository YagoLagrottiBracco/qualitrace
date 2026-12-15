# Documentation

QualiTrace's documentation lives with the code (docs as code) and is written in English. `task docs:check` validates its links, the ADR statuses and the glossary.

## Specification

- [Master prompt](spec/master-prompt.pt-BR.md), in Portuguese: the project's source of truth.
- [Amendments](spec/amendments.md): later decisions by the project owner.

## Domain

- [Glossary](domain/glossary.md): the ubiquitous language, in English with Portuguese synonyms.
- [Event storming](domain/event-storming.md): commands, events, aggregates, policies and hotspots.
- [Invariants](domain/invariants.md): the business rules, where each one is enforced, and the open questions.
- Behaviors of the Traceability aggregates, in Given/When/Then form, with the test that checks each one: the [lot](domain/behaviors/traceability-lot.md) and the [production step](domain/behaviors/traceability-production-step.md).

## Architecture

- [Context map](architecture/context-map.md): the bounded contexts and their relationships.
- [Architecture decision records](architecture/adr/README.md).

## Testing

- [Testing strategy](testing/strategy.md): the test levels, the targets, the commands and the current numbers.

## Operations

- [Local setup](operations/local-setup.md): from a clean machine to a running stack and a development environment.
- [Runbook](operations/runbook.md): daily operations, resets, and the problems met so far with their fixes.
- [CI/CD](operations/ci-cd.md): the CI jobs, the security scans and Dependabot.

## Services

- [Gateway](../services/gateway/README.md), [Traceability](../services/traceability/README.md), [Quality](../services/quality/README.md) and [Knowledge](../services/knowledge/README.md): responsibilities, endpoints, events, configuration and tests of each service.
- [Web app](../apps/web/README.md): the Angular app and its design system.

## Progress

One report per phase: what was delivered, the decisions, how to verify, metrics, known debts and the open questions for the project owner.

- [Phase 0](progress/fase-0.md): discovery and domain.
- [Phase 1](progress/fase-1.md): skeleton and local infrastructure.
- [Phase 2](progress/fase-2.md): Traceability, in progress.

## Coming in later phases

- `architecture/c4/`: C4 diagrams for context, containers and components.
- `contracts/`: OpenAPI documents and event schemas.
- `operations/security.md`: the matrix of roles and permissions per endpoint.
- `learning/`: one note per pattern used in the project.
- More of `domain/behaviors/`: the Given/When/Then behaviors of the Quality aggregates and of the Knowledge classification rules.
