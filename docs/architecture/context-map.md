# Context map

QualiTrace has four bounded contexts. This map shows how they relate, which side of each relationship sets the terms, and how each integration protects the model on the other side. Terms follow the [glossary](../domain/glossary.md), and the events and policies come from the [event storming](../domain/event-storming.md).

## Contexts

| Context | Responsibility | Core language | Main actors | Implementation |
| --- | --- | --- | --- | --- |
| Traceability | Lots, production steps, genealogy, quarantine, release and recall | Lot, Quantity, Genealogy, Recall | Production operators, quality managers | `services/traceability` (Spring Boot) with `traceability_db` |
| Quality | Inspection templates, inspections, nonconformities, corrective actions and indicators | Inspection, Nonconformity, Corrective Action, Severity | Quality inspectors, quality managers, auditors | `services/quality` (Spring Boot) with `quality_db` |
| Knowledge | SOP ingestion, answers with citations, nonconformity classification and evaluations | SOP, Chunk, Citation, Taxonomy | Every signed-in user, and the Quality service | `services/knowledge` (FastAPI) with `knowledge_db` and pgvector |
| Identity | Users, roles and sign-in | User, Role | Administrators | Keycloak, configured but not built here |

## Map

```mermaid
flowchart LR
  IDN["Identity<br/>(Keycloak)"]
  TRC["Traceability"]
  QLT["Quality"]
  KNW["Knowledge"]

  TRC -->|"U: Published Language (versioned events)<br/>D: Anticorruption Layer + inbox"| QLT
  KNW -->|"U: Open Host Service (REST + OpenAPI)<br/>D: customer, with an Anticorruption Layer"| QLT
  IDN -->|"Conformist (OIDC tokens, realm roles)"| TRC
  IDN -->|Conformist| QLT
  IDN -->|Conformist| KNW
```

U marks the upstream side of a relationship and D the downstream side.

## Relationships

| Upstream | Downstream | Patterns | Integration | Contract | Consistency |
| --- | --- | --- | --- | --- | --- |
| Traceability | Quality | Published Language upstream; Anticorruption Layer downstream | RabbitMQ topic exchange `qualitrace.events`; transactional outbox in Traceability; inbox in Quality | One JSON Schema per event in `docs/contracts/events/` (phase 2), validated by producer and consumer tests | Eventual: Quality may lag behind by seconds |
| Knowledge | Quality | Customer/Supplier, with Quality as the customer; Open Host Service upstream; Anticorruption Layer downstream | HTTP under `/api/v1`, with a timeout, retries on reads, a circuit breaker and a bulkhead (§3.5) | OpenAPI exported to `docs/contracts/openapi/`; consumer-driven contract tests (ADR-0017) | Synchronous but never blocking: the nonconformity is saved first |
| Identity | Traceability, Quality, Knowledge and the gateway | Conformist | OIDC: the gateway and each service validate JWTs | Realm export in `infra/keycloak/` (phase 1) | Not applicable |

Traceability and Knowledge follow **Separate Ways**: they share no data and never call each other.

The Angular app and the gateway are not bounded contexts. The app is a client of the services' open host services, reached through the gateway.

## How each boundary protects its model

- **Traceability → Quality.** Quality never reads `traceability_db`. Its consumer translates each integration event into a `LotSnapshot` that keeps only what Quality needs. Changes to Traceability's internal model do not reach Quality as long as the published event schemas hold. A breaking change gets a new routing key version (`.v2`), and `.v1` keeps flowing until no consumer needs it.
- **Knowledge → Quality.** Quality states what it needs (a category, a suggested severity and a rationale) in its own `ClassificationSuggestion` value object. The adapter maps Knowledge's response into it, and Quality's code never sees Knowledge's DTOs. If Knowledge is down, the suggestion is "unavailable" and the nonconformity flow goes on.
- **Identity → every service.** Services accept tokens as Keycloak issues them, which is what makes them conformist. Each one maps realm roles to its own permissions in the web adapter, so domain code never sees a token.

## No shared kernel

Services share no code: there is no common library of domain types or DTOs. Each service owns its model. The only shared artifacts are the contracts, event schemas and OpenAPI documents, kept as files under `docs/contracts/`. Duplicating a small type such as the lot code in Quality's snapshot costs less than tying the release cycles of two services together.

## Why separate services

The master prompt (§2.2) asks each service to justify its existence by a distinct bounded context. It also asks phase 0 to propose a merge if two contexts should be one module.

| Criterion | Traceability | Quality | Knowledge |
| --- | --- | --- | --- |
| Meaning of "lot" | The tracked unit itself: quantity, genealogy, lifecycle | Only the subject of an inspection, seen through a snapshot | Not used |
| Actors | Production operators | Inspectors, quality managers, auditors | Everyone, plus the Quality service |
| What drives change | Production processes and plant layout | The quality management system, audits and regulations | The document corpus, models and prompts |
| Consistency | Strong: consumption and recall must be atomic | Eventual for lot data; strong within a nonconformity | Read-mostly and allowed to degrade |
| If it stops | Production stops | Quality work stops; production goes on | Only answers and suggestions stop |
| Technology | Java | Java | Python, for its machine learning ecosystem |

**Assessment.** A modular monolith holding Traceability and Quality would meet today's functional requirements at a lower operational cost, and for a small team it would be a reasonable choice. The two contexts stay separate services for two reasons. First, their language, actors, change drivers and consistency needs differ, as the table shows. Second, the project's learning goals (outbox, inbox, anticorruption layer, contract tests) need a real process boundary. Knowledge stays separate because of its Python ecosystem, and because it is an optional dependency that must fail without taking the other services down. **No merge is proposed.**

If operational cost ever outweighs those goals, the hexagonal structure ([ADR-0001](adr/0001-hexagonal-architecture-and-ddd.md)) keeps a merge into one deployable cheap. The domain and application layers do not depend on how they are deployed.

## Integration catalog

| Event | Routing key | Producer | Consumers | Purpose |
| --- | --- | --- | --- | --- |
| `LotCreated` | `traceability.lot.created.v1` | Traceability | Quality | Add the lot to the snapshot |
| `LotQuarantined` | `traceability.lot.quarantined.v1` | Traceability | Quality | Mark the lot as quarantined in the snapshot |
| `LotReleased` | `traceability.lot.released.v1` | Traceability | Quality, if [OQ-11](../domain/invariants.md#oq-11-lot-events-consumed-by-quality) is accepted | Mark the lot as released in the snapshot |
| `LotRecalled` | `traceability.lot.recalled.v1` | Traceability | Quality | Mark the lot as recalled in the snapshot |

Every message carries `message_id` (the inbox key), `correlation_id` and `traceparent` (§3.4). Phase 2 defines the payload schemas.

Synchronous APIs: Quality calls Knowledge's classification endpoint (phase 4), and the Angular app calls every service through the gateway (phases 2 to 6).
