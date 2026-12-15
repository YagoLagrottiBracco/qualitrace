package com.qualitrace.traceability.domain.lot;

import com.qualitrace.traceability.domain.shared.Author;
import com.qualitrace.traceability.domain.shared.Reason;
import java.time.Instant;

/** A lot was recalled, on its own or as a descendant of a recalled lot (T5). */
public record LotRecalled(LotCode lotCode, Reason reason, Author author, Instant occurredAt)
    implements LotEvent {}
