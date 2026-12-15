# Testing strategy

Tests come first in QualiTrace: every behavior starts as a failing test, and the Git history shows the red, green and refactor commits ([contribution guide](../../CONTRIBUTING.md#test-driven-development)). [ADR-0014](../architecture/adr/0014-testing-strategy-and-test-doubles.md) records the decisions: the test levels, the suites of each stack and the test doubles. This page keeps the targets, the commands, the current numbers and the recorded exceptions.

## Levels and targets

The test pyramid of the master prompt (§10): many unit tests, some integration tests and a few end-to-end tests.

| Level | Where | Tools | Target |
| --- | --- | --- | --- |
| Domain unit | `domain/` of each service | JUnit 6, AssertJ, jqwik; pytest, Hypothesis; Vitest | Line coverage of at least 90%, mutation score of at least 80% |
| Application unit | `application/` | The same tools, with in-memory fakes | The happy path and every error of each use case |
| Adapter integration | Persistence, messaging and HTTP clients | Testcontainers (PostgreSQL with pgvector, RabbitMQ), testcontainers-python | No mocked database |
| API | Controllers and routers | MockMvc, FastAPI's `TestClient` | Status, body, error and authorization of every endpoint |
| Architecture | Every codebase | ArchUnit, import-linter, eslint-plugin-boundaries | Zero violations |
| Components | `shared/ui` | Storybook, with its accessibility and Vitest addons | Every state covered, zero axe violations |
| Features | `features/` | Vitest, Testing Library | Visible behavior, not internals |
| Contract | Quality and Knowledge, the web app and the gateway | Pact or Spring Cloud Contract (ADR-0017, phase 4) | Verified in CI |
| End to end | `apps/web/e2e` | Playwright, against the full Compose stack | The three main flows below |
| Load | `scripts/load` | k6 | A smoke test in phase 7: listings answer with a 95th percentile under 300 ms at 50 requests per second |

The three end-to-end flows:

1. Production, then quarantine, then release, with the genealogy visible.
2. A failed inspection, then a nonconformity, a corrective action (CAPA), an effectiveness check and the closure.
3. A question to the assistant, an answer with a citation that opens the source, and "not found" for a question outside the documents.

Other rules:

- A unit test finishes in under 200 ms. A slower one needs a reason, recorded [below](#exceptions-to-the-200-ms-rule).
- No test is allowed to be flaky. A flaky test is fixed, or removed with an ADR.
- Accessibility follows WCAG 2.2 AA: no axe violation in the stories or in the end-to-end flows.

## Running the tests

| Command | What it runs |
| --- | --- |
| `task test:unit` | The unit tests of every stack: the repository tooling, the Java services, Knowledge and the web app. It fails when the line coverage of a Java domain is under 90% |
| `task arch` | The architecture tests: ArchUnit, import-linter and eslint-plugin-boundaries |
| `task test:integration` | The integration tests of the Java services |
| `task test:mutation` | The mutation tests of the domains: PIT in the Java services. It fails under a mutation score of 80%. It takes minutes, so `task verify` leaves it out |
| `task test` | The architecture, unit and integration tests |
| `task check` | Every check except the unit and integration tests: formatting, lint, types, architecture and docs. Enough for a red commit ([ADR-0015](../architecture/adr/0015-commit-branch-and-release-conventions.md)) |
| `task verify` | `task check`, then the unit and integration tests: required before every commit |

Each stack also has its own tasks, such as `task java:test:unit`, `task knowledge:test:unit`, `task web:test:unit` and `task tooling:test`. `task --list` shows them all. Gradle writes HTML reports to `services/<service>/build/reports/tests/<suite>/index.html`. JaCoCo writes the coverage report of each Java domain to `services/<service>/build/reports/jacoco/test/html/index.html`, and PIT its mutation report to `services/<service>/build/reports/pitest/index.html`.

## Current numbers

Phase 1 has skeletons only, so the counts are small. The phase reports in [`docs/progress/`](../progress/) track how they grow.

| Codebase | Unit | Integration | Architecture |
| --- | --- | --- | --- |
| Repository tooling (`scripts/`) | 79 tests | — | — |
| Java services | None yet | 6 tests: the liveness and readiness probes of each service | 4 ArchUnit rules: 2 in Traceability and 2 in Quality |
| Knowledge | 2 tests: the health probes, through `TestClient` | None yet | 2 import-linter contracts |
| Web app | 6 tests, in 2 files | — | The Atomic Design boundaries, with ESLint |

Line coverage of the repository tooling, measured on 2026-12-14: `commit_msg_check.py` 95%, `docs_check.py` 99% and `env_init.py` 99%. Coverage of the domain starts with the domain code, in phase 2.

## Exceptions to the 200 ms rule

| Test | Time | Reason |
| --- | --- | --- |
| The first test of each Angular component spec | 260 to 443 ms | Angular's `TestBed` compiles the component on its first use, and the first Testing Library query by role computes the accessibility tree. In one measurement, rendering took 192 ms and the first query 162 ms. The next tests of the same file take 3 to 28 ms. |

Measured on the owner's machine on 2026-12-14. Outside the unit suites, slow first tests are expected and need no reason: the first ArchUnit rule imports the compiled classes, which takes 1.6 to 2.5 s, and the first test of each integration suite starts a Spring context in 2 to 4.5 s.
