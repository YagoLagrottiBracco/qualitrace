---
status: accepted
date: 2026-12-14
decision-makers: Claude Code, on the owner's delegation (amendment A6)
---

# ADR-0014: Testing strategy and test doubles

## Context and Problem Statement

Tests are the project's first priority (§1). The master prompt asks for TDD with separate red, green and refactor commits (§6.1), a test pyramid that follows the layers of the hexagon (§6.2, §10), fakes rather than mocks for internal ports (§6.3), and, in the domain, at least 90% line coverage and an 80% mutation score (§1). Three stacks apply these rules: Java, Python and TypeScript. Each test also has to run where its dependencies are: fast tests on every commit, slower ones with Docker.

How are the tests organized in each stack, which test doubles are used where, and how are the rules enforced?

## Decision Drivers

- The same levels and rules in every stack, so a reader can map a Java suite to its Python and TypeScript counterparts.
- Fast feedback: the unit tests of a stack run in seconds, without Docker.
- Tests fail for one reason, and never by chance: no shared state, no fixed waits, no real clock.
- Tests survive refactoring: they check behavior through ports, not the calls between internal classes.
- The build enforces each rule that a tool can check; review checks the rest.

## Considered Options

1. Hand-written fakes for internal ports, mocks only at external boundaries, and one suite per test level
2. A mocking library for every collaborator
3. Real infrastructure in every test

## Decision Outcome

Chosen option: **1**. It is what §6.3 asks for, and it keeps the unit tests fast and focused on behavior.

**Levels.** A unit test runs in-process. It needs no container, no network and no application context, and it finishes in under 200 ms (§6.3). A test that needs any of these is an integration test, even when it checks a single class. Each level has its own suite and its own task, so the fast suites never wait for the slow ones:

