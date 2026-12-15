# Behaviors of the ProductionStep aggregate

This page describes the `ProductionStep` aggregate of Traceability as behaviors in Given/When/Then form. A production step consumes quantities of one or more input lots and produces a new output lot (RF-T2), which links those lots in the genealogy. Each behavior names the rule it covers, from the [invariants](../invariants.md), and the unit test that checks it, in `ProductionStepTest`.

In the hybrid learning mode (master prompt §9), the project owner implements the domain code until these tests pass. The signatures in the code are a proposal: the owner may change them, as long as these behaviors still hold ([ADR-0015](../../architecture/adr/0015-commit-branch-and-release-conventions.md#red-commits)).

## Scope

| Rule | Where it holds |
| --- | --- |
| T9: the genealogy has no cycles | `ProductionStep`, on this page, together with the use case, which always creates a new output lot. |
| T10: at least one input lot and exactly one output lot | `ProductionStep`, on this page. |
| T2, T3 and T4 for each input lot | [The lot](traceability-lot.md#consumption): the use case consumes each input lot through `Lot.consume`, which accepts only a released lot, in its own unit and within its available quantity. |
| One transaction for the whole step | The use case, which records the step, consumes the input lots and creates the output lot together, with optimistic locking ([amendment A9](../../spec/amendments.md#2026-12-14-phase-0-gate)). |

The step records which lots it consumed, and how much of each. It does not change the lots, and the output lot's quantity does not depend on the inputs, because yields vary (T10).

## Recording a step

In the tables below, the Rule column names the invariant, or the requirement RF-T2 of the master prompt. §3.3 points to the master prompt's rule for domain events.

| Rule | Given | When | Then | Test |
| --- | --- | --- | --- | --- |
| T10 | Two inputs, 30 KG of SPO-20261215-0001 and 12.5 KG of SPO-20261215-0002, and the output lot SPO-20261215-0003 | The operator records the step | It keeps its identity, its inputs in the order given, its output lot, its author and its time | `should_keep_its_inputs_output_author_and_time` |
| T10 | No inputs | The step is recorded | It is rejected with `InvalidProductionStepException` | `should_reject_a_step_without_inputs` |
| RF-T2 | The same input lot twice, with 10 KG and 5 KG | The step is recorded | It is rejected with `InvalidProductionStepException`: each input lot appears once, with all that the step consumes from it | `should_reject_a_step_that_consumes_the_same_lot_twice` |
| T9 | An output lot that is also one of the inputs | The step is recorded | It is rejected with `InvalidProductionStepException`, so no lot comes from itself | `should_reject_a_step_whose_output_is_one_of_its_inputs` |
| T10 | Inputs in kilograms, in liters and in units | The step is recorded | It is accepted: a step may mix units, because the output lot does not depend on them | `should_accept_inputs_in_different_units` |
| §3.3 | One input and an output lot | The operator records the step | It records `ProductionStepRecorded`, with its identity, its inputs, its output lot, its author and its time | `should_record_a_production_step_recorded_event` |

## Protecting the inputs

The step owns its list of inputs: no caller can change it after the step is recorded.

| Rule | Given | When | Then | Test |
| --- | --- | --- | --- | --- |
| RF-T2 | A step recorded from a list of one input | The caller adds an input to its own list afterwards | The step still has one input | `should_keep_its_inputs_when_the_caller_changes_the_list` |
| RF-T2 | A recorded step | A caller adds an input to the list it received | The list refuses it with `UnsupportedOperationException` | `should_not_let_callers_change_its_inputs` |

## Events

The use case takes the recorded event after the step is recorded. `ProductionStepRecorded` stays inside Traceability: other services do not receive it ([event storming](../event-storming.md)).

| Rule | Given | When | Then | Test |
| --- | --- | --- | --- | --- |
| §3.3 | A recorded step | Its events are taken twice | The first time gives `ProductionStepRecorded`, and the second nothing | `should_hand_over_its_events_only_once` |

## Errors

| Exception | Code | Rule |
| --- | --- | --- |
| `InvalidProductionStepException` | `production-step.invalid` | T9, T10, RF-T2 |
