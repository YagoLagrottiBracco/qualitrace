package com.qualitrace.traceability.domain.lot;

import com.qualitrace.traceability.domain.shared.Author;
import com.qualitrace.traceability.domain.shared.Reason;
import java.time.Instant;

/** A lot was released for use. */
public record LotReleased(LotCode lotCode, Reason reason, Author author, Instant occurredAt)
    implements LotEvent {}