| Level | Java services | Knowledge (Python) | Web app (TypeScript) | Task |
| --- | --- | --- | --- | --- |
| Unit: domain, application, in-process adapters | `src/test` | `tests/unit` | `*.spec.ts`, next to the code | `task test:unit` |
| Architecture | `src/architectureTest`, ArchUnit | import-linter contracts in `pyproject.toml` | eslint-plugin-boundaries | `task arch` |
| Integration: adapters, with real infrastructure | `src/integrationTest`, with the Spring context and Testcontainers | `tests/integration` (phase 4), with testcontainers-python | — | `task test:integration` |
| Contract | [ADR-0017](README.md#planned) (phase 4) | [ADR-0017](README.md#planned) | — | — |
| End to end | — | — | Playwright, in `apps/web/e2e` (phase 7) | `task test:e2e` |

The Java suites are Gradle JVM test suites, declared once in the convention plugins of `build-logic` ([ADR-0018](0018-java-formatting-and-static-analysis.md)). Separate source sets keep each suite's dependencies apart: ArchUnit is on the architecture suite's classpath only, and Testcontainers will be on the integration suite's only. HTTP endpoints are tested in-process in every service: in the Java services with MockMvc, inside a Spring context, so in the integration suite; in Knowledge with FastAPI's `TestClient`, which starts in milliseconds, so in the unit suite.

**Test doubles.**

- **Internal ports**, such as repositories, the event publisher, the clock and identifier generators, get hand-written in-memory fakes that live in the project. A repository fake stores and returns aggregates; a publisher fake records what it was given. Tests set up state through the fake and assert on outcomes, never on the calls a class made.
- **Fakes stay honest.** When a port has a real adapter, one abstract contract test describes the port. The unit suite runs it against the fake, and the integration suite runs it against the adapter, on real infrastructure.
- **External boundaries** may use mocks or stubs: the language model's HTTP client, the embedding API and other third-party services. The test support of the client library comes first, before any new dependency.
- **Time.** Code reads time from an injected clock: `java.time.Clock` in Java, a clock port in Python. Tests pass a fixed or a manually advanced clock. The system clock never appears in a test.

**Test data.** Each aggregate has a test data builder with valid defaults, such as `LotBuilder.aLot().quarantined().build()`. A test sets only the values it checks. In Java, the builders and fakes live in the test fixtures of each service (Gradle's `java-test-fixtures` plugin), so every suite can use them. In Python they live in `tests/support`, and in TypeScript in factory functions next to the specs.

**Property-based tests** cover the value objects and the nonconformity state machine: jqwik in Java, Hypothesis in Python and fast-check in TypeScript, each pinned in [ADR-0002](0002-verified-versions-and-update-policy.md) when it is first used.

**Determinism.**

- No test sleeps to wait for something. A test triggers asynchronous work directly, for example by calling the outbox relay's polling step. When it has to wait, it polls the outcome until a deadline.
- No test depends on another test or on the order tests run in. Integration tests use unique identifiers or clean up their own data.
- A flaky test is fixed, or removed with an ADR (§6.3). CI never reruns failed tests.

**Names.** One behavior per test, named after it (§6.3):

- Java: `should_reject_release_when_lot_is_quarantined`.
- Python: `test_release_is_rejected_when_lot_is_quarantined`.
- TypeScript: `it('rejects release when the lot is quarantined')`, inside a `describe` named after the unit.

**Targets.** The domain needs 90% line coverage and an 80% mutation score. Coverage is measured with JaCoCo (Gradle's built-in plugin), coverage.py through pytest-cov, and Vitest's V8 provider. From the phase that brings each domain, the build fails below the threshold. Mutation testing starts with each domain, because the reviews of the hybrid mode point out the surviving mutants (§9): PIT from phase 2, mutmut from phase 4, and Stryker when the frontend has logic worth it. `task test:mutation` runs them, and fails under a mutation score of 80%. It takes minutes rather than seconds, so it runs on demand until phase 7 adds it to CI. The phase reports give the scores and analyze the surviving mutants.

[The testing strategy](../../testing/strategy.md) keeps the targets, the current numbers and the recorded exceptions to the 200 ms rule.

### Consequences

- Good, because the unit suites run without Docker, in seconds, which keeps the red, green and refactor loop short.
- Good, because tests built on fakes and outcomes survive refactoring, and they read like the domain.
- Good, because the shared contract tests stop a fake from drifting away from its adapter.
- Bad, because every port needs a fake, and each fake is code to maintain. Small ports keep the fakes small.
- Bad, because three kinds of suites mean more build configuration. The JVM part sits in one convention plugin.
- Neutral, because Spring Boot's test support still brings Mockito to the integration suite's classpath. Review keeps mocks at external boundaries.

### Confirmation

- The Gradle convention plugins declare the suites, and `task test:unit`, `task arch` and `task test:integration` run them, locally and in CI.
- ArchUnit, import-linter and eslint-plugin-boundaries fail the build on a layer violation.
- From phase 2, the coverage threshold fails the build, and the phase reports include the mutation scores. From phase 7, CI runs the mutation tests.
- Review checks the names, the one behavior per test, and the fakes for internal ports. The Git history shows the red, green and refactor commits ([ADR-0015](0015-commit-branch-and-release-conventions.md)).

## Pros and Cons of the Options

### Hand-written fakes, mocks at external boundaries, one suite per level

- Good, because tests describe behavior and survive refactoring.
- Good, because a fake is ordinary code in the language of the domain, which suits a learning project.
- Bad, because each port needs a fake, and fakes need contract tests to stay faithful.

### A mocking library for every collaborator

- Good, because a stub takes one line, and there is no fake to maintain.
- Bad, because tests then check the calls between classes, so a refactoring that keeps the behavior still breaks them.
- Bad, because §6.3 forbids mocks for internal ports.

### Real infrastructure in every test

- Good, because nothing is simulated.
- Bad, because every test needs Docker and seconds to start, which breaks the fast TDD loop and the 200 ms rule.

## More Information

- Master prompt §6 and §10.
- [Mocks Aren't Stubs](https://martinfowler.com/articles/mocksArentStubs.html), by Martin Fowler, and [The Practical Test Pyramid](https://martinfowler.com/articles/practical-test-pyramid.html), by Ham Vocke.
- [Gradle's JVM Test Suite plugin](https://docs.gradle.org/current/userguide/jvm_test_suite_plugin.html), [Gradle's test fixtures](https://docs.gradle.org/current/userguide/java_testing.html#sec:java_test_fixtures) and [Testcontainers](https://testcontainers.com).
- The master prompt names JUnit 5. The project uses JUnit 6, its next major version, with the same Jupiter programming model ([ADR-0002](0002-verified-versions-and-update-policy.md)).
- PIT runs from its command line, through a task of the hexagonal convention plugin, because its Gradle plugin, at 1.19.0, still uses APIs that Gradle 9 deprecates. Its [changelog](https://github.com/szpak/gradle-pitest-plugin/blob/master/CHANGELOG.md) lists the fix for its next release, which had not shipped on 2026-12-15.
- Revisit when fakes become a burden, for example for a port with many methods, or when a unit suite takes more than a few seconds.
