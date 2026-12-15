---
status: accepted
date: 2026-12-14
decision-makers: Claude Code, on the owner's delegation (amendment A6)
---

# ADR-0018: Java formatting and static analysis with Spotless, google-java-format and Error Prone

## Context and Problem Statement

For the quality of the Java code, the master prompt (§4) asks for Spotless plus either Checkstyle or Error Prone, with the choice recorded in an ADR. The gateway, Traceability and Quality share their build conventions through the Gradle convention plugins of [ADR-0003](0003-monorepo-layout-and-taskfile.md). Reviews should spend their time on design and behavior, not on formatting, and common bugs should fail the build before they reach a review.

Which formatter and which static analysis tool do the JVM services use, and how strict is the build?

## Decision Drivers

- Formatting is automatic and leaves nothing to discuss in a review.
- The checks find real bugs, not only style issues.
- One configuration for every JVM project, with no rule files to keep in sync.
- `./gradlew build`, `task verify` and CI fail in the same way.
- Works with Java 25 and with Gradle's configuration cache.

## Considered Options

- Static analysis: (a) Error Prone; (b) Checkstyle; (c) both.
- Formatter, applied by Spotless: (a) google-java-format; (b) Palantir Java Format; (c) the Eclipse formatter with a project profile.

## Decision Outcome

Chosen options: **Error Prone** and **google-java-format**, both applied to every JVM project by the `qualitrace.java-conventions` plugin in `build-logic/`:

- Spotless formats the Java code with google-java-format. `formatAnnotations()` keeps type annotations next to their type. `task format` runs `spotlessApply`, which rewrites the files, and `task lint` runs `spotlessCheck`, which fails on any difference.
- Error Prone runs inside `javac`, on every source set, with its default checks.
- `javac` runs with `-Xlint:all,-serial -Werror`: every compiler warning, including an Error Prone warning, fails the build. The `serial` warning is the one exception. No class here uses Java serialization, and the warning would only ask every exception for a `serialVersionUID`. `-parameters` keeps parameter names for Spring.
- A check is suppressed only at the narrowest scope, with `@SuppressWarnings("CheckName")` and a comment that explains why.

### Consequences

- Good, because formatting never comes up in a review, and IDEs apply the same formatter through the google-java-format plugin.
- Good, because Error Prone finds bug patterns at compile time, such as an ignored return value or an `equals` between unrelated types, with no extra task and no rule file.
- Good, because the configuration lives in one place, and every new JVM project inherits it.
- Bad, because google-java-format has no options: its two-space indentation and its line wrapping are fixed. The EditorConfig follows it.
- Bad, because Error Prone runs inside the compiler, so a JDK upgrade can have to wait for an Error Prone release that supports it.
- Bad, because treating warnings as errors can break the build after a dependency upgrade that deprecates an API. The fix is a code change or a narrow suppression with its reason.
- Neutral, because naming and Javadoc conventions, which Checkstyle would enforce, are left to reviews. The ubiquitous language needs a human reviewer anyway.

### Confirmation

- `task lint` runs `spotlessCheck`, and `task typecheck` compiles every source set with Error Prone. CI runs the same tasks.
- A deliberate Error Prone violation and a deliberate formatting error each fail the build. The phase 1 report records this check.

## Pros and Cons of the Options

### Error Prone

- Good, because it finds bugs rather than style issues, with few false positives, while the code compiles.
- Good, because it needs no configuration file.
- Bad, because it depends on compiler internals and needs `--add-exports` flags on recent JDKs. The Gradle plugin `net.ltgt.errorprone` sets them.

### Checkstyle

- Good, because it enforces naming, Javadoc and import conventions, and many Java developers know it.
- Bad, because it is mostly about style, which google-java-format already settles, and its rule file must be kept consistent with the formatter.

### Error Prone and Checkstyle together

- Good, because together they cover bugs and conventions.
- Bad, because a second tool and a rule file add little to the formatter and reviews.

### google-java-format

- Good, because it has no options, it is widely used, and IDE plugins apply it.
- Bad, because its style, with two-space indentation and 100 columns, differs from the IntelliJ IDEA defaults.

### Palantir Java Format

- Good, because it is a fork of google-java-format with four-space indentation and 120 columns.
- Bad, because it is less widely used, and choosing it over google-java-format is a matter of taste, not of correctness.

### Eclipse formatter with a project profile

- Good, because every rule is configurable.
- Bad, because the profile is one more file to maintain and to discuss.

## More Information

- [Spotless](https://github.com/diffplug/spotless), [google-java-format](https://github.com/google/google-java-format), [Error Prone](https://errorprone.info) and its [bug patterns](https://errorprone.info/bugpatterns).
- Revisit if Error Prone blocks a JDK upgrade, or if reviews keep finding convention problems that a tool could catch: Checkstyle with the Google checks would then be the candidate.
- NullAway, an Error Prone plugin that checks nullness, is a candidate for later, because Spring Framework 7 annotates its API with JSpecify. It is outside the stack of §4, so it needs its own ADR and the owner's approval.
