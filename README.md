# QualiTrace

[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![Conventional Commits](https://img.shields.io/badge/Conventional%20Commits-1.0.0-fe5196?logo=conventionalcommits&logoColor=white)](https://www.conventionalcommits.org/en/v1.0.0/)
[![Branching: gitflow](https://img.shields.io/badge/branching-gitflow-orange)](https://nvie.com/posts/a-successful-git-branching-model/)

> **Resumo em português.** QualiTrace é uma plataforma de qualidade e rastreabilidade para uma indústria de alimentos. Ela registra lotes e a genealogia entre eles; aplica quarentena, liberação e recall; executa inspeções que abrem não conformidades automaticamente; e conduz as ações corretivas (CAPA) até a verificação de eficácia. Um assistente de IA responde perguntas sobre procedimentos operacionais (SOPs) e sempre cita documento, versão e trecho. É um projeto de estudo e portfólio, em que a clareza das decisões (ADRs) e a qualidade dos testes valem mais que a quantidade de funcionalidades. Código e documentação técnica estão em inglês.

QualiTrace is a quality and traceability platform for a food manufacturing plant. It is a study and portfolio project. The goal is to show clear, documented architectural decisions and a disciplined test suite, not a long feature list.

## What it does

- **Traceability**: records production lots and their genealogy (which lots each lot came from and which lots it went into). It also handles quarantine, release and recall, and a recall propagates to every descendant lot.
- **Quality**: manages inspection templates and inspections. A failed critical item opens a nonconformity automatically, and each nonconformity moves through corrective actions (CAPA) up to an effectiveness check.
- **Knowledge**: answers questions about standard operating procedures (SOPs) with citations (document, version and excerpt), and suggests a classification for nonconformities. When the documents do not support an answer, it says so instead of generating one.

## Architecture (target)

```mermaid
flowchart LR
  web["Angular SPA"] -- "OIDC + PKCE" --> kc["Keycloak"]
  web -- "HTTPS / JSON" --> gw["API Gateway<br/>Spring Cloud Gateway"]
  gw --> tr["traceability<br/>Spring Boot"]
  gw --> qa["quality<br/>Spring Boot"]
  gw --> kn["knowledge<br/>FastAPI"]
  tr --> trdb[("traceability_db")]
  qa --> qadb[("quality_db")]
  kn --> kndb[("knowledge_db<br/>pgvector")]
  tr -- "outbox" --> mq{{"RabbitMQ<br/>qualitrace.events"}}
  mq -- "inbox" --> qa
  qa -- "HTTP + Resilience4j<br/>non-blocking" --> kn
```

Each service follows hexagonal architecture (ports and adapters) with tactical domain-driven design, and architecture tests enforce the dependency rule. Every service owns its database. Services integrate through versioned events, with a transactional outbox on the producer side and an inbox on the consumer side. Traces, metrics and logs go through OpenTelemetry.

## Tech stack

| Layer | Choice |
| --- | --- |
| Frontend | Angular, TypeScript (strict), Tailwind CSS, Storybook, Playwright |
| Backend | Java, Spring Boot, Spring Cloud Gateway, Spring Data JPA, Flyway, Spring AMQP, Resilience4j |
| AI | Python, FastAPI, Pydantic, SQLAlchemy, pgvector, pluggable LLM and embedding adapters (fake, Ollama, OpenAI-compatible) |
| Data and messaging | PostgreSQL (one database per service), RabbitMQ |
| Identity | Keycloak (OIDC) |
| Tooling | Docker Compose, Taskfile, GitHub Actions, OpenTelemetry, Prometheus, Grafana |

Every version is the latest stable release at the time it is pinned. Each one is checked against its official source and recorded in [ADR-0002](docs/architecture/adr/0002-verified-versions-and-update-policy.md).

## Roadmap

| Phase | Scope | Status |
| --- | --- | --- |
| 0 | Discovery and domain: glossary, event storming, context map, invariants, first ADRs | Done in v0.1.0 ([report](docs/progress/fase-0.md)) |
| 1 | Skeleton and local infrastructure | Planned |
| 2 | Traceability service | Planned |
| 3 | Quality service | Planned |
| 4 | Knowledge service: RAG, classification, evals | Planned |
| 5 | Gateway, security and observability | Planned |
| 6 | Frontend | Planned |
| 7 | End-to-end, contract, mutation and load testing | Planned |
| 8 | Delivery | Planned |

## How it is built

- **Test-driven.** Every behavior starts as a failing test, and the Git history shows the red, green and refactor commits.
- **Learning mode.** The project owner implements the domain layer of Traceability and Quality, against tests written first. Everything else is built with an AI pair programmer (Claude Code) and reviewed at the end of each phase.
- **Gitflow, Conventional Commits and atomic commits.** Each phase gets its own branch. The branch is merged into `develop` after review, then released to `main` with a tag. The [contribution guide](CONTRIBUTING.md) has the details.

## Key decisions

| ADR | Decision |
| --- | --- |
| [0001](docs/architecture/adr/0001-hexagonal-architecture-and-ddd.md) | Hexagonal architecture and tactical DDD in every service |
| [0002](docs/architecture/adr/0002-verified-versions-and-update-policy.md) | Latest stable versions, checked at their source, pinned exactly and updated by Dependabot |
| [0003](docs/architecture/adr/0003-monorepo-layout-and-taskfile.md) | One monorepo, Task as the single entry point, and Gradle for the JVM services |
| [0015](docs/architecture/adr/0015-commit-branch-and-release-conventions.md) | Gitflow, Conventional Commits, atomic commits and the rule for red commits |

The [ADR index](docs/architecture/adr/README.md) lists every decision with its status.

## Documentation

- [Glossary](docs/domain/glossary.md), [event storming](docs/domain/event-storming.md) and [invariants](docs/domain/invariants.md): the domain, in the language of the plant floor.
- [Context map](docs/architecture/context-map.md): the four bounded contexts and how they integrate.
- [Documentation index](docs/README.md): everything else.

## Running the checks

The running system arrives in phase 1, with `task up` and `task demo:seed`. Until then, the repository checks need [Task](https://taskfile.dev) and [uv](https://docs.astral.sh/uv/):

```bash
git clone https://github.com/YagoLagrottiBracco/qualitrace.git
cd qualitrace
task verify
```

`task verify` runs the unit tests of the repository tooling, then `task docs:check`, which validates links, ADR statuses and the glossary.

## Contributing and security

Read the [contribution guide](CONTRIBUTING.md) before opening a pull request. Report vulnerabilities privately, as the [security policy](SECURITY.md) explains.

## License

[MIT](LICENSE)
