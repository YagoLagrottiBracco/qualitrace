---
status: accepted
date: 2026-12-14
decision-makers: Claude Code, on the owner's delegation (amendment A6)
---

# ADR-0019: Local environment with Docker Compose profiles

## Context and Problem Statement

The master prompt asks for Docker Compose with the profiles `core`, `observability` and `ai`, driven by the Taskfile (§4, §7). `task up` must start the stack with green health checks (phase 1 gate), and a newcomer must run the project from `docs/operations/local-setup.md` in less than 30 minutes (§1). No secret may live in the repository (§3.6). The stack runs on a developer's laptop: the owner's has 15 GiB of RAM, shared with an IDE and a browser.

What runs in the local stack, how is it started and configured, and how is it kept small and safe?

## Decision Drivers

- One command starts a healthy stack, and a failed container fails that command.
- No secret in the repository, and no secret to invent or type by hand.
- The memory of a laptop: optional parts stay off by default, and every container has a limit.
- Nothing listens beyond the developer's machine.
- The images that run locally are the ones that CI builds and scans.

## Considered Options

1. Compose with three profiles, the services built from their Dockerfiles and run in containers, and secrets generated into `.env`
2. Compose for the infrastructure only, with the services always run from an IDE or the command line
3. Fixed development passwords written in the Compose file
4. A local Kubernetes cluster (kind) instead of Compose

## Decision Outcome

Chosen option: **1**, because it meets every driver, and the services can still run on the host when a developer wants to debug one.

**Profiles.** [`infra/compose/docker-compose.yml`](../../../infra/compose/docker-compose.yml), project `qualitrace`:

| Profile | Containers |
| --- | --- |
| `core` | PostgreSQL with pgvector ([ADR-0004](0004-database-per-service-with-postgresql.md)), RabbitMQ with its management UI, Keycloak ([ADR-0007](0007-authentication-with-keycloak-oidc-and-pkce.md)), and the gateway, Traceability, Quality and Knowledge, built from their Dockerfiles |
| `observability` | OpenTelemetry Collector, Jaeger, Prometheus and Grafana, with their configuration in `infra/otel`, `infra/prometheus` and `infra/grafana` |
| `ai` | Ollama, the local language model for phase 4 |

**Entry point.** The Taskfile wraps Compose ([ADR-0003](0003-monorepo-layout-and-taskfile.md)). `task up` creates `.env` when needed, builds the images and runs `docker compose up --wait`, which fails when a container exits or stays unhealthy; `PROFILES=core,observability,ai` selects the profiles, `core` by default. `task down` keeps the data, `task reset` deletes it after a confirmation, and `task ps` and `task logs` show the state. A developer can stop one service's container and run that service from the IDE on the same port, against the same infrastructure.

**Secrets.** [`.env.example`](../../../.env.example) lists every variable; an empty value marks a secret. `task env:init` runs [`scripts/env_init.py`](../../../scripts/env_init.py), which copies the example to `.env` with a random 43-character secret for each empty value, and later only appends the keys that `.env` lacks, so a value set by hand is never replaced. The Compose file requires every secret with `${VAR:?run task env:init}`, so a missing one stops Compose before any container starts. `.env` is ignored by Git and by the Docker build context.

**Network.** Every published port listens on 127.0.0.1 only:

| Port | Container |
| --- | --- |
| 8080, 8081, 8082, 8083 | gateway, Traceability, Quality, Knowledge |
| 8180 | Keycloak |
| 5432 | PostgreSQL |
| 5672 and 15672 | RabbitMQ: AMQP and the management UI |
| 4317 and 4318 | OpenTelemetry Collector: OTLP over gRPC and HTTP |
| 16686 | Jaeger UI |
| 9090 | Prometheus |
| 3000 | Grafana |
| 11434 | Ollama |

The web app's development server (4200) and Storybook (6006) run on the host, outside Compose.

**Health checks.** Every container has one, except the OpenTelemetry Collector, whose image has no shell and no HTTP client. Several images have neither curl nor wget, so each check uses what its image has:

- The JVM services and Keycloak: bash sends an HTTP request through `/dev/tcp` to the readiness probe, on Keycloak's management port 9000.
- Knowledge: Python's standard library calls `/health/ready`.
- PostgreSQL: `pg_isready` over TCP, because on the first start the image runs the init script on a server that listens on its socket only.
- RabbitMQ: `rabbitmq-diagnostics check_port_connectivity`, every 30 seconds, because each check starts an Erlang VM. The container runs as the `rabbitmq` user: as root, the check could create the Erlang cookie before the server did, and the server could not read it.

