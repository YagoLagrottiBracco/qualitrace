package com.qualitrace.traceability.domain.production;

import com.qualitrace.traceability.domain.lot.LotCode;
import com.qualitrace.traceability.domain.shared.Author;
import com.qualitrace.traceability.domain.shared.DomainEvent;
import java.time.Instant;
import java.util.List;

/**
 * A production step consumed its input lots and produced its output lot. It stays inside
 * Traceability.
 */
public record ProductionStepRecorded(
    ProductionStepId stepId,
    List<Consumption> inputs,
    LotCode output,
    Author author,
    Instant occurredAt)
    implements DomainEvent {

  public ProductionStepRecorded {
    inputs = List.copyOf(inputs);
  }
}
