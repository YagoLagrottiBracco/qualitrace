---
status: accepted
date: 2026-12-14
decision-makers: project owner, Claude Code
---

# ADR-0001: Hexagonal architecture and tactical DDD in every service

## Context and Problem Statement

QualiTrace has rich business rules: lot genealogy, quarantine and recall, a nonconformity state machine, and answers that must cite their sources. Several technologies reach those rules: REST, RabbitMQ, PostgreSQL, Keycloak tokens and LLM providers. The technologies will change; the rules should not have to. The project also has a learning goal: the owner implements the domain layer of Traceability and Quality against tests written first, so the domain must be testable without any framework.

How should each service be structured so that the business rules stay isolated, explicit and fast to test?

## Decision Drivers

- The business rules ([invariants](../../domain/invariants.md)) are enforced in one place, independent of frameworks.
- Domain and application tests run in milliseconds, without Spring, a database or a broker (master prompt §6.2).
- Every adapter (REST, persistence, messaging, LLM) can be replaced, and internal ports get in-memory fakes in tests (§6.3).
- A violation of the structure breaks the build instead of depending on code review (§3.2).
- The same structure applies to Java, Python and TypeScript, so one mental model covers the repository.

## Considered Options

1. Layered architecture with a framework-annotated domain (controllers, services, and JPA entities as the model)
2. Hexagonal architecture (ports and adapters) with tactical DDD
3. Clean Architecture, with an interactor, input boundary and presenter per use case
4. Vertical slices: one folder per feature, with no enforced layers

## Decision Outcome

Chosen option: **2, hexagonal architecture with tactical DDD**. It is the lightest structure that keeps the domain free of frameworks and lets every port have both a real adapter and an in-memory fake.

The rules:

- Dependencies point inward: `adapter → application → domain`. The domain imports no framework: no Spring, JPA or Jackson in Java; no FastAPI, SQLAlchemy, Pydantic or httpx in Python.
- `application/port/in` declares the use cases. `application/port/out` declares what the application needs, such as repositories, the event publisher and the clock. `application/service` implements the use cases.
- Aggregates are created by factories or constructors that enforce their invariants. There are no public setters: state changes through methods named in the ubiquitous language (`release(reason)`, never `setStatus`).
- Value objects are immutable: records in Java, frozen dataclasses in Python, `readonly` types in TypeScript.
- One transaction changes one aggregate, and aggregates refer to each other by ID. An exception needs its own ADR. Phase 0 found two candidates; see [OQ-3](../../domain/invariants.md#oq-3-operations-that-change-several-lots).
- Aggregates record domain events, and the use case writes them to the outbox in the same transaction.
- Domain exceptions share a base type. The web adapter maps them to problem details ([RFC 9457](https://www.rfc-editor.org/rfc/rfc9457)) with stable error codes.
- The frontend follows the same idea: `shared/ui` knows nothing about features, and features reach HTTP only through facades.

### Consequences

- Good, because business rules are tested with plain unit tests and in-memory fakes, which keeps the suite fast and the TDD loop short.
- Good, because replacing an adapter, such as the LLM provider, touches one package.
- Good, because the owner can implement the domain without learning Spring or FastAPI first.
- Bad, because there is more mapping code (web DTO, domain object, persistence entity) and more types per feature.
- Bad, because JPA conveniences such as lazy loading and dirty checking do not apply to the domain model, so persistence adapters map explicitly.
- Neutral, because Spring Modulith is not used for now. ArchUnit enforces the package rules, and Modulith can be added later without changing this decision.

### Confirmation

- Java: ArchUnit tests fail the build when `domain` depends on `application`, `adapter`, `config` or any framework package, or when `application` depends on `adapter`.
- Python: import-linter contracts for layers and forbidden imports run in `task arch`.
- Angular: eslint-plugin-boundaries forbids imports from `shared/ui` into `features` and enforces the Atomic Design levels (amendment A5).
- Review: aggregates expose behavior, not setters.

## Pros and Cons of the Options

### Layered architecture with a framework-annotated domain

- Good, because it needs the least code and is the default shape of Spring tutorials.
- Bad, because business rules leak into services and JPA entities, and their tests need Spring or a database.
- Bad, because setters make invariants easy to bypass.

### Hexagonal architecture with tactical DDD

- Good, because the domain is isolated and fast to test, adapters are replaceable, and one model fits three languages.
- Bad, because of the mapping code and the extra types.

### Clean Architecture

- Good, because it separates concerns very strictly.
- Bad, because presenters and request and response models for every interactor add more ceremony per use case than this project needs.

### Vertical slices

- Good, because each feature is cohesive and has little ceremony.
- Bad, because nothing stops a slice from mixing HTTP, SQL and rules, and the hybrid learning mode needs a clear `domain/` to hand over.

## More Information

- Alistair Cockburn, [Hexagonal Architecture](https://alistair.cockburn.us/hexagonal-architecture/) (2005).
- Eric Evans, *Domain-Driven Design* (2003); Vaughn Vernon, *Implementing Domain-Driven Design* (2013), on aggregate design.
- Package layout of each service: master prompt §3.2.
- Bounded contexts and their relationships: [context map](../context-map.md).
