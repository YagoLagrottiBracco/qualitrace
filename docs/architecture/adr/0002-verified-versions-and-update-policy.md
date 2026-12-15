---
status: accepted
date: 2026-12-14
decision-makers: project owner, Claude Code
---

# ADR-0002: Verified versions and update policy

## Context and Problem Statement

The stack has many moving parts: Angular, Spring Boot, Spring Cloud, Java, Python, PostgreSQL, RabbitMQ, Keycloak and the tools around them. Version numbers taken from memory or from old tutorials are often wrong or outdated, and incompatible combinations, such as a Spring Cloud release train that does not match Spring Boot, fail late. The owner asked for the most recent stable versions ([amendment A6](../../spec/amendments.md)), and the master prompt forbids pinning a version without checking an official source (§0).

How are versions chosen, recorded and kept up to date?

## Decision Drivers

- The latest stable version, never a guess.
- Reproducible builds: the same commit always builds the same artifacts.
- Compatibility between components.
- Low maintenance: updates arrive as small pull requests that are easy to review.
- Security: known vulnerabilities are detected (Trivy and OSV-Scanner, §3.6).

## Considered Options

1. Latest stable versions, checked at the official source, pinned exactly and updated by Dependabot
2. The same, updated by Renovate
3. Version ranges or floating tags (`^`, `~`, `latest`), resolved at build time
4. Long-term support lines only, upgraded by hand once or twice a year

## Decision Outcome

Chosen option: **1**. It meets every driver with the least setup on GitHub.

The policy:

