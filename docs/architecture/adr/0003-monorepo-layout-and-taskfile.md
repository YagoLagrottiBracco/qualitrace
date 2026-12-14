---
status: accepted
date: 2026-12-14
decision-makers: project owner, Claude Code
---

# ADR-0003: Monorepo layout, Taskfile as the entry point, and Gradle for the JVM services

## Context and Problem Statement

QualiTrace has five deployable parts in three ecosystems: an Angular app, three Spring Boot applications (the gateway, Traceability and Quality) and a FastAPI service. Around them sit infrastructure, contracts and documentation. Someone who has never seen the project must be able to run it on a clean machine in under 30 minutes (master prompt §1), and a contract change touches its producer and its consumer at the same time. The master prompt fixes a monorepo layout (§7) and Taskfile as the task runner (§4), but leaves the JVM build tool open. For open choices, the owner asked for the most recent and best option ([amendment A6](../../spec/amendments.md)).

How is the repository organized, how is everything run, and how are the JVM services built?

## Decision Drivers

- One clone and one entry point, with the same commands locally and in CI.
- Changes that cross services stay atomic: a contract and both of its sides in one pull request.
- Each ecosystem uses its native tools, with no custom build glue.
- The shared JVM build conventions are defined once: toolchain, formatting, static analysis, tests, coverage and mutation testing.
- Fast incremental builds, including on the owner's slower NTFS working tree ([amendment A1](../../spec/amendments.md)).
- Setup on a clean machine in under 30 minutes.

## Considered Options

- Repository: (a) a monorepo; (b) one repository per service.
- Task runner: (a) Task; (b) Make; (c) npm scripts; (d) Nx.
- JVM build: (a) Gradle with the Kotlin DSL, convention plugins and a version catalog; (b) Maven with a parent POM; (c) one independent build per service.

## Decision Outcome

Chosen options:

- **A monorepo**, with the layout of §7 plus the root Gradle files below.
- **Task.** `Taskfile.yml` is the single entry point for people and for CI (`task up`, `task verify` and the other tasks of §7). Each task delegates to the native tool: Gradle, npm, uv or Docker Compose.
- **Gradle with the Kotlin DSL** for the JVM services, as one multi-project build at the root:
  - `settings.gradle.kts` includes `services/gateway`, `services/traceability` and `services/quality`;
  - convention plugins in `build-logic/`, an included build, hold the shared configuration;
  - a version catalog, `gradle/libs.versions.toml`, holds every JVM dependency version, following [ADR-0002](0002-verified-versions-and-update-policy.md);
  - the Gradle Wrapper is committed, with its executable bit set explicitly (amendment A1);
  - Java toolchains pin the JDK version.
- **npm** for the Angular workspace, because it is the Angular CLI default, and **uv** for the Python service.

Additions to the layout of §7:

```text
qualitrace/
  build-logic/              # Gradle convention plugins for the JVM services
  gradle/                   # Gradle Wrapper and libs.versions.toml
  settings.gradle.kts
  gradlew  gradlew.bat
  scripts/docs_check.py     # documentation checks behind task docs:check
```

### Consequences

- Good, because one pull request can change an event schema, its producer and its consumer, checked together by one CI run.
- Good, because the JVM conventions live in one place, so each service's build file stays short.
- Good, because Gradle's incremental builds and build cache shorten the TDD loop.
- Bad, because CI must filter by path, so that a documentation change does not build everything (phase 1).
- Bad, because Gradle has a steeper learning curve than Maven, and its PIT integration is a community plugin, while PIT's Maven plugin is first-party.
- Neutral, because npm is used instead of pnpm. pnpm's symlinked layout and hard-linked global store work poorly across filesystems, such as the owner's NTFS working tree and an ext4 home directory.

### Confirmation

- Phase 1: `task --list` shows the tasks of §7; `./gradlew build` builds every JVM service from the root; CI runs `task` commands only.

## Pros and Cons of the Options

### Repository

- A monorepo is good for atomic changes across services, a single CI and easy review. It is bad because CI needs path filters and the repository keeps growing.
- One repository per service is good for independent lifecycles. It is bad because contract changes span several repositories, running the whole system gets harder, and a portfolio reviewer has to piece the project together.

### Task runner

- Task is good because it is a single cross-platform binary with readable YAML, includes, dotenv support and incremental tasks (`sources` and `generates`). It is bad because it is one more tool to install.
- Make is good because Linux and macOS ship it. It is bad because of tab and shell quirks and poor Windows support.
- npm scripts are bad because they tie every ecosystem to Node.js.
- Nx is good for its dependency graph and caching. It is bad because it is outside the stack table (§4) and heavy for a polyglot repository.

### JVM build

- Gradle with the Kotlin DSL is good because its build scripts are typed and IDE-assisted, its builds are incremental and cacheable, and convention plugins and version catalogs are Gradle's recommended way to share build logic. Spring Boot itself is built with Gradle. It is bad because it has more concepts to learn.
- Maven is good because it is declarative, the most common choice in enterprise Java, and has a first-party PIT plugin. It is bad because sharing configuration through parent POM inheritance is less flexible, and its incremental builds are slower.
- Independent builds per service are good for maximum independence. They are bad because the configuration and the versions are duplicated three times.

## More Information

- [Task](https://taskfile.dev)
- Gradle: [sharing build logic between subprojects](https://docs.gradle.org/current/userguide/sharing_build_logic_between_subprojects.html) and [version catalogs](https://docs.gradle.org/current/userguide/version_catalogs.html)
