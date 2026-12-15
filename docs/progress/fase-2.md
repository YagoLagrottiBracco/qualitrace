# Phase 2 report: Traceability

Phase 2 builds the Traceability service (§12.1). The domain comes first, in the hybrid learning mode: Claude Code writes the behaviors and the failing tests, and the project owner implements the domain (§9). Then come the use cases, persistence with Flyway, the REST API with problem details, the outbox and its relay, integration tests with Testcontainers, and the architecture tests. The gate: `task test` is green, `task demo:seed` creates lots and their genealogy, and the events show up in RabbitMQ.

**Status on 2026-12-15: checkpoint of the hybrid mode.** The behaviors and the failing tests of the domain are ready, and wait for the owner's implementation (§9, steps 3 and 4). The rest of the phase builds on that domain. This report grows into the full phase report at the end of the phase.

## Hybrid mode: items awaiting the owner

### What to implement

Nine classes of `services/traceability/src/main/java/com/qualitrace/traceability/domain/` are compile-only skeletons: each of their methods throws `UnsupportedOperationException("Not implemented yet")`. Their Javadoc lists their rules, and the behavior pages give each behavior with its test.

| Class | Package | Behaviors | Tests | Failing cases |
| --- | --- | --- | --- | --- |
| `Reason` and `Author` | `shared` | [Reason and author](../domain/behaviors/traceability-lot.md#reason-and-author) | `ReasonTest`, `AuthorTest` | 10 |
| `Quantity` | `lot` | [Quantity](../domain/behaviors/traceability-lot.md#quantity) | `QuantityTest` | 20 |
| `AvailableQuantity` | `lot` | [Available quantity](../domain/behaviors/traceability-lot.md#available-quantity) | `AvailableQuantityTest` | 12 |
| `PlantCode` and `Plant` | `lot` | [Plant](../domain/behaviors/traceability-lot.md#plant) | `PlantCodeTest`, `PlantTest` | 16 |
| `LotCode` | `lot` | [Lot code](../domain/behaviors/traceability-lot.md#lot-code) | `LotCodeTest` | 24 |
| `Lot` | `lot` | [Lot](../domain/behaviors/traceability-lot.md#lot) | `LotTest` | 39 |
| `ProductionStep` | `production` | [The production step](../domain/behaviors/traceability-production-step.md) | `ProductionStepTest` | 9 |

The other types of the domain ship complete, because they hold no logic: the exceptions with their stable codes, the events, `LotStatus`, `UnitOfMeasure`, `StatusChange`, `ProductionStepId` and `Consumption`. They are a proposal too, and you may change them.

### Suggested order

A test also uses the value objects that its class needs, so it fails on them first. For example, every `LotTest` case fails in `LotCode.parse` until `LotCode` works. Following the dependencies:

1. `Reason` and `Author`.
2. `Quantity`, then `AvailableQuantity`.
3. `PlantCode` and `Plant`, then `LotCode`.
4. `Lot`: `create`, `restore` and the accessors first, then `release`, `quarantine` and `recall` with the history, then `consume`, and `pullEvents` last.
5. `ProductionStep`.

### How to work

- `task test:unit` runs every unit test. For Traceability's domain alone, run `./gradlew :services:traceability:test`. Gradle's report is `services/traceability/build/reports/tests/test/index.html`.
- Commit each step as a green commit, `feat(traceability): ...`. Until every test passes, a commit needs `task check` to pass, and its failing tests to be among the ones below ([ADR-0015](../architecture/adr/0015-commit-branch-and-release-conventions.md#red-commits)).
- Remove `@SuppressWarnings("DoNotCallSuggester")` from each class you implement, so that Error Prone checks it fully again.
- The signatures are a proposal: change them if you prefer another design, as long as the behaviors still hold. The tests describe the behaviors, so if a test looks wrong, raise it in the review rather than changing it alone.
- Once everything passes, `task test:unit` also checks that the domain has at least 90% line coverage, and `task test:mutation` runs PIT, which fails under a mutation score of 80%. Its report is `services/traceability/build/reports/pitest/index.html`.
- Then ask for the review (§9, step 5): it points out missing invariants, names outside the ubiquitous language, undue coupling and surviving mutants, and its analysis goes to `docs/learning/`.

### Expected failures

`./gradlew :services:traceability:test --continue` runs 131 test cases, and 130 fail. `DomainExceptionTest` passes, because `DomainException` ships complete. A test with several cases is parameterized, and a property counts as one case.

| Test class | Failing cases | Tests |
| --- | --- | --- |
| `ReasonTest` | 5 | `should_keep_the_text`, `should_reject_a_missing_reason` (4 cases) |
| `AuthorTest` | 5 | `should_keep_the_username`, `should_reject_a_missing_username` (4 cases) |
| `QuantityTest` | 20 | `should_keep_its_amount_and_unit`, `should_reject_an_amount_that_is_not_greater_than_zero` (4 cases), `should_reject_a_fraction_of_a_unit`, `should_accept_a_whole_number_of_units_written_with_decimal_zeros`, `should_accept_three_decimal_places_in_kilograms_and_liters` (2 cases), `should_reject_more_than_three_decimal_places_in_kilograms_and_liters` (2 cases), `should_not_count_trailing_zeros_as_decimal_places`, `should_equal_a_quantity_with_the_same_amount_written_differently`, `should_add_a_quantity_in_the_same_unit`, `should_reject_adding_a_quantity_in_another_unit`, `should_reject_every_amount_that_is_not_greater_than_zero`, `should_equal_itself_however_many_trailing_zeros_the_amount_has`, `should_add_the_amounts`, `should_add_in_any_order`, `should_never_add_quantities_in_different_units` |
| `AvailableQuantityTest` | 12 | `should_start_with_the_whole_quantity`, `should_subtract_a_consumption`, `should_reach_zero_when_everything_is_consumed`, `should_not_be_zero_while_something_is_left`, `should_accept_zero_for_a_lot_that_is_fully_consumed`, `should_reject_a_negative_amount` (2 cases), `should_reject_a_consumption_above_the_available_amount`, `should_reject_a_consumption_in_another_unit`, `should_equal_an_available_quantity_with_the_same_amount_written_differently`, `should_subtract_any_consumption_up_to_the_available_amount`, `should_reject_any_consumption_above_the_available_amount` |
| `PlantCodeTest` | 13 | `should_accept_two_to_six_uppercase_letters_or_digits` (4 cases), `should_reject_a_code_shorter_than_two_or_longer_than_six_characters` (3 cases), `should_reject_characters_other_than_uppercase_letters_from_a_to_z_and_digits` (5 cases), `should_accept_every_code_of_two_to_six_uppercase_letters_or_digits` |
| `PlantTest` | 3 | `should_take_the_date_in_its_own_time_zone` (3 cases) |
| `LotCodeTest` | 24 | `should_write_the_plant_the_date_and_a_four_digit_sequence` (3 cases), `should_reject_a_sequence_below_one` (2 cases), `should_reject_the_ten_thousandth_lot_of_a_day`, `should_read_the_plant_the_date_and_the_sequence_from_text`, `should_reject_text_that_does_not_follow_the_format` (12 cases), `should_reject_a_date_that_does_not_exist` (3 cases), `should_reject_sequence_zero_in_text`, `should_read_back_every_code_it_writes` |
| `LotTest.Creation` | 6 | `should_start_pending_release`, `should_keep_its_code_and_quantity`, `should_make_the_whole_quantity_available`, `should_record_who_created_it_and_when`, `should_start_with_an_empty_history`, `should_record_a_lot_created_event` |
| `LotTest.Release` | 5 | `should_release_a_lot_pending_release`, `should_release_a_quarantined_lot`, `should_reject_releasing_a_released_lot`, `should_reject_releasing_a_recalled_lot`, `should_record_a_lot_released_event` |
| `LotTest.Quarantine` | 5 | `should_quarantine_a_lot_pending_release`, `should_quarantine_a_released_lot`, `should_reject_quarantining_a_quarantined_lot`, `should_reject_quarantining_a_recalled_lot`, `should_record_a_lot_quarantined_event` |
| `LotTest.Recall` | 5 | `should_recall_a_lot_that_is_not_recalled_yet` (3 cases), `should_reject_recalling_a_recalled_lot`, `should_record_a_lot_recalled_event` |
| `LotTest.Consumption` | 11 | `should_lower_the_available_quantity`, `should_keep_its_quantity`, `should_allow_consuming_everything_that_is_available`, `should_reject_consuming_more_than_is_available`, `should_reject_consuming_in_another_unit`, `should_reject_consuming_a_lot_that_is_not_released` (3 cases), `should_keep_its_status_and_history`, `should_record_a_lot_consumed_event`, `should_leave_the_lot_unchanged_when_a_consumption_is_rejected` |
| `LotTest.AuditTrail` | 3 | `should_record_each_status_change_with_its_reason_author_and_time`, `should_leave_the_lot_unchanged_when_a_status_change_is_rejected`, `should_not_let_callers_change_the_history` |
| `LotTest.Restoring` | 2 | `should_restore_a_stored_lot_as_it_was`, `should_not_record_events_when_restored` |
| `LotTest.Events` | 2 | `should_hand_over_its_events_only_once`, `should_hand_over_its_events_in_order` |
| `ProductionStepTest` | 9 | `should_keep_its_inputs_output_author_and_time`, `should_reject_a_step_without_inputs`, `should_reject_a_step_that_consumes_the_same_lot_twice`, `should_reject_a_step_whose_output_is_one_of_its_inputs`, `should_accept_inputs_in_different_units`, `should_record_a_production_step_recorded_event`, `should_keep_its_inputs_when_the_caller_changes_the_list`, `should_not_let_callers_change_its_inputs`, `should_hand_over_its_events_only_once` |

## Delivered so far

### Build and test tools

- JaCoCo measures the line coverage of each Java domain after the unit tests, and fails `task test:unit` and `./gradlew check` under 90% (amendment A12, [ADR-0014](../architecture/adr/0014-testing-strategy-and-test-doubles.md)).
- jqwik and AssertJ in the unit tests, and test fixtures for the test data builders and the fakes.
- `task test:mutation` runs PIT on each Java domain, and fails under a mutation score of 80%.

### Domain

- The behaviors of [the lot](../domain/behaviors/traceability-lot.md) and of [the production step](../domain/behaviors/traceability-production-step.md), in Given/When/Then form, each with its rule and its test.
- 131 test cases in 88 tests, in nine test classes: 63 example tests, 16 parameterized tests and 9 property-based tests. With them come the skeletons, the complete types, and the test fixtures `Examples` and `LotBuilder`.
- Two new terms in the [glossary](../domain/glossary.md#shared-language): Author and Status Change.

### Conventions, dependencies and operations

- [ADR-0015](../architecture/adr/0015-commit-branch-and-release-conventions.md#red-commits) extends the red commits' exemption to the whole wait for the owner's implementation, and records the `DoNotCallSuggester` suppression of the skeletons.
- Dependabot leaves the major updates of the Eclipse Temurin images aside, so Java stays on its LTS line. It had proposed Java 26, which is not an LTS release, in pull request #7, which was closed. JaCoCo and google-java-format are now libraries of the version catalog, where Dependabot can see them.
- The [runbook](../operations/runbook.md#a-jvm-image-build-fails-in-ci-received-status-code-429-from-server-too-many-requests) records the rate limit that failed one CI image build in phase 1.

## Decisions

| Decision | Record |
| --- | --- |
| While the owner implements the domain, every commit of the phase branch shares the red commits' exemption from the test step. Skeleton classes suppress Error Prone's `DoNotCallSuggester` check. | [ADR-0015](../architecture/adr/0015-commit-branch-and-release-conventions.md#red-commits) |
| The build fails under 90% line coverage of the domain. JaCoCo comes from the version catalog, where Dependabot can update it. | [ADR-0014](../architecture/adr/0014-testing-strategy-and-test-doubles.md), [ADR-0002](../architecture/adr/0002-verified-versions-and-update-policy.md#jvm) |
| Mutation testing starts with phase 2, for the reviews of the hybrid mode. It runs on demand and fails under 80%, and phase 7 adds it to CI. PIT runs from its command line, because its Gradle plugin, at 1.19.0, still uses APIs that Gradle 9 deprecates. | [ADR-0014](../architecture/adr/0014-testing-strategy-and-test-doubles.md) |
| jqwik runs the property-based tests, and keeps its database of failed examples under `build/`. | [ADR-0002](../architecture/adr/0002-verified-versions-and-update-policy.md#jvm) |
| The value objects and aggregates that hold rules ship as skeletons. The exceptions, events, enums and plain records ship complete. | This report |
| The test data comes from the `Examples` factory, and from `LotBuilder`, which restores a lot in any status, so that a test of one command does not depend on the others. | [ADR-0014](../architecture/adr/0014-testing-strategy-and-test-doubles.md) |
| Dependabot skips the major updates of the Eclipse Temurin images: moving to the next LTS release is a decision of its own. | [ADR-0002](../architecture/adr/0002-verified-versions-and-update-policy.md#container-images) |

## How to verify manually

```bash
git fetch origin
git switch feature/fase-2-traceability
task check
task test:unit
```

Expected: `task check` passes. `task test:unit` stops in `java:test:unit`, where Gradle reports `131 tests completed, 130 failed`: the cases listed under [Expected failures](#expected-failures).

How the red state was checked:

- `task verify` passed before each commit up to the first red one, and `task check` passed before each later commit.
- Each red commit added its tests to the suite, and all of its new cases failed: 10 of 11 cases failed after the first commit, then 42 of 43, 82 of 83, 121 of 122 and 130 of 131.
- The suite was run against a throwaway implementation of the domain, written only to check the tests, outside the repository. All 131 cases passed, the domain reached 100% of its lines, and PIT killed all 59 mutants. The implementation was then deleted, without being committed or shown, so that the exercise stays the owner's.
- A probe class showed that the coverage check and the mutation threshold fail when they should, then pass: coverage failed at 50% of the lines, and PIT failed at a score of 33%.
- In CI, on ecee8f6, the Java job failed in `java:test:unit` with `131 tests completed, 130 failed`, after its formatting, compilation and architecture steps had passed. The six other jobs passed, the image build and the start of the local stack included.

## Metrics

| Metric | Value |
| --- | --- |
| Unit tests | Traceability's domain: 131 cases in 88 tests, 130 of them red until the owner's implementation. Unchanged elsewhere: 79 for the repository tooling, 2 for Knowledge and 6 for the web app. |
| Integration tests | 6, unchanged. |
| Architecture tests | 4 ArchUnit rules, unchanged. The new domain packages respect them. |
| Coverage | Not measured yet: it starts with the owner's implementation. The throwaway implementation covered 186 of 186 lines and 45 of 46 branches. |
| Mutation score | Not measured yet. Against the throwaway implementation, PIT killed 59 of 59 mutants in 46 seconds. |
| `task check` duration | 85 to 98 seconds on the development machine. |
| `task verify` duration | 113 to 291 seconds before the red tests. The slower runs followed changes to the convention plugins, which Gradle then compiles again. |
| CI duration | 3 min 45 s for the run on ecee8f6, the last commit before this report ([run 49545052868](https://github.com/YagoLagrottiBracco/qualitrace/actions/runs/49545052868)). |
| Commits on the branch | 14 before this report: 5 `test`, 4 `build`, 4 `docs` and 1 `ci`. The report adds 1 `docs`. |

## Known technical debt

- **CI is red on this branch** until the owner's implementation turns the tests green, as ADR-0015 allows. The pull request stays a draft, and the required `CI OK` check blocks its merge.
- **No lockfile for the JVM dependencies**, carried over from phase 1. Gradle's dependency locking comes with the first business dependencies of this phase.
- **markdownlint and actionlint still run by hand.** Amendment A13 approved them, and their ADR and their tasks come later in this phase.
- **Each CI run downloads the dependencies of the JVM image builds again**, which met the rate limit of Maven Central once ([runbook](../operations/runbook.md#a-jvm-image-build-fails-in-ci-received-status-code-429-from-server-too-many-requests)).
- **Slow first test cases.** The first property-based tests of the domain suite take 0.3 to 1.3 seconds, and its first case about 0.4 seconds, above the 200 ms of §6.3. The [testing strategy](../testing/strategy.md#exceptions-to-the-200-ms-rule) records the reasons.

## Questions for the owner

1. **Work while you implement.** May I go ahead, on a branch of its own from `develop`, with the parts of phase 2 that do not depend on the domain? They are amendment A13 (markdownlint-cli2 and actionlint in `task lint` and in CI, with their ADR) and a lasting fix for the rate limit in the CI image build. The rest of the phase waits for your domain and its review. Recommendation: yes. That branch never touches the phase branch, so your commits and mine do not collide.

## Not verified

- That Dependabot updates JaCoCo and google-java-format through their new catalog entries. It reads the catalog on `develop`, once a week, so this shows after the merge.
- The coverage and mutation thresholds on the owner's code. They were checked with a probe class and with the throwaway implementation.
- Where jqwik keeps its database when an IDE runs the tests itself instead of Gradle.
- PIT in CI: it runs on demand, on the development machine, until phase 7.