**Images.** One Dockerfile builds the three JVM services from the repository root, and Knowledge has its own. Both use multi-stage builds with BuildKit cache mounts, run as an unprivileged user, and split the application into layers that change at different rates. The three JVM builds take turns with their Gradle cache, because Gradle cannot coordinate its cache locks with a build in another container ([runbook](../../operations/runbook.md#a-jvm-image-build-fails-timeout-waiting-to-lock-journal-cache)). They can also start from given Gradle dependencies, which CI uses to avoid downloading them on every run ([ADR-0021](0021-gradle-dependencies-of-ci-image-builds.md)); a local build needs none. Docker Engine 25 or newer is needed for the start interval of the health checks.

**Memory.** Each container has a limit. Measured on 2026-12-14, idle, with every profile running:

| Container | Limit | Used |
| --- | --- | --- |
| Keycloak | 1 GiB | 575 MiB |
| gateway, Traceability, Quality | 384 MiB each | 184, 138 and 138 MiB |
| Knowledge | 256 MiB | 41 MiB |
| PostgreSQL | 256 MiB | 42 MiB |
| RabbitMQ | 384 MiB | 100 MiB |
| OpenTelemetry Collector | 256 MiB | 42 MiB |
| Jaeger | 512 MiB | 18 MiB |
| Prometheus | 512 MiB | 55 MiB |
| Grafana | 384 MiB | 268 MiB |
| Ollama | 6 GiB | 305 MiB, with no model loaded |

The `core` profile uses about 1.2 GiB, and every profile together about 1.9 GiB.

**Keycloak** runs in development mode (`start-dev`): HTTP, no TLS, with its database in the shared PostgreSQL server. It imports the realm at startup and skips it when the realm already exists.

**Grafana** gets its Prometheus data source as code, and it does not download its preinstalled plugins at startup. Traces are read in the Jaeger UI: Grafana's Jaeger data source (plugin 13.0.9) asks Jaeger for `/api/services`, which Jaeger 2.23 no longer serves.

### Consequences

- Good, because `task up` gives a newcomer the whole system, healthy, without a single value to invent.
- Good, because a restart of the `core` profile takes about 90 seconds on the owner's machine, most of it Keycloak's start, and the stack fits in about 2 GiB.
- Good, because the services run in the images that CI builds and scans.
- Bad, because the first `task up` on a machine without caches downloads about 5 GB of images, 3.5 GB of them for Ollama alone, and the Gradle and Python dependencies. With an empty cache, the three JVM images took about six minutes to build on the owner's machine, one after the other.
- Bad, because the init scripts and the realm import run only on an empty volume: a change to either needs `task reset`, which deletes the local data.
- Bad, because Keycloak's development mode, the shared database server and the plain HTTP are not a production setup. A deployment (phase 8) needs its own configuration.
- Neutral, because Grafana shows no traces until phase 5 settles the trace back end: Jaeger, with a compatible Grafana data source, or Tempo, which the master prompt also allows (§4).

### Confirmation

- The phase 1 gate: `task up` succeeds with every health check green. The phase 1 report records the run, the checks of the databases and of the realm, and a test span that reaches Jaeger through the collector.
- CI builds the images and starts the `core` profile with `task up`.
- `scripts/test_env_init.py` covers the generation of `.env`.

## Pros and Cons of the Options

### Compose with profiles, services in containers and generated secrets

- Good, because one command starts everything, and the profiles keep the optional parts off.
- Good, because the health checks and `--wait` turn "it started" into "it is ready".
- Bad, because the service images must be rebuilt to run changed code in the stack. Running the service under development on the host avoids that.

### Compose for the infrastructure only

- Good, because nothing is built before the infrastructure starts.
- Bad, because a newcomer would start four services by hand, with four toolchains, before seeing the system work, and the images that CI builds would never run locally.

### Fixed development passwords in the Compose file

- Good, because it needs no script.
- Bad, because the repository would hold passwords, which §3.6 forbids, and every clone would share them.

### A local Kubernetes cluster

- Good, because it is closer to a production deployment.
- Bad, because it is heavier and slower for daily work, and it needs manifests that the project does not have yet. The master prompt makes kind and Helm an option for phase 8.

## More Information

- [Compose profiles](https://docs.docker.com/compose/how-tos/profiles/), [`docker compose up --wait`](https://docs.docker.com/reference/cli/docker/compose/up/), and [the HEALTHCHECK instruction](https://docs.docker.com/reference/dockerfile/#healthcheck).
- The [local setup guide](../../operations/local-setup.md) and the [runbook](../../operations/runbook.md) describe the daily use and the problems met so far.
- Revisit when the stack outgrows a laptop, or when the deployment target of phase 8 is chosen.
