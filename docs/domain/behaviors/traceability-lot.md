# Behaviors of the Lot aggregate

This page describes the `Lot` aggregate of Traceability, and the value objects it uses, as behaviors in Given/When/Then form. Each behavior names the rule it covers, from the [invariants](../invariants.md), and the unit test that checks it. The tests live in `services/traceability/src/test/java/com/qualitrace/traceability/domain/`, in the package of the class they test.

In the hybrid learning mode (master prompt §9), the project owner implements the domain code until these tests pass. The signatures in the code are a proposal: the owner may change them, as long as these behaviors still hold ([ADR-0015](../../architecture/adr/0015-commit-branch-and-release-conventions.md#red-commits)).

## Scope

| Rule | Where it holds |
| --- | --- |
| T1: format of the lot code, which never changes | `LotCode` and `Plant`, on this page. `LotCode` is a value object, and `Lot` has no command that changes its code. |
| T1: unique lot codes | The persistence adapter, with a unique constraint and a counter per plant and day ([OQ-4](../invariants.md#oq-4-lot-code-details)). |
| T2: quantities | `Quantity` and `AvailableQuantity`, on this page. |
| T3, T4, T6, T7 and T8 | `Lot`, on this page. |
| T4 under concurrent production steps | Optimistic locking in the persistence adapter. |
| T5 and T11: a recall reaches every descendant | The recall use case, which recalls the lot and each of its descendants in one transaction ([amendment A9](../../spec/amendments.md#2026-12-14-phase-0-gate)). Each lot records its own `LotRecalled` event, as this page describes. |
| T9 and T10 | [The production step](traceability-production-step.md). |

In the tables below, the Rule column names the invariant, or the open question that settled the rule ([OQ-1](../invariants.md#oq-1-lot-lifecycle), [OQ-2](../invariants.md#oq-2-quantity-semantics) and [OQ-4](../invariants.md#oq-4-lot-code-details)). §3.3 and §8.2 point to the master prompt's rules for domain events and for persistence.

## Reason and author

Every status change records why it happened and who made it (T7), and a release always gives a reason (T3). Both are value objects, so an empty reason or author never reaches the aggregate.

| Rule | Given | When | Then | Test |
| --- | --- | --- | --- | --- |
| T7 | The username `manager` | An author is created | It keeps the username | `AuthorTest.should_keep_the_username` |
| T7 | No username, an empty one, or only whitespace | An author is created | It is rejected with `MissingAuthorException` | `AuthorTest.should_reject_a_missing_username` |
| T3, T7 | The text "Supplier certificate checked" | A reason is created | It keeps the text | `ReasonTest.should_keep_the_text` |
| T3, T7 | No text, an empty one, or only whitespace | A reason is created | It is rejected with `MissingReasonException` | `ReasonTest.should_reject_a_missing_reason` |

## Quantity

A quantity is an amount greater than zero with its unit: `KG`, `L` or `UN` (T2). A `UN` amount is a whole number, and a `KG` or `L` amount has at most three decimal places (OQ-2). The tests are in `QuantityTest`; "property" marks a property-based test, which jqwik runs with many generated values.

| Rule | Given | When | Then | Test |
| --- | --- | --- | --- | --- |
| T2 | 12.5 L | The quantity is created | Its amount is 12.5, and its unit `L` | `should_keep_its_amount_and_unit` |
| T2 | An amount of 0, 0.000, -1 or -0.001 | A quantity in kilograms is created | It is rejected with `InvalidQuantityException` | `should_reject_an_amount_that_is_not_greater_than_zero` |
| T2 | Any amount of zero or less, in any unit | A quantity is created | It is rejected with `InvalidQuantityException` | `should_reject_every_amount_that_is_not_greater_than_zero` (property) |
| OQ-2 | 1.5 UN | The quantity is created | It is rejected with `InvalidQuantityException` | `should_reject_a_fraction_of_a_unit` |
| OQ-2 | 3.00 UN | The quantity is created | It equals 3 UN | `should_accept_a_whole_number_of_units_written_with_decimal_zeros` |
| OQ-2 | 1.234 KG, or 1.234 L | The quantity is created | Its amount is 1.234 | `should_accept_three_decimal_places_in_kilograms_and_liters` |
| OQ-2 | 1.2345 KG, or 1.2345 L | The quantity is created | It is rejected with `InvalidQuantityException` | `should_reject_more_than_three_decimal_places_in_kilograms_and_liters` |
| OQ-2 | 1.2340 KG | The quantity is created | Its amount is 1.234: trailing zeros are not decimal places | `should_not_count_trailing_zeros_as_decimal_places` |
| T2 | 10.0 KG and 10 KG | They are compared | They are equal, with the same hash code | `should_equal_a_quantity_with_the_same_amount_written_differently` |
| T2 | Any amount in kilograms, and the same amount with 1 to 5 more trailing zeros | They are compared | They are equal | `should_equal_itself_however_many_trailing_zeros_the_amount_has` (property) |
| T2 | 2.5 KG and 1.25 KG | They are added | The sum is 3.75 KG | `should_add_a_quantity_in_the_same_unit` |
| T2 | Any two amounts in kilograms | They are added | The sum's amount is the sum of the amounts, in kilograms | `should_add_the_amounts` (property) |
| T2 | Any two amounts in kilograms | They are added in either order | Both sums are equal | `should_add_in_any_order` (property) |
| T2 | 2 KG and 1 L | They are added | It is rejected with `UnitMismatchException` | `should_reject_adding_a_quantity_in_another_unit` |
| T2 | Quantities in any two different units | They are added | It is rejected with `UnitMismatchException` | `should_never_add_quantities_in_different_units` (property) |

## Available quantity

The available quantity is the part of a lot's quantity that production steps have not consumed yet. Unlike a quantity, it can reach zero (OQ-2), and a consumption never takes it below zero (T4). The tests are in `AvailableQuantityTest`.

| Rule | Given | When | Then | Test |
| --- | --- | --- | --- | --- |
| OQ-2 | A quantity of 100 KG | Its available quantity is taken | 100 KG are available | `should_start_with_the_whole_quantity` |
| T4 | 100 KG available | 30 KG are consumed | 70 KG are available | `should_subtract_a_consumption` |
| OQ-2 | 100 KG available | 100 KG are consumed | Nothing is left | `should_reach_zero_when_everything_is_consumed` |
| OQ-2 | 0.001 KG available | It is asked whether nothing is left | The answer is no | `should_not_be_zero_while_something_is_left` |
| OQ-2 | 0 KG, for a lot that is fully consumed | The available quantity is created | It is accepted, and nothing is left | `should_accept_zero_for_a_lot_that_is_fully_consumed` |
| OQ-2 | An amount of -1 or -0.001 | An available quantity in kilograms is created | It is rejected with `InvalidQuantityException` | `should_reject_a_negative_amount` |
| T4 | 70 KG available | 70.001 KG are consumed | It is rejected with `InsufficientAvailableQuantityException` | `should_reject_a_consumption_above_the_available_amount` |
| T2 | 70 KG available | 1 L is consumed | It is rejected with `UnitMismatchException` | `should_reject_a_consumption_in_another_unit` |
| OQ-2 | 70.0 KG and 70 KG available | They are compared | They are equal, with the same hash code | `should_equal_an_available_quantity_with_the_same_amount_written_differently` |
| T4 | Any amount available, in kilograms | Any amount up to it is consumed | The difference is available | `should_subtract_any_consumption_up_to_the_available_amount` (property) |
| T4 | Any amount available, in kilograms | Any larger amount is consumed | It is rejected with `InsufficientAvailableQuantityException` | `should_reject_any_consumption_above_the_available_amount` (property) |

## Plant

A plant code has 2 to 6 uppercase letters from A to Z or digits, and each plant has a time zone: the date in a lot code is the plant's local date (OQ-4). The tests are in `PlantCodeTest` and `PlantTest`.

| Rule | Given | When | Then | Test |
| --- | --- | --- | --- | --- |
| OQ-4 | SP, SPO, PLANT1 or 123456 | A plant code is created | It keeps the value | `PlantCodeTest.should_accept_two_to_six_uppercase_letters_or_digits` |
| OQ-4 | Any 2 to 6 characters from A to Z and from 0 to 9 | A plant code is created | It keeps the value | `PlantCodeTest.should_accept_every_code_of_two_to_six_uppercase_letters_or_digits` (property) |
| OQ-4 | An empty code, S or PLANT12 | A plant code is created | It is rejected with `InvalidPlantCodeException` | `PlantCodeTest.should_reject_a_code_shorter_than_two_or_longer_than_six_characters` |
| OQ-4 | spo, Spo, SP-1, "SP O" or SPÓ | A plant code is created | It is rejected with `InvalidPlantCodeException` | `PlantCodeTest.should_reject_characters_other_than_uppercase_letters_from_a_to_z_and_digits` |
| OQ-4 | A plant in UTC, in America/Sao_Paulo or in Asia/Tokyo | It is asked for its local date at an instant | It answers with the date in its own time zone: at 2026-12-15T01:30:00Z, it is still 2026-12-14 in São Paulo | `PlantTest.should_take_the_date_in_its_own_time_zone` |

## Lot code

A lot code is written `{PLANT}-{YYYYMMDD}-{SEQ4}` (T1). The sequence counts the lots of a plant and day from 0001, and the 10,000th lot of a day fails with a domain error (OQ-4). The tests are in `LotCodeTest`.

| Rule | Given | When | Then | Test |
| --- | --- | --- | --- | --- |
| T1 | The plant SPO, the date 2026-12-15, and the sequence 1, 42 or 9999 | The lot code is written | It reads SPO-20261215-0001, SPO-20261215-0042 or SPO-20261215-9999 | `should_write_the_plant_the_date_and_a_four_digit_sequence` |
| OQ-4 | The sequence 0 or -1 | A lot code is created | It is rejected with `InvalidLotCodeException` | `should_reject_a_sequence_below_one` |
| OQ-4 | The sequence 10000: the 10,000th lot of a day | A lot code is created | It is rejected with `DailyLotLimitReachedException` | `should_reject_the_ten_thousandth_lot_of_a_day` |
| T1 | The text SPO-20261215-0042 | It is read as a lot code | The plant is SPO, the date 2026-12-15 and the sequence 42 | `should_read_the_plant_the_date_and_the_sequence_from_text` |
| T1 | Text outside the format: empty text, a missing part or hyphen, a part too short or too long, lowercase letters, a letter in the sequence, or spaces around the code | It is read as a lot code | It is rejected with `InvalidLotCodeException` | `should_reject_text_that_does_not_follow_the_format` |
| T1 | A date that does not exist: month 13, 30 February, or day 0 | It is read as a lot code | It is rejected with `InvalidLotCodeException` | `should_reject_a_date_that_does_not_exist` |
| OQ-4 | The sequence 0000 | It is read as a lot code | It is rejected with `InvalidLotCodeException` | `should_reject_sequence_zero_in_text` |
| T1 | Any plant code, any date from 2000 to 2999, and any sequence from 1 to 9999 | The lot code is written, then read back | The result equals the original | `should_read_back_every_code_it_writes` (property) |

## Lot

A new lot waits for release (OQ-1, positive release). Only a released lot can be consumed, and a recalled lot is final (T8):

```mermaid
stateDiagram-v2
    [*] --> PENDING_RELEASE: create
    PENDING_RELEASE --> RELEASED: release
    QUARANTINED --> RELEASED: release
    PENDING_RELEASE --> QUARANTINED: quarantine
    RELEASED --> QUARANTINED: quarantine
    PENDING_RELEASE --> RECALLED: recall
    RELEASED --> RECALLED: recall
    QUARANTINED --> RECALLED: recall
    RECALLED --> [*]
```

A status change that the diagram does not show is rejected with `InvalidLotTransitionException`. The tests are in `LotTest`, one nested class per section below. Their lots come from the test data builder `LotBuilder`, for example `aLot().quarantined().build()`.

### Creation

| Rule | Given | When | Then | Test |
| --- | --- | --- | --- | --- |
| OQ-1 | A lot code, 100 KG, the operator and a time | The lot is created | It is `PENDING_RELEASE` | `should_start_pending_release` |
| T1, T2 | The lot code SPO-20261215-0007 and 25.5 L | The lot is created | It keeps its code and its quantity | `should_keep_its_code_and_quantity` |
| OQ-2 | 100 KG | The lot is created | 100 KG are available | `should_make_the_whole_quantity_available` |
| T7 | The operator, at a given time | The lot is created | It records who created it, and when | `should_record_who_created_it_and_when` |
| T7 | A new lot | The lot is created | Its history is empty: a creation is not a status change | `should_start_with_an_empty_history` |
| §3.3 | A lot code, 100 KG, the operator and a time | The lot is created | It records `LotCreated`, with the code, the quantity, the author and the time | `should_record_a_lot_created_event` |

### Release

The reason of a release is never empty (T3), because `Reason` rejects empty text.

| Rule | Given | When | Then | Test |
| --- | --- | --- | --- | --- |
| OQ-1 | A lot pending release | The manager releases it, with a reason | It is `RELEASED` | `should_release_a_lot_pending_release` |
| T3 | A quarantined lot | The manager releases it, with a reason | It is `RELEASED` | `should_release_a_quarantined_lot` |
| OQ-1 | A released lot | It is released again | It is rejected with `InvalidLotTransitionException` | `should_reject_releasing_a_released_lot` |
| T8 | A recalled lot | It is released | It is rejected with `InvalidLotTransitionException` | `should_reject_releasing_a_recalled_lot` |
| §3.3 | A quarantined lot | The manager releases it | It records `LotReleased`, with the code, the reason, the author and the time | `should_record_a_lot_released_event` |

### Quarantine

| Rule | Given | When | Then | Test |
| --- | --- | --- | --- | --- |
| OQ-1 | A lot pending release | The inspector quarantines it, with a reason | It is `QUARANTINED` | `should_quarantine_a_lot_pending_release` |
| OQ-1 | A released lot | The inspector quarantines it, with a reason | It is `QUARANTINED` | `should_quarantine_a_released_lot` |
| OQ-1 | A quarantined lot | It is quarantined again | It is rejected with `InvalidLotTransitionException` | `should_reject_quarantining_a_quarantined_lot` |
| T8 | A recalled lot | It is quarantined | It is rejected with `InvalidLotTransitionException` | `should_reject_quarantining_a_recalled_lot` |
| §3.3 | A released lot | The inspector quarantines it | It records `LotQuarantined`, with the code, the reason, the author and the time | `should_record_a_lot_quarantined_event` |

### Recall

The recall of the descendants (T5 and T11) is the recall use case's job: it calls `recall` on the lot and on each descendant.

| Rule | Given | When | Then | Test |
| --- | --- | --- | --- | --- |
| T5 | A lot pending release, released or quarantined | The manager recalls it, with a reason | It is `RECALLED` | `should_recall_a_lot_that_is_not_recalled_yet` |
| T8 | A recalled lot | It is recalled again | It is rejected with `InvalidLotTransitionException` | `should_reject_recalling_a_recalled_lot` |
| T5 | A released lot | The manager recalls it | It records `LotRecalled`, with the code, the reason, the author and the time | `should_record_a_lot_recalled_event` |

### Consumption

A production step consumes part of each input lot. The step itself is described in [its own page](traceability-production-step.md).

| Rule | Given | When | Then | Test |
| --- | --- | --- | --- | --- |
| T4 | A released lot of 100 KG | 30 KG are consumed | 70 KG are available | `should_lower_the_available_quantity` |
| T6 | A released lot of 100 KG | 30 KG are consumed | Its quantity is still 100 KG | `should_keep_its_quantity` |
| T4 | A released lot with 40 KG available | 40 KG are consumed | Nothing is left | `should_allow_consuming_everything_that_is_available` |
| T4 | A released lot with 40 KG available | 40.001 KG are consumed | It is rejected with `InsufficientAvailableQuantityException` | `should_reject_consuming_more_than_is_available` |
| T2 | A released lot of 100 KG | 1 L is consumed | It is rejected with `UnitMismatchException` | `should_reject_consuming_in_another_unit` |
| T3, T8, OQ-1 | A lot pending release, quarantined or recalled | 1 KG is consumed | It is rejected with `LotNotReleasedException` | `should_reject_consuming_a_lot_that_is_not_released` |
| T7 | A released lot | 30 KG are consumed | Its status and its history do not change: a consumption is not a status change | `should_keep_its_status_and_history` |
| §3.3 | A released lot of 100 KG | 30 KG are consumed | It records `LotConsumed`, with the 30 KG consumed and the 70 KG left | `should_record_a_lot_consumed_event` |
| T4 | A released lot with 40 KG available | 50 KG are consumed, which is rejected | 40 KG are still available, and no event is recorded | `should_leave_the_lot_unchanged_when_a_consumption_is_rejected` |

### Audit trail

| Rule | Given | When | Then | Test |
| --- | --- | --- | --- | --- |
| T7 | A lot pending release | The manager releases it, and the inspector quarantines it two hours later | The history holds both changes, oldest first, each with its statuses before and after, its reason, its author and its time | `should_record_each_status_change_with_its_reason_author_and_time` |
| T7, T8 | A recalled lot | It is recalled again, which is rejected | Its status, its history and its events do not change | `should_leave_the_lot_unchanged_when_a_status_change_is_rejected` |
| T7 | A lot with one status change | A caller adds an entry to the history it received | The list refuses it with `UnsupportedOperationException`: nobody forges the history | `should_not_let_callers_change_the_history` |

### Restoring a stored lot

The persistence adapter rebuilds each lot from the database, through a factory method of its own (§8.2).

| Rule | Given | When | Then | Test |
| --- | --- | --- | --- | --- |
| §8.2 | The stored state of a lot: its code, quantity, available quantity, status, creator, creation time and history | The lot is restored | It has exactly that state | `should_restore_a_stored_lot_as_it_was` |
| §3.3 | A stored lot | The lot is restored | It records no event: restoring changes nothing | `should_not_record_events_when_restored` |

### Events

The use case takes the recorded events after each change. `LotCreated`, `LotReleased`, `LotQuarantined` and `LotRecalled` go to the outbox in the same transaction, to be published to other services (§3.3). `LotConsumed` stays inside Traceability ([event storming](../event-storming.md)).

| Rule | Given | When | Then | Test |
| --- | --- | --- | --- | --- |
| §3.3 | A new lot | Its events are taken twice | The first time gives `LotCreated`, and the second nothing | `should_hand_over_its_events_only_once` |
| §3.3 | A lot that was created, released and consumed | Its events are taken | They come in order: `LotCreated`, `LotReleased` and `LotConsumed` | `should_hand_over_its_events_in_order` |

## Errors

Each domain exception carries a stable code, which the web adapter puts in its problem detail (§3.3). `DomainExceptionTest.should_expose_the_stable_code_of_the_broken_rule` checks the mechanism.

| Exception | Code | Rule |
| --- | --- | --- |
| `MissingAuthorException` | `author.missing` | T7 |
| `MissingReasonException` | `reason.missing` | T3, T7 |
| `InvalidQuantityException` | `quantity.invalid` | T2, OQ-2 |
| `UnitMismatchException` | `quantity.unit-mismatch` | T2 |
| `InvalidPlantCodeException` | `plant-code.invalid` | OQ-4 |
| `InvalidLotCodeException` | `lot-code.invalid` | T1, OQ-4 |
| `DailyLotLimitReachedException` | `lot-code.daily-limit-reached` | OQ-4 |
| `InvalidLotTransitionException` | `lot.invalid-transition` | OQ-1, T8 |
| `LotNotReleasedException` | `lot.not-released` | T3, T8, OQ-1 |
| `InsufficientAvailableQuantityException` | `lot.insufficient-available-quantity` | T4 |
