package com.qualitrace.traceability.domain.production;

import com.qualitrace.traceability.domain.lot.LotCode;
import com.qualitrace.traceability.domain.shared.Author;
import com.qualitrace.traceability.domain.shared.DomainEvent;
import java.time.Instant;
import java.util.List;

/**
 * An operation that consumes quantities of one or more input lots and produces a new output lot
 * (RF-T2).
 *
 * <p>Rules:
 *
 * <ul>
 *   <li>a step consumes at least one input lot and produces exactly one output lot (T10);
 *   <li>each input lot appears once;
 *   <li>the output lot is not one of the inputs, so the genealogy never has a cycle (T9);
 *   <li>the inputs may be in different units, and the output's quantity does not depend on them
 *       (T10).
 * </ul>
 *
 * <p>A step that breaks a rule throws {@link InvalidProductionStepException}. The step does not
 * change the lots: the use case consumes each input lot and creates the output lot in the same
 * transaction (amendment A9).
 *
 * <p>Hybrid mode: a compile-only skeleton for the owner to implement. The owner may change any
 * signature, as long as the behaviors in {@code
 * docs/domain/behaviors/traceability-production-step.md} still hold.
 */
@SuppressWarnings("DoNotCallSuggester") // Each method throws until the owner implements it.
public final class ProductionStep {

  private ProductionStep() {}

  /** Records a production step. Records {@link ProductionStepRecorded}. */
  public static ProductionStep record(
      ProductionStepId id, List<Consumption> inputs, LotCode output, Author author, Instant at) {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** The step's identity. */
  public ProductionStepId id() {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** What the step consumed, in the order given. Callers cannot change it. */
  public List<Consumption> inputs() {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** The lot that the step produced. */
  public LotCode output() {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** Who recorded the step. */
  public Author recordedBy() {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** When the step was recorded. */
  public Instant recordedAt() {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** Hands over the events recorded since the last call, oldest first, and forgets them. */
  public List<DomainEvent> pullEvents() {
    throw new UnsupportedOperationException("Not implemented yet");
  }
}
