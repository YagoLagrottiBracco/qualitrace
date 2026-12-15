package com.qualitrace.traceability.domain.lot;

import com.qualitrace.traceability.domain.shared.Author;
import java.time.Instant;

/** A new lot exists, pending release, with its whole quantity available. */
public record LotCreated(LotCode lotCode, Quantity quantity, Author author, Instant occurredAt)
    implements LotEvent {}
