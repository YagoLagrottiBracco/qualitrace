# Documentation

QualiTrace's documentation lives with the code (docs as code) and is written in English. `task docs:check` validates its links, the ADR statuses and the glossary.

## Specification

- [Master prompt](spec/master-prompt.pt-BR.md), in Portuguese: the project's source of truth.
- [Amendments](spec/amendments.md): later decisions by the project owner.

## Domain

- [Glossary](domain/glossary.md): the ubiquitous language, in English with Portuguese synonyms.
- [Event storming](domain/event-storming.md): commands, events, aggregates, policies and hotspots.
- [Invariants](domain/invariants.md): the business rules, where each one is enforced, and the open questions.

## Architecture

- [Context map](architecture/context-map.md): the bounded contexts and their relationships.
- [Architecture decision records](architecture/adr/README.md).

## Progress

One report per phase: what was delivered, the decisions, how to verify, metrics, known debts and the open questions for the project owner.

- [Phase 0](progress/fase-0.md): discovery and domain.

## Coming in later phases

- `architecture/c4/`: C4 diagrams for context, containers and components.
- `contracts/`: OpenAPI documents and event schemas.
- `testing/strategy.md`: the testing strategy and its targets.
- `operations/`: local setup, runbook, security matrix and CI/CD.
- `learning/`: one note per pattern used in the project.
- `domain/behaviors/`: the Given/When/Then behaviors of each aggregate.