1. "Latest stable" means the newest general-availability release (no milestones, release candidates or betas) that is compatible with the rest of the stack on the day it is pinned. For Java, it is the newest LTS release that the chosen Spring Boot version supports (§4).
2. Every pinned version is checked at its official source on the day it is pinned, and recorded below with the date and the source.
3. Versions are exact. Lockfiles are committed (`package-lock.json`, `uv.lock` and the Gradle version catalog). Container images use full version tags. GitHub Actions are pinned to a commit SHA, with the version in a comment.
4. Dependabot opens weekly pull requests, grouped by ecosystem, plus immediate security updates. Major updates come in a group of their own. Version updates wait three days after a release (Dependabot's cooldown), which keeps a hijacked release out of the first wave; security updates do not wait. Patch and minor updates are merged when CI is green. A major update is noted in the table below and, when it changes behavior, gets its own ADR.
5. A component that cannot be on its latest version, for example because of a compatibility rule, is recorded with the reason.

### Official sources

| Component | Source |
| --- | --- |
| npm packages: Angular, TypeScript, Tailwind CSS, Storybook, ESLint, Playwright and others | The npm registry, with `npm view <package> version` |
| Spring Boot, Spring Cloud and their supported Java versions | [start.spring.io](https://start.spring.io) metadata and the [spring.io](https://spring.io/projects) project pages |
| Gradle | [gradle.org/releases](https://gradle.org/releases/) |
| Gradle plugins | The [Gradle Plugin Portal](https://plugins.gradle.org) |
| JVM libraries | [Maven Central](https://central.sonatype.com) |
| JDK | [jdk.java.net](https://jdk.java.net) and [adoptium.net](https://adoptium.net) (Eclipse Temurin) |
| Python | [python.org/downloads](https://www.python.org/downloads/) |
| Python packages | [pypi.org](https://pypi.org) |
| PostgreSQL | [postgresql.org](https://www.postgresql.org) |
| pgvector | [pgvector releases](https://github.com/pgvector/pgvector/releases) |
| RabbitMQ | [rabbitmq.com](https://www.rabbitmq.com) |
| Keycloak | [keycloak.org](https://www.keycloak.org) |
| Container images | The official image page on Docker Hub, or the vendor's registry (for example, quay.io for Keycloak) |
| GitHub Actions, Task, uv and other tools released on GitHub | The project's GitHub releases page |

### Verified versions

Grouped by area. "Verified on" is the day the version was checked at its source and pinned.

#### Development tools

| Component | Version | Verified on | Source | Notes |
| --- | --- | --- | --- | --- |
| Task | 3.55.0 | 2026-12-14 | [go-task/task releases](https://github.com/go-task/task/releases) | Released on 2026-12-01. Installed with its SHA-256 checksum verified. |
| uv | 0.13.15 | 2026-12-14 | [astral-sh/uv releases](https://github.com/astral-sh/uv/releases) | Released on 2026-12-12. |
| Python, for repository tooling | 3.12 or newer | 2026-12-14 | — | A minimum, not a pin: the scripts in `scripts/` need only the standard library, and uv provides the interpreter. |
| pre-commit | 4.7.0 | 2026-12-14 | [PyPI](https://pypi.org/project/pre-commit/) | Installed as a uv tool by `task setup`. |
| pre-commit-hooks | 6.0.0 | 2026-12-14 | [pre-commit/pre-commit-hooks releases](https://github.com/pre-commit/pre-commit-hooks/releases) | Released on 2025-08-09 and still the latest. Pinned to commit `3e8a870` in `.pre-commit-config.yaml`. |
| Docker Engine and Docker Compose | 29.1.3 and 2.40.3 | 2026-12-14 | [docs.docker.com](https://docs.docker.com/engine/release-notes/) | Not pinned: the versions the local stack was verified with. The images set a start interval on their health checks, which needs Docker Engine 25.0 or newer. |
| Docker Buildx | 0.39.1 | 2026-12-14 | [docker/buildx releases](https://github.com/docker/buildx/releases) | Released on 2026-11-19. BuildKit builds the images, with cache mounts. Ubuntu's `docker.io` package lacks the plugin, so it was installed for the user, with its SHA-256 checksum verified. |
| SDKMAN | 5.24.0 | 2026-12-14 | [sdkman.io](https://sdkman.io) | Installs the JDK on the owner's machine (amendment A8). Any other way to install JDK 25 works too. |

#### JVM

| Component | Version | Verified on | Source | Notes |
| --- | --- | --- | --- | --- |
| Java (Eclipse Temurin JDK) | 25.0.5.1+2 | 2026-12-14 | [adoptium.net](https://adoptium.net) | Java 25 is the newest LTS release that Spring Boot 4.2 supports: Spring Boot 4.2 supports Java 17 to 27, and Java 27 is not an LTS release. This build was released on 2026-11-18. The Gradle toolchain pins the major version, 25. |
| Gradle | 9.9.4 | 2026-12-14 | [gradle.org/releases](https://gradle.org/releases/) | Released on 2026-12-10. The wrapper checks the distribution's SHA-256 checksum, and the committed wrapper JAR matches the checksum that Gradle publishes. |
| Foojay Toolchains plugin | 1.0.0 | 2026-12-14 | [Gradle Plugin Portal](https://plugins.gradle.org/plugin/org.gradle.toolchains.foojay-resolver-convention) | Lets Gradle download JDK 25 on a machine that lacks it. |
| Spring Boot | 4.2.0 | 2026-12-14 | [start.spring.io](https://start.spring.io) | Released on 2026-11-19, and the default on start.spring.io. Its Gradle plugin builds the executable JARs. Its BOM manages the libraries that Spring Boot supports, such as Spring Framework 7.1, JUnit, AssertJ and Mockito: they take the BOM's versions, which Spring Boot tests together, and are not pinned separately. |
| Spring Cloud | 2026.0.0 | 2026-12-14 | [start.spring.io](https://start.spring.io) | Released on 2026-11-20. The release train that start.spring.io maps to Spring Boot 4.2. Its BOM manages Spring Cloud Gateway 5.1.0 ([ADR-0008](0008-api-gateway-with-spring-cloud-gateway.md)). |
| JUnit | 6.1.3 | 2026-12-14 | [junit-framework releases](https://github.com/junit-team/junit-framework/releases) | Managed by the Spring Boot BOM, and the latest stable release (2026-08-07). The master prompt names JUnit 5 (§4): JUnit 6 is its next major version, with the same Jupiter programming model. |
| ArchUnit | 1.5.1 | 2026-12-14 | [Maven Central](https://central.sonatype.com/artifact/com.tngtech.archunit/archunit-junit5) | Released on 2026-09-25. |
| jqwik | 1.10.2 | 2026-12-15 | [Maven Central](https://central.sonatype.com/artifact/net.jqwik/jqwik) | Released on 2026-10-10. Runs the property-based tests of the value objects and state machines (§6.3). It is built against JUnit Platform 1.14: the Spring Boot BOM raises the platform to the version of JUnit 6.1.3, and the property tests run on it. |
| JaCoCo | 0.8.16 | 2026-12-15 | [Maven Central](https://central.sonatype.com/artifact/org.jacoco/org.jacoco.core) | Released on 2026-10-26. Gradle's built-in `jacoco` plugin runs it, at the version of the version catalog. It measures the line coverage of the domain (amendment A12, [ADR-0014](0014-testing-strategy-and-test-doubles.md)). |
| PIT | 1.31.0 | 2026-12-15 | [Maven Central](https://central.sonatype.com/artifact/org.pitest/pitest-command-line) | Released on 2026-12-14. Runs the mutation tests of the domain from its command line, through a task of the hexagonal convention plugin ([ADR-0014](0014-testing-strategy-and-test-doubles.md)). |
| PIT JUnit 5 plugin | 1.2.3 | 2026-12-15 | [Maven Central](https://central.sonatype.com/artifact/org.pitest/pitest-junit5-plugin) | Released on 2025-05-20, and still the latest. Lets PIT run the tests of the JUnit Platform, jqwik's properties included. The Spring Boot BOM aligns its JUnit Platform launcher with JUnit 6.1.3. |
| Error Prone | 2.54.0 | 2026-12-14 | [Maven Central](https://central.sonatype.com/artifact/com.google.errorprone/error_prone_core) | Released on 2026-12-14 ([ADR-0018](0018-java-formatting-and-static-analysis.md)). |
| Error Prone Gradle plugin | 5.2.0 | 2026-12-14 | [Gradle Plugin Portal](https://plugins.gradle.org/plugin/net.ltgt.errorprone) | Released on 2026-10-30. |
| google-java-format | 2.0.0 | 2026-12-14 | [Maven Central](https://central.sonatype.com/artifact/com.google.googlejavaformat/google-java-format) | Released on 2026-10-30. Spotless runs it. |
| Spotless Gradle plugin | 8.12.0 | 2026-12-14 | [Gradle Plugin Portal](https://plugins.gradle.org/plugin/com.diffplug.spotless) | Released on 2026-11-21. |

#### Web app

| Component | Version | Verified on | Source | Notes |
| --- | --- | --- | --- | --- |
| Node.js | 26.15.0 | 2026-12-14 | [nodejs.org](https://nodejs.org/en/about/previous-releases) | The newest LTS release line, Lithium. This release came out on 2026-12-07. `apps/web/.nvmrc` pins it, and `engine-strict` enforces it. Installed locally with nvm. |
| npm | 11.21.3 | 2026-12-14 | [npm releases](https://github.com/npm/cli/releases) | The version that Node.js 26.15.0 ships. `packageManager` in `package.json` records it. |
| Angular | 22.3.3 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/@angular/core) | Released on 2026-12-09. The framework packages (`@angular/core`, `common`, `compiler`, `compiler-cli`, `forms`, `platform-browser` and `router`) share this version. |
| Angular CLI and build tools | 22.3.1 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/@angular/cli) | Released on 2026-12-09: `@angular/cli` and `@angular/build`. |
| TypeScript | 6.0.3 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/typescript) | Not the latest: TypeScript 7.0.2 is out, but Angular 22 requires TypeScript 6.0 (`>=6.0 <6.1`), and so does typescript-eslint. 6.0.3 is the newest 6.0 release. |
| RxJS | 7.8.2 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/rxjs) | The latest stable release, and within Angular's supported range. |
| tslib | 2.9.1 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/tslib) | Released on 2026-10-30. |
| Tailwind CSS | 4.3.5 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/tailwindcss) | Released on 2026-11-06, with `@tailwindcss/postcss` at the same version. |
| PostCSS | 8.5.35 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/postcss) | Released on 2026-12-11. |
| Storybook | 11.0.5 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/storybook) | Released on 2026-12-11. `@storybook/angular-vite`, `@storybook/addon-a11y` and `@storybook/addon-docs` share this version ([ADR-0009](0009-frontend-stack-angular-tailwind-storybook.md)). |
| Analog's Vite plugin for Angular | 3.1.0 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/@analogjs/vite-plugin-angular) | Released on 2026-12-09. `@storybook/angular-vite` compiles Angular with it. |
| Vite | 8.4.3 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/vite) | Released on 2026-12-14. Storybook builds with it. |
| Vitest | 5.1.2 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/vitest) | Released on 2026-11-25. |
| jsdom | 31.3.0 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/jsdom) | Released on 2026-12-13. Vitest's test environment. |
| Testing Library for Angular | 19.7.0 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/@testing-library/angular) | Released on 2026-12-11, with `@testing-library/dom` 10.4.2. |
| ESLint | 10.17.0 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/eslint) | Released on 2026-12-11, with `@eslint/js` 10.0.1, its latest release. |
| typescript-eslint | 8.76.0 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/typescript-eslint) | Released on 2026-12-14. It supports TypeScript up to 6.0. |
| angular-eslint | 22.8.0 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/angular-eslint) | Released on 2026-11-18. |
| eslint-plugin-boundaries | 7.4.5 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/eslint-plugin-boundaries) | Released on 2026-11-25. |
| Prettier | 3.10.3 | 2026-12-14 | [npm registry](https://www.npmjs.com/package/prettier) | Released on 2026-12-14. |

npm runs no install script from a dependency unless `allowScripts` in `package.json` approves it. The four packages that have one (`esbuild`, `@parcel/watcher`, `lmdb` and `msgpackr-extract`) are denied there: their scripts only build or check native binaries, which the packages also ship prebuilt as optional dependencies, and the build and the tests pass without them.

#### Python (Knowledge service)

| Component | Version | Verified on | Source | Notes |
| --- | --- | --- | --- | --- |
| Python | 3.15.3 | 2026-12-14 | [python.org/downloads](https://www.python.org/downloads/) | Released on 2026-12-08. The compiled dependencies, such as pydantic-core and mypy, publish wheels for it. `.python-version` pins it, and uv installs it. |
| FastAPI | 0.168.1 | 2026-12-14 | [PyPI](https://pypi.org/project/fastapi/) | Released on 2026-12-14. |
| Pydantic | 2.14.4 | 2026-12-14 | [PyPI](https://pypi.org/project/pydantic/) | Released on 2026-11-19. `uv.lock` pins its core, pydantic-core 2.50.5. |
| Uvicorn | 0.57.0 | 2026-12-14 | [PyPI](https://pypi.org/project/uvicorn/) | Released on 2026-12-14. |
| uv_build | 0.13.15 | 2026-12-14 | [PyPI](https://pypi.org/project/uv-build/) | The build backend, at the version of uv. |
| HTTPX2 | 2.18.1 | 2026-12-14 | [PyPI](https://pypi.org/project/httpx2/) | Released on 2026-12-07. The successor of HTTPX, by the same author. FastAPI's test client needs it: Starlette 1.10 deprecates HTTPX there and asks for HTTPX2 instead. Development only, for now. |
| import-linter | 2.17 | 2026-12-14 | [PyPI](https://pypi.org/project/import-linter/) | Released on 2026-11-18. |
| mypy | 2.4.1 | 2026-12-14 | [PyPI](https://pypi.org/project/mypy/) | Released on 2026-10-28. |
| pytest | 9.2.0 | 2026-12-14 | [PyPI](https://pypi.org/project/pytest/) | Released on 2026-10-27. |
| Ruff | 0.17.7 | 2026-12-14 | [PyPI](https://pypi.org/project/ruff/) | Released on 2026-12-10. |

#### Container images

Each image is pinned to its full version tag (policy item 3).

| Component | Version | Verified on | Source | Notes |
| --- | --- | --- | --- | --- |
| pgvector image, with PostgreSQL | `1.0.0-pg19-trixie` | 2026-12-14 | [Docker Hub](https://hub.docker.com/r/pgvector/pgvector) | pgvector 1.0.0, released on 2026-12-08, on PostgreSQL 19.0, the current major version, released on 2026-11-19 ([postgresql.org](https://www.postgresql.org/support/versioning/)). Debian 13 (Trixie). |
| RabbitMQ image | `4.4.1-management-alpine` | 2026-12-14 | [Docker Hub](https://hub.docker.com/_/rabbitmq) | Not the latest release: RabbitMQ 4.4.2 came out on the day of the check, and its official image was not published yet. 4.4.1 was released on 2026-11-16. The management variant serves the web UI. |
| Keycloak image | `26.8.2` | 2026-12-14 | [quay.io](https://quay.io/repository/keycloak/keycloak) | Released on 2026-11-05 ([keycloak.org](https://www.keycloak.org/downloads)). |
| OpenTelemetry Collector Contrib image | `0.167.0` | 2026-12-14 | [Docker Hub](https://hub.docker.com/r/otel/opentelemetry-collector-contrib) | Released on 2026-12-11 ([collector releases](https://github.com/open-telemetry/opentelemetry-collector-releases/releases)). The contrib distribution includes the Prometheus exporter. |
| Jaeger image | `2.23.0` | 2026-12-14 | [Docker Hub](https://hub.docker.com/r/jaegertracing/jaeger) | Released on 2026-11-05 ([jaeger releases](https://github.com/jaegertracing/jaeger/releases)). It serves only the `/api/v3` query API, which Grafana's Jaeger data source does not use yet: traces are read in the Jaeger UI. |
| Prometheus image | `v3.17.0` | 2026-12-14 | [Docker Hub](https://hub.docker.com/r/prom/prometheus) | Released on 2026-12-11 ([prometheus releases](https://github.com/prometheus/prometheus/releases)). |
| Grafana image | `13.4.0` | 2026-12-14 | [Docker Hub](https://hub.docker.com/r/grafana/grafana) | Released on 2026-12-08 ([grafana releases](https://github.com/grafana/grafana/releases)). |
| Ollama image | `0.40.22` | 2026-12-14 | [Docker Hub](https://hub.docker.com/r/ollama/ollama) | Released on 2026-12-05 ([ollama releases](https://github.com/ollama/ollama/releases)). The local language model of the `ai` profile; phase 4 chooses the model. |
| Eclipse Temurin images | `25.0.5.1_2-jdk-noble` and `25.0.5.1_2-jre-noble` | 2026-12-14 | [Docker Hub](https://hub.docker.com/_/eclipse-temurin) | The JDK image builds the JVM services and the JRE image runs them, both at the JDK version above, on Ubuntu 24.04 (Noble). Dependabot skips their major updates, because the move to the next LTS release is made by hand (policy item 1). |
| Python image | `3.15.3-slim-trixie` | 2026-12-14 | [Docker Hub](https://hub.docker.com/_/python) | Builds and runs the Knowledge service, at the Python version above, on Debian 13 (Trixie). |
| uv image | `0.13.15` | 2026-12-14 | [astral-sh/uv packages](https://github.com/astral-sh/uv/pkgs/container/uv) | Provides the `uv` binary to the build stage of the Knowledge image, at the uv version above. |

#### Continuous integration

The workflow pins each action to a commit SHA, with the version in a comment (policy item 3).

| Component | Version | Verified on | Source | Notes |
| --- | --- | --- | --- | --- |
| GitHub-hosted runner | `ubuntu-26.04` | 2026-12-14 | [actions/runner-images](https://github.com/actions/runner-images) | The image that `ubuntu-latest` points to on the day of the check. It is named explicitly, so that a change of `ubuntu-latest` cannot change CI unannounced. It ships Docker Engine 29.4.2, Docker Compose 5.1.3 and Buildx 0.39.1. |
| actions/checkout | 7.0.1 | 2026-12-14 | [releases](https://github.com/actions/checkout/releases) | Released on 2026-07-20. |
| actions/setup-java | 6.3.0 | 2026-12-14 | [releases](https://github.com/actions/setup-java/releases) | Released on 2026-11-14. Installs Temurin 25, the major version of the Gradle toolchain. |
| actions/setup-node | 7.2.0 | 2026-12-14 | [releases](https://github.com/actions/setup-node/releases) | Released on 2026-12-02. Reads the Node.js version from `apps/web/.nvmrc`. |
| actions/upload-artifact | 7.0.2 | 2026-12-14 | [releases](https://github.com/actions/upload-artifact/releases) | Released on 2026-10-07. |
| astral-sh/setup-uv | 10.4.2 | 2026-12-14 | [releases](https://github.com/astral-sh/setup-uv/releases) | Released on 2026-12-03. Installs the uv version of the development tools table. |
| gradle/actions (setup-gradle) | 6.5.0 | 2026-12-14 | [releases](https://github.com/gradle/actions/releases) | Released on 2026-12-11. Uses the basic cache provider, which is open source (MIT); the default provider is proprietary. |
| go-task/setup-task | 2.2.0 | 2026-12-14 | [releases](https://github.com/go-task/setup-task/releases) | Released on 2026-08-09. Installs the Task version of the development tools table. |
| aquasecurity/setup-trivy | 0.3.1 | 2026-12-14 | [releases](https://github.com/aquasecurity/setup-trivy/releases) | Released on 2026-06-03. |
| Trivy | 0.77.0 | 2026-12-14 | [aquasecurity/trivy releases](https://github.com/aquasecurity/trivy/releases) | Released on 2026-12-01. Scans the service images and the lockfiles for vulnerabilities, the Dockerfiles for misconfigurations and the repository for secrets. |
| OSV-Scanner action | 2.7.1 | 2026-12-14 | [google/osv-scanner-action releases](https://github.com/google/osv-scanner-action/releases) | Released on 2026-11-11. Runs OSV-Scanner 2.7.1 on the lockfiles. |

Dependabot updates the actions. It does not update the versions that `ci.yml` passes to them (Task, uv and Trivy), the runner label, `apps/web/.nvmrc` or `services/knowledge/.python-version`: those are updated by hand, together with this table and with the matching image tags.

### Consequences

- Good, because no version is invented: every number traces back to a source and a date.
- Good, because builds are reproducible and updates arrive in small, regular pull requests.
- Bad, because the table needs care, and a pinned version that falls behind stays visible here until it is updated.
- Bad, because a fresh release can carry early bugs. The CI gate, and the option to pin the previous patch with a recorded reason, limit the risk.

### Confirmation

- `.github/dependabot.yml` covers GitHub Actions, Gradle (the version catalog, the included `build-logic` build and the wrapper), npm, uv, the Dockerfiles, the Compose file and the pre-commit hooks.
- [CI](../../../.github/workflows/ci.yml) fails when Trivy finds a high or critical vulnerability that has a fix, in a service image or a lockfile; a high or critical misconfiguration in a Dockerfile; or a secret. It also fails when OSV-Scanner finds a known vulnerability in a lockfile.
- Reviews reject a version change to a direct dependency that does not update this table.
- `task docs:check` keeps this ADR's status valid and its links working.

## Pros and Cons of the Options

### Verified, pinned and updated by Dependabot

- Good, because Dependabot is built into GitHub, with no extra app to install, and supports grouped and security updates.
- Bad, because it is less configurable than Renovate.

### Updated by Renovate

- Good, because it is very configurable (grouping, schedules, a dependency dashboard) and supports many ecosystems.
- Bad, because it needs an app or a bot to be installed, and its configuration is one more thing to learn.

### Version ranges or floating tags

- Good, because dependencies stay fresh without pull requests.
- Bad, because builds are not reproducible, and breakages appear without any code change.

### Long-term support lines only

- Good, because upgrades are rarer and the stack is stable.
- Bad, because it contradicts amendment A6, and the upgrades become large and risky.

## More Information

- [Dependabot documentation](https://docs.github.com/en/code-security/dependabot)
- Master prompt §0 and §4.
