# Local setup

This guide takes a machine with nothing installed to a running QualiTrace stack, then to a working development environment. The goal is under 30 minutes on a clean machine (§1); the phase 8 gate times it. [ADR-0019](../architecture/adr/0019-local-environment-with-docker-compose-profiles.md) explains how the local stack is built, and the [runbook](runbook.md) covers the problems met so far.

## What you need

To run the stack, you need Git, Docker, Task and uv. The services are built inside Docker, so neither a JDK nor Node.js is needed. To develop and run the checks, you also need a JDK and Node.js.

| Tool | Version | Used for | How to install |
| --- | --- | --- | --- |
| [Git](https://git-scm.com/downloads) | Any recent release | Cloning the repository | The package manager of your system |
| [Docker Engine](https://docs.docker.com/engine/install/) | 25.0 or newer | Running the stack, and the workflow linter in `task lint`. The health checks use a start interval, which needs Engine 25.0. | Docker Desktop on macOS and Windows; Docker Engine on Linux |
| Docker Compose | Version 2 or newer | `task up` and the other stack commands | Included with Docker Desktop and Docker's own packages. With Ubuntu's `docker.io` package, install `docker-compose-v2`. |
| Docker Buildx | Any recent release | Building the images with BuildKit, which their cache mounts require | Included with Docker Desktop and Docker's own packages. With Ubuntu's `docker.io` package, install `docker-buildx`. |
| [Task](https://taskfile.dev/installation/) | 3.55.0 | Every command of the project | One of the installers on its site |
| [uv](https://docs.astral.sh/uv/getting-started/installation/) | 0.13.15 | The repository scripts and the Knowledge service. It installs the Python they need. | The standalone installer on its site |
| JDK (Eclipse Temurin) | 25 | Building and testing the Java services | [SDKMAN](https://sdkman.io): `sdk install java 25.0.5.1+2-tem`, or a package from [adoptium.net](https://adoptium.net) |
| [Node.js](https://nodejs.org) | 26.15.0 | The web app, Storybook and the Markdown linter | [nvm](https://github.com/nvm-sh/nvm): `nvm install` in `apps/web`, which reads `.nvmrc` |

[ADR-0002](../architecture/adr/0002-verified-versions-and-update-policy.md) records the exact versions the project was verified with. On Linux, your user needs access to the Docker daemon, for example through the `docker` group.

The stack needs about 1.2 GiB of memory for the `core` profile, and about 1.9 GiB with every profile. The first start downloads about 5 GB of images for every profile, 3.5 GB of them for Ollama alone, which only the `ai` profile uses.

## Run the stack

```bash
git clone https://github.com/YagoLagrottiBracco/qualitrace.git
cd qualitrace
task up
task ps
```

`task up` does three things:

1. It creates `.env` from [`.env.example`](../../.env.example), with a new random secret for each password. The file stays on your machine: Git ignores it.
2. It builds the images of the four services.
3. It starts the `core` profile and waits until every health check passes. If a container fails or stays unhealthy, the command fails.

The first run downloads the images and the build dependencies. The three JVM images take turns with their Gradle cache, so they build one after the other: on the owner's machine, about six minutes with an empty cache. Later, `task up` took about three minutes after a code change, and under 30 seconds when nothing had changed. `task ps` lists the containers and their health.

### Profiles

| Profile | Starts | Command |
| --- | --- | --- |
| `core` | PostgreSQL, RabbitMQ, Keycloak, the gateway, Traceability, Quality and Knowledge | `task up` |
| `observability` | The OpenTelemetry Collector, Jaeger, Prometheus and Grafana | `task up PROFILES=core,observability` |
| `ai` | Ollama, the local language model of phase 4 | `task up PROFILES=core,ai` |

### Addresses and credentials

Every port listens on `127.0.0.1` only. The passwords are in your `.env`. Read one with, for example, `grep '^KEYCLOAK_ADMIN_PASSWORD=' .env`.

| What | Address | Sign in with |
| --- | --- | --- |
| Gateway | <http://localhost:8080/actuator/health/readiness> | — |
| Traceability | <http://localhost:8081/actuator/health/readiness> | — |
| Quality | <http://localhost:8082/actuator/health/readiness> | — |
| Knowledge | <http://localhost:8083/health/ready> | — |
| Keycloak administration | <http://localhost:8180/admin/> | `KEYCLOAK_ADMIN_USER` and `KEYCLOAK_ADMIN_PASSWORD` |
| The `qualitrace` realm's OpenID configuration | <http://localhost:8180/realms/qualitrace/.well-known/openid-configuration> | — |
| RabbitMQ management | <http://localhost:15672> | `RABBITMQ_USER` and `RABBITMQ_PASSWORD` |
| PostgreSQL | `localhost:5432` | Each service's database user: `traceability`, `quality`, `knowledge` or `keycloak`, with its password |
| Jaeger (`observability`) | <http://localhost:16686> | — |
| Prometheus (`observability`) | <http://localhost:9090> | — |
| Grafana (`observability`) | <http://localhost:3000> | `GRAFANA_ADMIN_USER` and `GRAFANA_ADMIN_PASSWORD` |
| Ollama (`ai`) | <http://localhost:11434> | — |

The realm has five demo users, `operator`, `inspector`, `manager`, `auditor` and `admin`, who share the password `DEMO_USERS_PASSWORD`. Each one holds one of the five QualiTrace roles, such as `QUALITY_INSPECTOR` for `inspector`. They sign in to the web app from phase 6.

Phase 1 serves only the health endpoints; the APIs arrive from phase 2.

### Stop and reset

- `task down` stops the stack and keeps its data.
- `task reset` stops the stack and deletes its volumes: the databases, the queues and the downloaded models. It asks for confirmation first. Run it after a change to the database init script or to the Keycloak realm, because both apply only to empty volumes.
- `task logs` follows the logs of every container, and `task logs SERVICE=keycloak` of one.

## Develop

Install the Git hooks once. They check whitespace, YAML, merge markers, private keys, the Markdown style and the GitHub Actions workflows before each commit, and the commit message after it:

```bash
task setup
```

Then run every check required before a commit:

```bash
task verify
```

The first run downloads the Gradle, npm and Python dependencies. After that, `task verify` took about 100 seconds on the owner's machine. `task check` skips the tests and runs everything else, and the [testing strategy](../testing/strategy.md) lists the test commands. `task --list` shows every task.

The web app and Storybook run on the host, outside Docker:

| Command | Address |
| --- | --- |
| `task web:serve` | <http://localhost:4200>, rebuilt on every change |
| `task storybook` | <http://localhost:6006> |

The [contribution guide](../../CONTRIBUTING.md) explains the branches, the commits and the test-driven workflow.

## What has been verified

On 2026-12-14, these steps ran on Linux Mint 22.3, which is based on Ubuntu 24.04, with Docker Engine 29.1.3, Docker Compose 2.40.3 and Docker Buildx 0.39.1. CI runs `task up` on every pull request, on GitHub's Ubuntu 26.04 runner.

macOS, Windows with WSL 2 and Podman have not been tried. Nor has a timed run on a clean machine, which is the phase 8 gate.
