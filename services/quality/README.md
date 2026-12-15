# Quality

The Quality bounded context: inspection templates, inspections, nonconformities, corrective actions (CAPA) and the quality indicators ([context map](../../docs/architecture/context-map.md)). It is a Spring Boot service, built as a hexagon ([ADR-0001](../../docs/architecture/adr/0001-hexagonal-architecture-and-ddd.md)).

## Responsibilities

- Manage inspection templates, whose items are yes or no, numeric with limits, or text, and may be mandatory or critical.
- Run and complete inspections on lots. A failed critical item opens one nonconformity.
- Take each nonconformity through analysis, severity, corrective actions, the effectiveness check and closure, recording the author, time and reason of every transition.
- Serve a dashboard of open nonconformities, overdue corrective actions and failed inspections.
- Keep a `LotSnapshot` of each lot, fed by Traceability's events, behind an anticorruption layer.
- Ask Knowledge to classify a nonconformity, without ever blocking the main flow.

The rules are invariants Q1 to Q7 of the master prompt, plus the implicit rules of the [invariants](../../docs/domain/invariants.md). The project owner implements the `domain` package, against tests written first (hybrid learning mode, §9).

Phase 1 delivers the skeleton: the application with its health probes, its image, and the architecture tests that guard the hexagon. Phase 3 builds the service.

## Structure

```text
src/main/java/com/qualitrace/quality/
  domain/        aggregates, value objects, domain events and exceptions, in plain Java
  application/   use cases, with their inbound and outbound ports
  adapter/       REST controllers, the event consumer, persistence and the Knowledge client
  config/        Spring wiring
```

Dependencies point inward, from the adapters to the application to the domain, and the domain depends on nothing but the JDK. The ArchUnit tests in `src/architectureTest` fail the build on any violation.

## Endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/actuator/health/liveness` | Liveness probe |
| GET | `/actuator/health/readiness` | Readiness probe, which the Docker health check calls |

Phase 3 adds the inspection and nonconformity APIs under `/api/v1` and exports their OpenAPI document to `docs/contracts/openapi/`.

## Events

Consumed from phase 3, from the topic exchange `qualitrace.events`, through an inbox that drops duplicates and a dead-letter queue ([integration catalog](../../docs/architecture/context-map.md#integration-catalog)):

| Event | Routing key | Effect on the `LotSnapshot` |
| --- | --- | --- |
| `LotCreated` | `traceability.lot.created.v1` | Adds the lot |
| `LotQuarantined` | `traceability.lot.quarantined.v1` | Marks it quarantined |
| `LotReleased` | `traceability.lot.released.v1` | Marks it released ([amendment A10](../../docs/spec/amendments.md#2026-12-14-phase-0-gate)) |
| `LotRecalled` | `traceability.lot.recalled.v1` | Marks it recalled |

It publishes no integration events.

## Configuration

| Variable | Default | Meaning |
| --- | --- | --- |
| `SERVER_PORT` | `8082` | HTTP port |
| `JDK_JAVA_OPTIONS` | Set by the image: `-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError` | JVM options |

Phase 3 adds the connections to its database, `quality_db` ([ADR-0004](../../docs/architecture/adr/0004-database-per-service-with-postgresql.md)), and to RabbitMQ. Phase 5 adds the address of Knowledge and the resilience settings.

## Run

`task up` runs the service in the local stack. To run it on the host instead, stop its container first, because both use port 8082:

```bash
docker compose --env-file .env --file infra/compose/docker-compose.yml stop quality
./gradlew :services:quality:bootJar
java -jar services/quality/build/libs/quality.jar
```

## Tests

| Command | Runs |
| --- | --- |
| `./gradlew :services:quality:test` | The unit tests (none yet; the domain tests come in phase 3) |
| `./gradlew :services:quality:architectureTest` | The ArchUnit rules of the hexagon |
| `./gradlew :services:quality:integrationTest` | The integration tests: the health probes, through MockMvc |

`task verify` runs them with every other check. The [testing strategy](../../docs/testing/strategy.md) describes the suites.
