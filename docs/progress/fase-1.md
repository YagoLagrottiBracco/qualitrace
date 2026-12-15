# Phase 1 report: skeleton and local infrastructure

Phase 1 builds the skeleton: the monorepo, the local stack, a health check in each service, the web app with its first component, and continuous integration (§12.1). It has no business logic. Its gate is `task up` with green health checks and `task verify` green.

## Gate outcome

On 2026-12-15 the owner approved phase 1 and accepted the recommendation of each of the other three [questions](#questions-for-the-owner). Amendments [A11 to A13](../spec/amendments.md#2026-12-15-phase-1-gate) record them: `develop` becomes the default branch once the phase is released, and the coverage tools, markdownlint-cli2 and actionlint are approved. Phase 2 turns on the coverage threshold and the two linters. Three commits applied the decisions after the review: the amendments, the [CI/CD guide](../operations/ci-cd.md#dependabot), and this section.

The checks behind the gate:

- `task up` from empty volumes (`task reset --yes`, then `task up`) exited without error in 130 seconds, with the images already built. The seven containers of the `core` profile were healthy: PostgreSQL, RabbitMQ, Keycloak, the gateway, Traceability, Quality and Knowledge.
- With the `observability` profile added, Jaeger, Prometheus and Grafana were healthy too, a test span reached Jaeger through the OpenTelemetry Collector, and Prometheus scraped its five targets.
- `task verify` is green: lint and formatting, type checks, architecture tests, the docs check, and the unit and integration tests of every stack.
- CI is green on 5734921, the last commit before this report, in 3 min 33 s ([run 49423180240](https://github.com/YagoLagrottiBracco/qualitrace/actions/runs/49423180240)). Two earlier runs failed on a real problem in the image build, which 5734921 fixed: see [Problems found](#problems-found).

## Delivered

### Build and layout

- The monorepo of §7. Gradle 9.9.4 with the Kotlin DSL builds the JVM services, with three convention plugins in [`build-logic`](../../build-logic/src/main/kotlin) and one test suite per level: `test` and `integrationTest` in each service, and `architectureTest` in Traceability and Quality. uv manages Knowledge, and npm the web app.
- [`Taskfile.yml`](../../Taskfile.yml) remains the single entry point. It has every task of §7. The tasks of later phases (`test:e2e`, `contracts:export`, `contracts:check`, `demo:seed` and `ai:eval`) fail with a message that names the phase that brings each one.
- Git hooks through pre-commit (`task setup`), and a commit message check that enforces [ADR-0015](../architecture/adr/0015-commit-branch-and-release-conventions.md) in the hook and in CI. An EditorConfig.

### Services

- Skeletons of the gateway (Spring Cloud Gateway Server Web MVC), Traceability and Quality (Spring Boot 4.2 on Java 25, with virtual threads), and Knowledge (FastAPI on Python 3.15). Each one exposes a liveness and a readiness probe, written test-first: a command under [How to verify manually](#how-to-verify-manually) lists the red and green commits.
- Architecture tests that fail the build on a layer violation: ArchUnit in Traceability and Quality, import-linter in Knowledge, and eslint-plugin-boundaries for the Atomic Design levels of the web app.
- Formatting and static analysis: Spotless with google-java-format and Error Prone for Java ([ADR-0018](../architecture/adr/0018-java-formatting-and-static-analysis.md)); Ruff and mypy in strict mode for Knowledge and for the repository scripts; Prettier, ESLint, angular-eslint and typescript-eslint for the web app.

### Web app

- Angular with standalone components, zoneless change detection, and Tailwind CSS tokens in `@theme` ([ADR-0009](../architecture/adr/0009-frontend-stack-angular-tailwind-storybook.md)).
- Storybook with the accessibility and docs addons, and a first component, the [button atom](../../apps/web/src/app/shared/ui/atoms/button), with a story per state and Vitest tests.

### Local stack

- Docker Compose with the profiles `core`, `observability` and `ai` ([ADR-0019](../architecture/adr/0019-local-environment-with-docker-compose-profiles.md)). `task up`, `down`, `reset`, `ps` and `logs` drive it, and `task env:init` generates its secrets into `.env`, which Git ignores.
- PostgreSQL with pgvector, one database and one user per service, created by an [init script](../../infra/postgres) ([ADR-0004](../architecture/adr/0004-database-per-service-with-postgresql.md)). A service cannot connect to another service's database.
- The Keycloak realm `qualitrace` as code, imported at startup: the five roles of §3.6, a public web client that requires PKCE, the API client, and five demo users ([ADR-0007](../architecture/adr/0007-authentication-with-keycloak-oidc-and-pkce.md)).
- Images for the four services: multi-stage builds, an unprivileged user, the operating system's security updates, and layers split by how often they change. Every container has a memory limit and, except the OpenTelemetry Collector, whose image has no shell, a health check. Every port listens on `127.0.0.1` only.

### Continuous integration and updates

- A [CI workflow](../../.github/workflows/ci.yml) on GitHub Actions: commit messages; the docs and the repository tooling; the Java, Python and web checks; the images, the start of the `core` profile and a Trivy scan of the images; and a Trivy and OSV-Scanner scan of the lockfiles, Dockerfiles and secrets. A single `CI OK` check sums up the jobs. Every action is pinned to a commit.
- `CI OK` is now a required status check on `develop` and `main`, as the phase 0 report announced. Administrators are not exempt.
- [Dependabot](../../.github/dependabot.yml) for GitHub Actions, Gradle, npm, uv, the Dockerfiles, the Compose file and the pre-commit hooks, with grouped updates, majors apart, and a three-day cooldown for version updates.

### Documentation

- ADRs [0004](../architecture/adr/0004-database-per-service-with-postgresql.md), [0007](../architecture/adr/0007-authentication-with-keycloak-oidc-and-pkce.md), [0008](../architecture/adr/0008-api-gateway-with-spring-cloud-gateway.md), [0009](../architecture/adr/0009-frontend-stack-angular-tailwind-storybook.md), [0014](../architecture/adr/0014-testing-strategy-and-test-doubles.md), [0018](../architecture/adr/0018-java-formatting-and-static-analysis.md) and [0019](../architecture/adr/0019-local-environment-with-docker-compose-profiles.md), and the verified versions of every new component in [ADR-0002](../architecture/adr/0002-verified-versions-and-update-policy.md).
- The [local setup guide](../operations/local-setup.md), the [runbook](../operations/runbook.md) with 12 troubleshooting entries, the [CI/CD guide](../operations/ci-cd.md) and the [testing strategy](../testing/strategy.md).
- A README for each service and for the web app, a quick start in the [README](../../README.md), and the [changelog](../../CHANGELOG.md).

## Decisions

| Decision | Record |
| --- | --- |
| One PostgreSQL server, with one database and one user per service | [ADR-0004](../architecture/adr/0004-database-per-service-with-postgresql.md) |
| Keycloak with the authorization code flow and PKCE for the web app, realm roles in the access token, and the realm as code | [ADR-0007](../architecture/adr/0007-authentication-with-keycloak-oidc-and-pkce.md) |
| Spring Cloud Gateway Server Web MVC, the servlet variant, like the services | [ADR-0008](../architecture/adr/0008-api-gateway-with-spring-cloud-gateway.md) |
| Vitest as the test runner, Storybook with `@storybook/angular-vite`, and Atomic Design levels that ESLint enforces | [ADR-0009](../architecture/adr/0009-frontend-stack-angular-tailwind-storybook.md) |
| One test suite per level, in-memory fakes for internal ports, mocks only at external boundaries, and the coverage tools of each stack | [ADR-0014](../architecture/adr/0014-testing-strategy-and-test-doubles.md), and question 3 below |
| Spotless with google-java-format, and Error Prone, rather than Checkstyle | [ADR-0018](../architecture/adr/0018-java-formatting-and-static-analysis.md) |
| Compose profiles, secrets generated into `.env`, a health check and a memory limit on every container, and ports bound to `127.0.0.1` | [ADR-0019](../architecture/adr/0019-local-environment-with-docker-compose-profiles.md) |
| CI actions pinned to a commit; Dependabot with grouped updates, majors apart and a three-day cooldown | [ADR-0002](../architecture/adr/0002-verified-versions-and-update-policy.md#decision-outcome) |
| The Gradle action uses its open-source cache provider, not its default, proprietary one | [CI/CD guide](../operations/ci-cd.md#security-of-the-workflow) |
| The three JVM image builds take turns with their Gradle cache | [ADR-0019](../architecture/adr/0019-local-environment-with-docker-compose-profiles.md), [runbook](../operations/runbook.md#a-jvm-image-build-fails-timeout-waiting-to-lock-journal-cache) |
| Ruff and mypy check `scripts/` at the versions that Knowledge locks, so the repository has one version of each | This report |

## Problems found

The [runbook](../operations/runbook.md#troubleshooting) records each problem met in this phase, with its cause and fix, as §11 asks. The one that reached CI:

- **Parallel JVM image builds timed out on Gradle's cache lock.** Compose builds the three JVM images at once, and their Gradle builds shared one BuildKit cache mount. Gradle asks the holder of a busy lock to release it over localhost, and Docker's default builder gives each build step its own network namespace, so the request never arrived. The waiting builds gave up after 60 seconds, which failed two of the first three CI runs. A warm cache had hidden it on the development machine. It was reproduced there with an empty cache, and fixed by `sharing=locked` on the cache mount, which makes the builds take turns.

## How to verify manually

Requirements: the tools in the [local setup guide](../operations/local-setup.md#what-you-need).

```bash
git clone https://github.com/YagoLagrottiBracco/qualitrace.git
cd qualitrace
git switch --detach v0.2.0
task up
task ps
```

Expected: `task up` ends without an error, and `task ps` lists seven containers, each `(healthy)`. Then the probes:

```bash
for port in 8080 8081 8082; do curl -s "http://localhost:$port/actuator/health/readiness"; echo; done
curl -s http://localhost:8083/health/ready; echo
```

Expected: `{"status":"UP"}` four times.

A service cannot read another service's database:

```bash
docker compose --env-file .env --file infra/compose/docker-compose.yml exec postgres \
  psql --username quality --dbname traceability_db --command 'select 1'
```

Expected: `FATAL:  permission denied for database "traceability_db"`, then `DETAIL:  User does not have CONNECT privilege.`

The web client must use PKCE. Without a code challenge, Keycloak refuses the sign-in and redirects with an error:

```bash
curl -s -o /dev/null -w '%{http_code} %{redirect_url}\n' \
  'http://localhost:8180/realms/qualitrace/protocol/openid-connect/auth?client_id=qualitrace-web&response_type=code&scope=openid&redirect_uri=http%3A%2F%2Flocalhost%3A4200%2F'
```

Expected: `302`, and a redirect to `http://localhost:4200/` with `error=invalid_request` and `error_description=Missing+parameter%3A+code_challenge_method`.

The `observability` profile carries a trace from the collector to Jaeger. Send a test span over OTLP, then read it back from Jaeger:

```bash
task up PROFILES=core,observability
trace=$(openssl rand -hex 16)
now=$(date +%s%N)
curl -s -X POST http://localhost:4318/v1/traces -H 'Content-Type: application/json' --data @- <<EOF
{"resourceSpans": [{
  "resource": {"attributes": [{"key": "service.name", "value": {"stringValue": "smoke-test"}}]},
  "scopeSpans": [{"spans": [{"traceId": "$trace", "spanId": "$(openssl rand -hex 8)",
    "name": "smoke-span", "kind": 1, "startTimeUnixNano": "$now", "endTimeUnixNano": "$now"}]}]
}]}
EOF
echo
curl -s --retry 5 --retry-delay 1 --retry-all-errors --fail "http://localhost:16686/api/v3/traces/$trace" \
  | grep -o -E '"(smoke-test|smoke-span)"' | sort -u
```

Expected: `{"partialSuccess":{}}` from the collector, then `"smoke-span"` and `"smoke-test"` from Jaeger. The Jaeger UI at <http://localhost:16686> shows the trace too.

The checks, then the test-first history of the phase:

```bash
task setup
task verify
git log --oneline --reverse --no-merges v0.1.0..v0.2.0 | grep -E ' (test|feat)\('
```

Expected from `task verify`: `Ran 79 tests` and `OK` for the tooling, `docs:check passed: 37 Markdown files, 320 relative links, 11 ADRs, 60 glossary terms`, `2 passed` for Knowledge, `6 passed` for the web app, and `BUILD SUCCESSFUL` for Gradle. The log shows each `test` commit before the `feat` commit that makes it pass.

An architecture test catches a layer violation. Annotate a class in Traceability's domain with a Spring annotation, run the ArchUnit tests, then remove the class:

```bash
probe=services/traceability/src/main/java/com/qualitrace/traceability/domain/probe
mkdir -p "$probe"
cat > "$probe/Probe.java" <<'EOF'
package com.qualitrace.traceability.domain.probe;

@org.springframework.stereotype.Component
class Probe {}
EOF
task java:arch
rm -r "$probe"
```

Expected: `HexagonalArchitectureTest > domain_depends_only_on_itself_and_the_jdk FAILED`, because the class `is annotated with <org.springframework.stereotype.Component>`.

On GitHub, the [pull request](https://github.com/YagoLagrottiBracco/qualitrace/pull/4) shows `CI OK` and the result of each job.

## Metrics

| Metric | Value |
| --- | --- |
| Unit tests | 87: 79 for the repository tooling (Python `unittest`), 2 for Knowledge (pytest) and 6 for the web app (Vitest). The JVM services have none yet: their unit tests start with the domain, in phase 2 |
| Integration tests | 6: the liveness and readiness probes of the gateway, Traceability and Quality, through `@SpringBootTest` and MockMvc |
| Architecture tests | 4 ArchUnit rules (2 in Traceability, 2 in Quality), 2 import-linter contracts in Knowledge, and the dependency rules of 6 element types in the web app |
| Accessibility | 0 axe violations in the 3 button stories, with axe-core 4.14.1 and the WCAG 2.2 AA rules, run by hand in headless Chrome on the static Storybook |
| Coverage | The repository scripts, measured by hand with coverage.py 7.18.0: `commit_msg_check.py` 95% of lines (94% with branches), `docs_check.py` 99% (98%), `env_init.py` 99% (98%). No domain code yet |
| Mutation score | Not applicable: no domain code yet |
| `task verify` duration | 92 to 127 seconds on the development machine, with warm caches |
| CI duration | 3 min 33 s for the run on 5734921. The jobs run in parallel; the longest, 3 min 22 s, builds the images, starts the stack and scans the images |
| `task up` duration | 130 seconds from empty volumes with the images built; 197 seconds with the three JVM images rebuilt; 26 seconds when nothing changed |
| Memory, idle | About 1.2 GiB for the `core` profile, and 1.9 GiB with every profile ([ADR-0019](../architecture/adr/0019-local-environment-with-docker-compose-profiles.md)) |
| Commits on the branch | 64 before this report: 26 `build`, 16 `docs`, 11 `test`, 7 `feat`, 1 `fix`, 1 `style`, 1 `ci` and 1 `chore`. The report added 1 `docs` commit, and the gate 3 more |

## Known technical debt

- **No lockfile for the JVM dependencies.** Gradle resolves them from the version catalog without dependency locking, so only the image scan sees the JARs; the scans of the lockfiles do not. Gradle's dependency locking would close the gap, and phase 2, which adds the first business dependencies, can turn it on.
- **Checks run by hand.** markdownlint and actionlint ran by hand on every Markdown file and on the workflow. Question 4 proposes to automate them. axe ran by hand on the stories, and joins CI with Storybook's Vitest addon in phase 6. The coverage of the scripts was measured by hand; coverage joins `task verify` with the tools of question 3.
- **Versions out of Dependabot's reach.** Task, uv and Trivy in the CI workflow, the runner label, `.nvmrc` and `.python-version` are updated by hand ([ADR-0002](../architecture/adr/0002-verified-versions-and-update-policy.md#continuous-integration)).
- **Dependabot was not active during the phase.** It reads its configuration from the default branch, `main`, which had none. Since the gate, `develop` becomes the default branch once the phase is released (amendment A11), and it has the configuration.
- **No trace data source in Grafana.** Its Jaeger plugin calls an API that Jaeger 2.23 no longer serves, so traces are read in the Jaeger UI. The services send no telemetry yet: phase 5 connects them and settles the trace back end.
- **The JVM images build one after the other.** In CI, the second and third Gradle builds took 10 seconds each, from the build cache, and the stack job took 3 min 22 s against 2 min 54 s before the fix. On the development machine, they took 36 and 35 seconds after the first. A shared build stage could build the three services at once, if the wait starts to matter.
- **actionlint does not know the `ubuntu-26.04` runner label yet**, so its runs ignore that one finding.
- **A slow first web test.** The first Angular test of a run takes 260 to 443 ms, above the 200 ms of §6.3, because it pays for the first render and the first accessibility query. The [testing strategy](../testing/strategy.md) records the exception.

## Questions for the owner

1. **Gate.** Do you approve phase 1?
2. **Default branch.** Should `develop` become the repository's default branch? Dependabot reads its configuration from the default branch and opens its pull requests against it. Its security updates always target the default branch, whatever the configuration says. With `main` as the default, those pull requests would skip `develop`, against gitflow. The cost: visitors land on `develop`, the unreleased state, instead of the last release. Recommendation: yes.
3. **Coverage tools.** [ADR-0014](../architecture/adr/0014-testing-strategy-and-test-doubles.md) names JaCoCo, coverage.py through pytest-cov, and Vitest's V8 coverage, to measure the coverage targets of §1 and §10. §4 does not list them. Do you approve them? Phase 2 needs JaCoCo. Recommendation: yes.
4. **Two linters.** markdownlint-cli2 and actionlint ran by hand in phases 0 and 1 and caught real problems. Should they join `task lint` and CI, with an ADR? Neither is in §4. Recommendation: yes.

## Hybrid mode: items awaiting the owner

None: phase 1 has no domain code. The first items arrive in phase 2, with the behaviors and failing tests of the `Lot` aggregate and its value objects.

## Not verified

- The stack and the checks ran on Linux Mint 22.3, based on Ubuntu 24.04, with Docker Engine 29.1.3, and in CI on Ubuntu 26.04. Not on macOS, on Windows with WSL 2, or with Podman.
- The timed setup on a clean machine, which is the phase 8 gate.
- Storybook's development server (`task storybook`). The static build was checked.
- A Dependabot run. Its configuration was validated against its schema, and runs only from the default branch.
- The sign-in in a browser. The PKCE flow was tested with a script against Keycloak; the web app signs in from phase 6.
- The `ai` profile with a model. Ollama starts and is healthy, with no model pulled until phase 4.
- GitHub's rendering of the Mermaid diagrams in the README and the contribution guide.
- External links, such as the badges and the official sources in ADR-0002.

## After approval

Following [ADR-0015](../architecture/adr/0015-commit-branch-and-release-conventions.md), the pull request is merged into `develop`. Then `release/0.2.0` is cut from `develop`, merged into `main` with the tag `v0.2.0`, and merged back into `develop`. Phase 2 starts on `feature/fase-2-traceability`.
