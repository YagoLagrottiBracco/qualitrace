# Gateway

The single entry point of the web app to the QualiTrace APIs, built on Spring Cloud Gateway Server Web MVC ([ADR-0008](../../docs/architecture/adr/0008-api-gateway-with-spring-cloud-gateway.md)). The gateway holds no business rules: it belongs to no bounded context.

## Responsibilities

- Route `/api/v1` requests to Traceability, Quality and Knowledge (phase 5).
- Validate the access tokens that Keycloak issues, and apply CORS, security headers and a basic rate limit (phase 5).
- Forward the correlation ID and the trace context to the services (phase 5).

Phase 1 delivers the skeleton: the application with its health probes, its image and its tests.

## Endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/actuator/health/liveness` | Liveness probe |
| GET | `/actuator/health/readiness` | Readiness probe, which the Docker health check calls |

## Events

None. The gateway neither publishes nor consumes events.

## Configuration

| Variable | Default | Meaning |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | HTTP port |
| `JDK_JAVA_OPTIONS` | Set by the image: `-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError` | JVM options |

Spring Boot reads any other property from the environment too, such as `SPRING_THREADS_VIRTUAL_ENABLED` for `spring.threads.virtual.enabled`. Virtual threads are on.

## Run

`task up` runs the gateway in the local stack, from the image that [`services/jvm-service.Dockerfile`](../jvm-service.Dockerfile) builds. To run it on the host instead, stop its container first, because both use port 8080:

```bash
docker compose --env-file .env --file infra/compose/docker-compose.yml stop gateway
./gradlew :services:gateway:bootJar
java -jar services/gateway/build/libs/gateway.jar
```

## Tests

| Command | Runs |
| --- | --- |
| `./gradlew :services:gateway:test` | The unit tests (none yet) |
| `./gradlew :services:gateway:integrationTest` | The integration tests: the health probes, through MockMvc |
| `task java:lint`, `task java:typecheck` | Formatting, and compilation with Error Prone, for every JVM service |

The [testing strategy](../../docs/testing/strategy.md) describes the suites.
