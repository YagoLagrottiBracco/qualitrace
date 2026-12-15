package com.qualitrace.traceability.domain.lot;

import java.time.Instant;

/** A production step consumed part of a lot. It stays inside Traceability. */
public record LotConsumed(
    LotCode lotCode, Quantity consumed, AvailableQuantity available, Instant occurredAt)
    implements LotEvent {}
