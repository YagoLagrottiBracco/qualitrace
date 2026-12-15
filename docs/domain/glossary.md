# Glossary

This is the ubiquitous language of QualiTrace. Code uses each term exactly as written here. The Portuguese synonym in parentheses is the word people use on the plant floor. A new term that shows up in code or in conversation is added here first.

Every entry follows the format `- **Term** (Português): definition.`, and each definition fits on one line. `task docs:check` checks the format, the minimum of 30 entries and the mandatory terms of the [master prompt](../spec/master-prompt.pt-BR.md#23-linguagem-ubíqua).

## Traceability

- **Plant** (Planta): A manufacturing site; its short code opens the code of every lot produced there.
- **Lot** (Lote): An identified quantity of material, produced or received together, that is tracked as one unit until it is consumed or recalled.
- **Lot Code** (Código do lote): The unique, immutable identifier of a lot, in the format `{PLANT}-{YYYYMMDD}-{SEQ4}`, for example `SPO-20261214-0001`.
- **Raw Material** (Matéria-prima): Material received from outside the plant; it enters the system as a lot without ancestors.
- **Quantity** (Quantidade): An amount greater than zero together with its unit of measure; quantities in different units are never added or subtracted.
- **Unit of Measure** (Unidade de medida): The unit of a quantity: `KG` (kilogram), `L` (liter) or `UN` (unit, each).
- **Lot Status** (Situação do lote): The stage of a lot's lifecycle, `PENDING_RELEASE`, `RELEASED`, `QUARANTINED` or `RECALLED`, which decides what can be done with the lot.
- **Available Quantity** (Saldo disponível): The part of a lot's quantity that production steps have not consumed yet.
- **Production Step** (Etapa de produção): An operation that consumes quantities of one or more input lots and produces a new output lot.
- **Consumption** (Consumo): The quantity of an input lot used by a production step; it never exceeds the lot's available quantity.
- **Input Lot** (Lote de entrada): A lot consumed by a production step.
- **Output Lot** (Lote de saída): The new lot produced by a production step.
- **Genealogy** (Genealogia): The links that production steps create between lots, showing which lots each lot came from and which lots it went into.
- **Ancestor** (Ancestral): A lot from which a given lot was made, directly or through intermediate production steps.
- **Descendant** (Descendente): A lot made from a given lot, directly or through intermediate production steps.
- **Genealogy Depth** (Profundidade da genealogia): How many production steps a genealogy query follows from the starting lot; 5 by default.
- **Pending Release** (Aguardando liberação): The first status of every new lot; the lot cannot be consumed until quality releases it.
- **Quarantine** (Quarentena): A hold placed on a lot, with a reason, that blocks its consumption until the lot is released or recalled.
- **Release** (Liberação): The decision, with a written reason, that a lot is fit for use.
- **Positive Release** (Liberação positiva): The rule that a lot is used only after quality releases it, never by default.
- **Recall** (Recall): The withdrawal of a lot and all its descendants; each affected lot becomes recalled and is announced by its own event.

## Quality

- **Inspection Template** (Modelo de inspeção): A reusable checklist that defines the items to inspect and their acceptance criteria.
- **Inspection Item** (Item de inspeção): One check in a template, with an item type, acceptance criteria and the mandatory and critical flags.
- **Item Type** (Tipo de item): How an item is answered: `YES_NO` (sim/não), `NUMERIC` (numérico, with minimum and maximum limits) or `TEXT` (texto).
- **Acceptance Criteria** (Critério de aceitação): The rule that decides whether an answer passes: the expected yes/no answer or the numeric limits.
- **Mandatory Item** (Item obrigatório): An item that must be answered before the inspection can be completed.
- **Critical Item** (Item crítico): An item whose failure opens a nonconformity automatically.
- **Inspection** (Inspeção): The execution of a template on one lot, recording one answer per item.
- **Answer** (Resposta): The value recorded for an item during an inspection; it passes or fails against the item's acceptance criteria.
- **Failed Item** (Item reprovado): An inspection item whose answer does not meet its acceptance criteria.
- **Nonconformity** (Não conformidade): A recorded failure to meet a requirement, handled through analysis and corrective actions until it is closed.
- **Nonconformity Status** (Situação da NC): The stage of a nonconformity: `OPEN`, `UNDER_ANALYSIS`, `ACTION_PLANNED`, `IN_VERIFICATION`, `CLOSED` or `REOPENED`.
- **Severity** (Severidade): How serious a nonconformity is: `MINOR` (menor), `MAJOR` (maior) or `CRITICAL` (crítica).
- **Root Cause Analysis** (Análise de causa raiz): The investigation of why a nonconformity happened, carried out while it is under analysis.
- **Corrective Action / CAPA** (Ação corretiva): An action, with an owner and a due date, that removes the cause of a nonconformity; CAPA stands for corrective and preventive action.
- **Action Owner** (Responsável): The person accountable for completing a corrective action.
- **Due Date** (Prazo): The date by which a corrective action must be completed.
- **Overdue Corrective Action** (CAPA vencida): A corrective action still open after its due date.
- **Effectiveness Check** (Verificação de eficácia): The check that the corrective actions solved the problem, dated no earlier than the completion of the last action.
- **Lot Snapshot** (Retrato do lote): Quality's read-only copy of the lot data it needs, kept current by Traceability events.
- **Quality Dashboard** (Painel da qualidade): A read model with open nonconformities by severity, overdue corrective actions and failed inspections in a period.
- **Classification Suggestion** (Sugestão de classificação): The category, severity and short rationale that the assistant proposes for a nonconformity; people decide whether to use it.

## Knowledge

- **SOP** (Procedimento operacional padrão): A standard operating procedure: a versioned document that describes how a task must be done.
- **Document Version** (Versão do documento): The mandatory version label of an SOP; every citation includes it.
- **Ingestion** (Ingestão): Turning an SOP file into searchable chunks through text extraction, chunking, embedding and storage.
- **Chunk** (Trecho): A section-aligned piece of an SOP, with a configurable overlap, that is embedded and retrieved on its own.
- **Embedding** (Vetor de embedding): A vector that represents the meaning of a text, used to compare a question with chunks.
- **Similarity Score** (Pontuação de similaridade): How close a chunk is to a question, computed from their embeddings.
- **Similarity Threshold** (Limiar de similaridade): The configured minimum similarity score a chunk needs to support an answer.
- **Citation** (Citação): The reference attached to an answer: document, version, excerpt and similarity score.
- **Not Found Answer** (Resposta "não encontrado"): The fixed reply given when no chunk reaches the similarity threshold; no generated text is added.
- **Taxonomy** (Taxonomia): The closed list of at least eight nonconformity categories, defined in the Knowledge domain.
- **Nonconformity Category** (Categoria de NC): One entry of the taxonomy, used to classify a nonconformity.
- **Golden Set** (Conjunto de referência): Questions paired with the documents expected to answer them, used to evaluate retrieval and citations.
- **Evaluation** (Avaliação): A repeatable run over the golden set that reports recall@k and the share of answers with valid citations.

## Shared language

- **Reason** (Motivo / Justificativa): Non-empty text explaining why a lot or a nonconformity changes status; for a release it is also called a justification.
- **Author** (Autor): The user who gives a command, known by the username in their token; lots, status changes and production steps record it.
- **Audit Trail** (Trilha de auditoria): The record of every status change of lots and nonconformities, with author, timestamp and reason.
- **Status Change** (Mudança de situação): One entry of the audit trail: the status before and after, with the reason, the author and the timestamp.
- **Domain Event** (Evento de domínio): A fact recorded by an aggregate and named in the past tense, such as `LotQuarantined`.
- **Integration Event** (Evento de integração): A domain event published to other services, with a versioned schema and routing key.
- **Role** (Papel): A set of permissions given to a user: `PRODUCTION_OPERATOR`, `QUALITY_INSPECTOR`, `QUALITY_MANAGER`, `AUDITOR` or `ADMIN`.
