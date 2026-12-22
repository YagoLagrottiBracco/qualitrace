# Architecture decision records

Architecturally significant decisions are recorded here as ADRs, in the [MADR](https://adr.github.io/madr/) format. Every ADR has a status in its front matter: `proposed`, `accepted`, `rejected`, `deprecated` or `superseded by ADR-NNNN`. `task docs:check` fails when an ADR has no valid status or is missing from this index.

To add an ADR, copy the [template](template.md), take the next free number, and add its row to the table below in the same commit.

| ADR | Decision | Status | Date |
| --- | --- | --- | --- |
| [0001](0001-hexagonal-architecture-and-ddd.md) | Hexagonal architecture and tactical DDD in every service | Accepted | 2026-12-14 |
| [0002](0002-verified-versions-and-update-policy.md) | Verified versions and update policy | Accepted | 2026-12-14 |
| [0003](0003-monorepo-layout-and-taskfile.md) | Monorepo layout, Taskfile as the entry point, and Gradle for the JVM services | Accepted | 2026-12-14 |
| [0004](0004-database-per-service-with-postgresql.md) | Database per service with PostgreSQL: one server, one database and one user per service | Accepted | 2026-12-14 |
| [0007](0007-authentication-with-keycloak-oidc-and-pkce.md) | Authentication with Keycloak: the code flow with PKCE for the web app, and realm roles in the token | Accepted | 2026-12-14 |
| [0008](0008-api-gateway-with-spring-cloud-gateway.md) | API gateway with Spring Cloud Gateway Server Web MVC | Accepted | 2026-12-14 |
| [0009](0009-frontend-stack-angular-tailwind-storybook.md) | Frontend stack with Angular, Tailwind CSS, Storybook and Atomic Design | Accepted | 2026-12-14 |
| [0014](0014-testing-strategy-and-test-doubles.md) | Testing strategy: one suite per test level, fakes for internal ports and mocks only at external boundaries | Accepted | 2026-12-14 |
| [0015](0015-commit-branch-and-release-conventions.md) | Commit, branch and release conventions | Accepted | 2026-12-14 |
| [0018](0018-java-formatting-and-static-analysis.md) | Java formatting and static analysis with Spotless, google-java-format and Error Prone | Accepted | 2026-12-14 |
| [0019](0019-local-environment-with-docker-compose-profiles.md) | Local environment with Docker Compose profiles, generated secrets and health checks | Accepted | 2026-12-14 |
| [0020](0020-markdown-and-workflow-linting.md) | Markdown and workflow linting with markdownlint-cli2 and actionlint, through pre-commit hooks | Accepted | 2026-12-15 |
| [0021](0021-gradle-dependencies-of-ci-image-builds.md) | Gradle dependencies of the image builds in CI: saved by the Java job, read by the images as a read-only cache | Accepted | 2026-12-15 |

## Planned

The master prompt (§11) requires the ADRs below. Each one is written in the phase that makes its decision; the phase in parentheses is an estimate.

- 0005 RabbitMQ and transactional outbox (phase 2)
- 0006 Inbox for idempotent consumers (phase 3)
- 0010 Frontend state management (phase 6)
- 0011 RAG with FastAPI and pgvector (phase 4)
- 0012 Evaluation strategy for AI features (phase 4)
- 0013 Resilience policies (phase 5)
- 0016 Pagination and idempotency conventions (phase 2)
- 0017 Contract testing approach (phase 4)
