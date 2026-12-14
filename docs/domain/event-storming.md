# Event storming

This is a textual event storming of QualiTrace: the big picture first, then each bounded context. For each context it lists the commands, the aggregates that accept or reject them, the domain events they produce, the policies that react to events, the read models people use and the hotspots that needed a decision. Terms follow the [glossary](glossary.md). The [invariants review](invariants.md#open-questions) analyzes every hotspot, with options and a recommendation, and its [decision log](invariants.md#decision-log) records how the owner settled each one.

## Legend

| Element | Sticky note in a workshop | Meaning |
| --- | --- | --- |
| Domain event | Orange | Something that happened, in the past tense, such as `LotQuarantined`. |
| Command | Blue | An intention to change the system, such as `QuarantineLot`. |
| Actor | Small yellow | Who issues the command, by [role](glossary.md#shared-language). |
| Aggregate | Large yellow | The consistency boundary that accepts or rejects a command. |
| Policy | Lilac | A reaction: "whenever this event happens, issue that command". |
| Read model | Green | Data people look at to make a decision. |
| External system | Pink | Something we integrate with but do not build. |
| Hotspot | Red | A question or conflict that needs a decision. |

## Big picture

The main flow, end to end:

1. A production operator registers a lot of raw material: `LotCreated`. The lot starts as `PENDING_RELEASE`.
2. A quality manager releases it for use: `LotReleased` (positive release).
3. The operator records a production step that consumes released input lots and produces an output lot, which also starts as `PENDING_RELEASE`: `ProductionStepRecorded`, one `LotConsumed` per input lot, and `LotCreated` for the output lot.
4. A quality manager quarantines a suspect lot: `LotQuarantined`.
5. Quality updates its lot snapshot from the integration events (policy P2).
6. A quality inspector inspects the lot with a template: `InspectionStarted`, `InspectionItemAnswered`, `InspectionCompleted`.
7. A critical item failed, so a nonconformity opens when the inspection is completed (policy P1): `NonconformityOpened`.
8. Quality asks Knowledge for a classification suggestion, without blocking (policy P3): `ClassificationSuggested` or `ClassificationUnavailable`.
9. The quality manager analyzes the nonconformity, assesses its severity and plans corrective actions: `NonconformityAnalysisStarted`, `SeverityAssessed`, `CorrectiveActionPlanned`.
10. Action owners complete the actions: `CorrectiveActionCompleted`.
11. The manager verifies effectiveness and closes the nonconformity: `VerificationStarted`, `EffectivenessChecked`, `NonconformityClosed`. A "not effective" check reopens it instead: `NonconformityReopened`.
12. The quarantined lot is released again (`LotReleased`). If the problem reached other lots, it is recalled with every descendant instead, with one `LotRecalled` per affected lot.
13. At any time, someone asks the assistant how a procedure works. The reply is an answer with citations (`QuestionAnswered`) or "not found" (`AnswerNotFound`).

```mermaid
flowchart LR
  subgraph TRC["Traceability"]
    lotCreated(["LotCreated"]) --> lotReleased(["LotReleased"])
    lotReleased --> stepRecorded(["ProductionStepRecorded"])
    stepRecorded --> lotQuarantined(["LotQuarantined"])
    lotQuarantined --> lotReleased
    lotQuarantined --> lotRecalled(["LotRecalled"])
  end
  subgraph QLT["Quality"]
    snapshot[("LotSnapshot")]
    inspectionCompleted(["InspectionCompleted"]) --> ncOpened(["NonconformityOpened"])
    ncOpened --> actionPlanned(["CorrectiveActionPlanned"])
    actionPlanned --> checked(["EffectivenessChecked"])
    checked --> ncClosed(["NonconformityClosed"])
  end
  subgraph KNW["Knowledge"]
    suggested(["ClassificationSuggested"])
    answered(["QuestionAnswered"])
  end
  lotCreated -.->|integration event| snapshot
  lotQuarantined -.->|integration event| snapshot
  lotReleased -.->|integration event| snapshot
  lotRecalled -.->|integration event| snapshot
  ncOpened -->|request, non-blocking| suggested
```

## Traceability

### Traceability: commands, aggregates and events

| Command | Actor | Aggregate | Domain events | Rules |
| --- | --- | --- | --- | --- |
| `CreateLot` | Production operator | Lot | `LotCreated` | T1, T2; the lot starts as `PENDING_RELEASE` |
| `RecordProductionStep` | Production operator | Production step, its input lots and the new output lot | `ProductionStepRecorded`, `LotConsumed` (one per input lot), `LotCreated` (output lot) | T2, T3, T4; input lots must be released, and the output lot starts as `PENDING_RELEASE` |
| `QuarantineLot` | Quality inspector or quality manager | Lot | `LotQuarantined` | Reason required |
| `ReleaseLot` | Quality manager | Lot | `LotReleased` | T3, T6; from `PENDING_RELEASE` or `QUARANTINED` |
| `RecallLot` | Quality manager | Lot and all its descendants | `LotRecalled` (one per affected lot) | T5 |

The actors are a proposal. The permission matrix of phase 5 (`docs/operations/security.md`) is the authority on who may do what.

Queries: `GetLot`; `ListLots`, with filters and pagination; `GetGenealogy`, for ancestors and descendants, 5 levels deep by default.

Integration events published on the `qualitrace.events` exchange: `LotCreated`, `LotQuarantined`, `LotReleased` and `LotRecalled`, with versioned routing keys such as `traceability.lot.quarantined.v1`. `ProductionStepRecorded` and `LotConsumed` stay inside Traceability.

### Traceability read models

- Lot list, filtered by status, plant and date, with pagination.
- Lot detail, with the genealogy tree of ancestors and descendants.

### Traceability hotspots

- **H1.** A lot's first status is not defined, nor which statuses can be consumed: T3 only covers quarantine.
- **H2.** A production step changes several lots, and a recall changes a whole genealogy, but a transaction should change one aggregate (§3.3).
- **H3.** T6 forbids changing the quantity of a released lot, yet consumption lowers its available quantity. No command corrects a quantity.
- **H4.** Lot code details: the plant code format, the sequence scope, which date and time zone the code uses, and what happens after 9999 lots in a day.

## Quality

### Quality: commands, aggregates and events

| Command | Actor | Aggregate | Domain events | Rules |
| --- | --- | --- | --- | --- |
| `CreateInspectionTemplate`, `ReviseInspectionTemplate`, `ArchiveInspectionTemplate` | Quality manager | Inspection template | `InspectionTemplateCreated`, `InspectionTemplateRevised`, `InspectionTemplateArchived` | RF-Q1 |
| `StartInspection` | Quality inspector | Inspection | `InspectionStarted` | The lot must be known to Quality |
| `AnswerItem` | Quality inspector | Inspection | `InspectionItemAnswered` | The answer matches the item type |
| `CompleteInspection` | Quality inspector | Inspection | `InspectionCompleted` (passed or failed) | Q1 |
| `OpenNonconformity` | Policy P1 | Nonconformity | `NonconformityOpened` | Q2 |
| `StartAnalysis` | Quality manager | Nonconformity | `NonconformityAnalysisStarted` | Q3, Q7 |
| `AssessSeverity` | Quality manager | Nonconformity | `SeverityAssessed` | Q5; required before `ACTION_PLANNED` |
| `PlanCorrectiveAction` | Quality manager | Nonconformity | `CorrectiveActionPlanned` | Q3; owner and due date required |
| `CompleteCorrectiveAction` | Action owner | Nonconformity | `CorrectiveActionCompleted` | |
| `StartVerification` | Quality manager | Nonconformity | `VerificationStarted` | Q3, Q4; every corrective action completed |
| `RecordEffectivenessCheck` | Quality manager | Nonconformity | `EffectivenessChecked` (effective or not effective) | Q6; a "not effective" check reopens the nonconformity |
| `CloseNonconformity` | Quality manager | Nonconformity | `NonconformityClosed` | Q3, Q4; the latest check is effective |
| `ReopenNonconformity` | Quality manager | Nonconformity | `NonconformityReopened` | Q3 |
| `RequestClassificationSuggestion` | Quality inspector or manager, or policy P3 | Nonconformity | `ClassificationSuggested` or `ClassificationUnavailable` | RF-Q6, §3.5 |

Corrective actions are modeled as entities inside the nonconformity aggregate. Q4 ("no closing with open corrective actions") then holds within one transaction. "CRUD" of templates (RF-Q1) becomes create, revise and archive: a template that inspections already used is never deleted.

### Quality policies

- **P1.** Whenever an inspection is completed with failed critical items, open one nonconformity per failed item, unless that item already has one (Q2). It runs when the inspection is completed ([OQ-5](invariants.md#oq-5-when-a-nonconformity-opens)).
- **P2.** Whenever `LotCreated`, `LotQuarantined`, `LotReleased` or `LotRecalled` arrives from Traceability, update the lot snapshot. A message that was already processed is ignored (inbox).
- **P3.** Whenever a nonconformity opens, request a classification suggestion. If Knowledge does not answer, mark the suggestion as unavailable and let people request it again.

### Quality read models

- Lot snapshot: the lot data Quality needs, such as code, plant and status.
- Quality dashboard: open nonconformities by severity, overdue corrective actions and failed inspections in a period.
- Nonconformity list, filterable, and kanban board by status.
- Inspection template catalog.

### Quality hotspots

- **H5.** Quality does not consume `LotReleased` (§5.2), so a released lot would stay quarantined in the snapshot.
- **H6.** When does a nonconformity open: when a critical item is answered as failed, or when the inspection is completed?
- **H7.** Which severity does an automatically opened nonconformity start with?
- **H8.** Is the classification requested automatically when a nonconformity opens, on demand, or both?
- **H9.** What happens to running and finished inspections when their template is revised?
- **H10.** What does `REOPENED` mean: a status that waits for someone, or a step straight back to `OPEN`? What triggers it?
- **H11.** Can an inspection start for a lot whose `LotCreated` event has not arrived yet?
- **H12.** Does a recall have any effect in Quality, such as opening a nonconformity?

## Knowledge

### Knowledge: commands, aggregates and events

| Command | Actor | Aggregate | Domain events | Rules |
| --- | --- | --- | --- | --- |
| `IngestSopDocument` | Quality manager or admin | SOP document | `SopDocumentIngested` | K1; version required |
| `AskQuestion` | Any signed-in user | None: a query over chunks | `QuestionAnswered` or `AnswerNotFound` | K1, K2 |
| `ClassifyNonconformity` | Quality service | None: a stateless query | `NonconformityClassified` or `ClassificationRejected` | K3 |
| `RunEvaluation` | Developer or CI | Evaluation | `EvaluationCompleted` | RF-K4 |

Knowledge publishes no integration events. Quality calls it synchronously, and Quality's flow never waits for it.

External systems: the LLM provider (fake, Ollama or OpenAI-compatible) and the embedding provider, both behind ports.

### Knowledge hotspots

- **H13.** K3 allows "up to 2 correction attempts". Does that mean at most 3 model calls in total?
- **H14.** Is the "not found" reply a fixed text per language?

## Identity

Keycloak is an external system. It signs users in and issues tokens with their roles. Services read the roles from the token; no events flow between Identity and the other contexts.
