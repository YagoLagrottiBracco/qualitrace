# Traceability

The Traceability bounded context: production lots, production steps, genealogy, quarantine, release and recall ([context map](../../docs/architecture/context-map.md)). It is a Spring Boot service, built as a hexagon ([ADR-0001](../../docs/architecture/adr/0001-hexagonal-architecture-and-ddd.md)).

## Responsibilities

- Create lots, each with a quantity, a unit and a code in the format `{PLANT}-{YYYYMMDD}-{SEQ4}`.
- Record production steps, which consume input lots and produce an output lot, and keep the genealogy between them.
- Quarantine a lot with a reason, release it with a justification, and recall it together with every descendant.
- Answer genealogy queries: ancestors and descendants, up to a configurable depth.
- Publish an integration event for each lot change, through a transactional outbox.

The rules are invariants T1 to T6 of the master prompt, plus the implicit rules of the [invariants](../../docs/domain/invariants.md). The project owner implements the `domain` package, against tests written first (hybrid learning mode, §9).

Phase 1 delivers the skeleton: the application with its health probes, its image, and the architecture tests that guard the hexagon. Phase 2 builds the service.

## Structure

```text
src/main/java/com/qualitrace/traceability/
  domain/        aggregates, value objects, domain events and exceptions, in plain Java
  application/   use cases, with their inbound and outbound ports
  adapter/       REST controllers, persistence, the outbox and its relay
  config/        Spring wiring
```

Dependencies point inward, from the adapters to the application to the domain, and the domain depends on nothing but the JDK. The ArchUnit tests in `src/architectureTest` fail the build on any violation.

## Endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/actuator/health/liveness` | Liveness probe |
| GET | `/actuator/health/readiness` | Readiness probe, which the Docker health check calls |

Phase 2 adds the lots API under `/api/v1` and exports its OpenAPI document to `docs/contracts/openapi/`.

## Events

Published from phase 2 to the topic exchange `qualitrace.events` ([integration catalog](../../docs/architecture/context-map.md#integration-catalog)):

| Event | Routing key |
| --- | --- |
| `LotCreated` | `traceability.lot.created.v1` |
| `LotQuarantined` | `traceability.lot.quarantined.v1` |
| `LotReleased` | `traceability.lot.released.v1` |
| `LotRecalled` | `traceability.lot.recalled.v1` |

It consumes no events.

## Configuration

| Variable | Default | Meaning |
| --- | --- | --- |
| `SERVER_PORT` | `8081` | HTTP port |
| `JDK_JAVA_OPTIONS` | Set by the image: `-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError` | JVM options |

Phase 2 adds the connections to its database, `traceability_db` ([ADR-0004](../../docs/architecture/adr/0004-database-per-service-with-postgresql.md)), and to RabbitMQ.

## Run

`task up` runs the service in the local stack. To run it on the host instead, stop its container first, because both use port 8081:

```bash
docker compose --env-file .env --file infra/compose/docker-compose.yml stop traceability
./gradlew :services:traceability:bootJar
java -jar services/traceability/build/libs/traceability.jar
```

## Tests

| Command | Runs |
| --- | --- |
| `./gradlew :services:traceability:test` | The unit tests (none yet; the domain tests come in phase 2) |
| `./gradlew :services:traceability:architectureTest` | The ArchUnit rules of the hexagon |
| `./gradlew :services:traceability:integrationTest` | The integration tests: the health probes, through MockMvc |

`task verify` runs them with every other check. The [testing strategy](../../docs/testing/strategy.md) describes the suites.
