package com.qualitrace.traceability.domain.lot;

import com.qualitrace.traceability.domain.shared.Author;
import com.qualitrace.traceability.domain.shared.Reason;
import java.time.Instant;

/** One entry of a lot's audit trail: a status change with its reason, author and time (T7). */
public record StatusChange(
    LotStatus from, LotStatus to, Reason reason, Author author, Instant at) {}
