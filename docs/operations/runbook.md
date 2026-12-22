# Runbook

How to operate the local stack, and what to do about the problems met so far. The [local setup guide](local-setup.md) starts the stack, and [ADR-0019](../architecture/adr/0019-local-environment-with-docker-compose-profiles.md) explains how it is built. Every real problem goes into the [troubleshooting](#troubleshooting) section, with its cause and its fix (§11).

## Daily operations

| Task | Command |
| --- | --- |
| Start the stack and wait until it is healthy | `task up`, or `task up PROFILES=core,observability,ai` |
| See the containers and their health | `task ps` |
| Follow the logs | `task logs`, or `task logs SERVICE=keycloak` for one container |
| Stop the stack and keep the data | `task down` |
| Stop the stack and delete the data | `task reset`, after a confirmation |

The commands below call Docker Compose directly. To shorten them, define an alias in the repository root:

```bash
alias qt-compose='docker compose --env-file .env --file infra/compose/docker-compose.yml'
```

## Reset the data

### Everything

`task reset` deletes the volumes: every database, the RabbitMQ queues and the Ollama models. The next `task up` starts from empty volumes, so it runs the database init script and imports the Keycloak realm again. Run it after a change to [`infra/postgres/init/`](../../infra/postgres/init/) or to [the realm](../../infra/keycloak/realm-qualitrace.json), because both apply only to empty volumes.

### One database

To empty a single service's database, drop it and create it again as the init script does. For example, for Quality:

```bash
qt-compose exec postgres psql --username postgres \
  --command 'DROP DATABASE quality_db WITH (FORCE)' \
  --command 'CREATE DATABASE quality_db OWNER quality' \
  --command 'REVOKE ALL ON DATABASE quality_db FROM PUBLIC'
```

`knowledge_db` also needs the pgvector extension back:

```bash
qt-compose exec postgres psql --username postgres --dbname knowledge_db \
  --command 'CREATE EXTENSION vector'
```

`WITH (FORCE)` closes the open connections first. From phase 2, the service recreates its tables with its migrations at its next start.

### The secrets

`.env` and the volumes go together. PostgreSQL, RabbitMQ and Keycloak store their passwords when their volume is first created, so a new `.env` does not change them. To replace the local secrets, delete `.env`, run `task reset`, then `task up`.

## Inspect

| What | How |
| --- | --- |
| A database | `qt-compose exec postgres psql --username quality --dbname quality_db` |
| The queues and exchanges | The management UI at <http://localhost:15672> |
| The realm, users and clients | The administration console at <http://localhost:8180/admin/> |
| A service's health | `curl http://localhost:8081/actuator/health/readiness` for Traceability; the [setup guide](local-setup.md#addresses-and-credentials) lists every address |
| Traces, metrics and dashboards | Jaeger, Prometheus and Grafana, with the `observability` profile |

## Troubleshooting

### The image build fails: "the --mount option requires BuildKit"

- **Cause.** Docker could not find the Buildx plugin, so it built with the legacy builder, which does not support the cache mounts of the Dockerfiles. Ubuntu's `docker.io` package does not include Buildx.
- **Fix.** Install Buildx: the `docker-buildx` package with Ubuntu's `docker.io`, or `docker-buildx-plugin` with Docker's own packages. `docker buildx version` confirms it.

### A JVM image build fails: "Timeout waiting to lock journal cache"

- **Cause.** Compose builds the three JVM images at once, and their Gradle builds shared one cache mount. When a Gradle build needs a cache lock that another one holds, it asks the holder to release it, over localhost. Docker's default builder runs each build step in its own network namespace, so the request never arrives, and the waiting build gives up after 60 seconds. It failed two of the first three CI runs, where the cache starts empty and the first build holds the lock for more than a minute. With a warm cache, the builds finish sooner, which hid the problem on a developer machine.
- **Fix.** The cache mount in `services/jvm-service.Dockerfile` sets `sharing=locked`: BuildKit gives the cache to one build at a time, and the other builds wait for it. The three Gradle builds now run one after the other, and the second and third reuse what the first one downloaded. On the owner's machine, with an empty cache, the old Dockerfile failed in the same way after 85 seconds, and the fixed one built the three images in six minutes.

### A JVM image build fails in CI: "Received status code 429 from server: Too Many Requests"

- **Cause.** Maven Central and the Gradle Plugin Portal limit how fast a client may download. CI builds the JVM images on a new runner each time, whose Gradle cache mount starts empty, so every run downloaded every dependency of the three services again. One run of phase 1, on pull request #4, hit the limit: both repositories answered 429, and the image build failed.
- **Fix.** The image builds in CI now start from the Gradle dependencies that the Java job saved, and download only what changed since then ([ADR-0021](../architecture/adr/0021-gradle-dependencies-of-ci-image-builds.md)). If it still happens, for example right after an update of many dependencies, rerun the failed jobs, with `gh run rerun <run-id> --failed` or from the run's page: the limit is temporary.

### RabbitMQ exits at startup with `eacces` on `.erlang.cookie`

- **Cause.** The health check ran as root before the server had started. It created the Erlang cookie in the data volume, owned by root, and the server, which runs as the `rabbitmq` user, could not read it.
- **Fix.** The Compose file runs the container as `rabbitmq`, so the check and the server share the user. A volume created before that fix still holds the root-owned cookie: `task reset` removes it.

### Keycloak logs "Realm 'qualitrace' already exists. Import skipped"

- **Cause.** This is expected. Keycloak imports the realm only when its database does not have it yet.
- **Fix.** After a change to the realm file, run `task reset`, which deletes the Keycloak database along with the others.

### The Keycloak account console refuses the demo users

- **Symptom.** A demo user signs in, but the account console cannot load their profile: its API answers 401.
- **Cause.** The realm file gives each demo user exactly one QualiTrace role. They do not hold the realm's default roles, which include access to the account console. Their tokens carry only the role that the APIs check.
- **Fix.** Manage the demo users in the administration console.

### A script that signs in to Keycloak gets HTTP 400 after it posts the login form

- **Cause.** Keycloak sets its cookies with the `Secure` flag, even on `http://localhost`. Browsers send such cookies to `localhost`, which they treat as a secure origin, but most HTTP client libraries do not send them over plain HTTP, Python's cookie jar for one. Keycloak then misses its session cookie and rejects the form.
- **Fix.** In a local test script only, clear the `Secure` flag of the received cookies before posting the form.

### Grafana's Jaeger data source fails its test with a 404

- **Cause.** Grafana's Jaeger data source (plugin 13.0.9) asks Jaeger for `/api/services`. Jaeger 2.23 no longer serves it: it serves the `/api/v3` query API.
- **Fix.** Grafana has no Jaeger data source for now. Read traces in the Jaeger UI at <http://localhost:16686>. Phase 5 settles the trace back end.

### Grafana reaches its memory limit at startup

- **Cause.** Grafana downloads its preinstalled plugins at each start, which took it to its earlier 256 MiB limit.
- **Fix.** The Compose file turns the download off (`GF_PLUGINS_PREINSTALL_DISABLED`) and gives Grafana 384 MiB. It used 205 to 268 MiB in the measurements.

### Trivy fails the image scan in CI

- **Cause.** A high or critical vulnerability with a fix appeared in an image. Phase 1 met two:
  - CVE-2026-136270 in glibc, in the JVM images: the Temurin base image did not have the fixed Ubuntu package yet.
  - CVE-2025-47273 in setuptools 70.3.0, in the Knowledge image: pip vendors part of setuptools, and the bill of materials that pip ships declares that version.
- **Fix.** Both runtime images apply the operating system's security updates when they are built, and the Knowledge image removes pip, which the service does not use at runtime. For a new finding, rebuild with fresh base images (`qt-compose build --pull`), then update the affected dependency or base image.

### uv warns "Failed to hardlink files; falling back to full copy"

- **Cause.** uv links packages from its cache into the virtual environment, and links cannot cross file systems. The cache sits in the home directory, and the repository may sit on another file system, as on the owner's NTFS partition.
- **Fix.** The Knowledge project sets `link-mode = "copy"` in its `pyproject.toml`, so uv copies the packages and no longer warns.

### Executable files lose their executable bit

- **Cause.** On NTFS and exFAT, Git cannot read the executable bit (`core.filemode=false`).
- **Fix.** Stage executables explicitly, for example `git add --chmod=+x gradlew` ([contribution guide](../../CONTRIBUTING.md#filesystems-without-unix-permissions)).

### Integration tests warned about Mockito's agent and class data sharing

- **Cause.** Spring Boot's test support brings Mockito, which attached itself to the JVM at runtime. The JDK warns about such agents and will forbid them. Loading the agent at startup extends the bootstrap class path, and the JVM then warns that class data sharing covers only part of the classes.
- **Fix.** The Gradle conventions load Mockito as a Java agent at startup, as Mockito's documentation recommends, and turn class data sharing off in the integration tests. Neither warning appears anymore.
