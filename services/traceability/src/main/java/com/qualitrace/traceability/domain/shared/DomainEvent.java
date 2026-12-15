package com.qualitrace.traceability.domain.shared;

import java.time.Instant;

/** A fact recorded by an aggregate and named in the past tense, such as {@code LotQuarantined}. */
public interface DomainEvent {

  /** When the fact happened, according to the injected clock. */
  Instant occurredAt();
}
