package com.qualitrace.traceability.domain.lot;

/** The stage of a lot's lifecycle, which decides what can be done with the lot (OQ-1). */
public enum LotStatus {
  /** The first status of every new lot: it cannot be consumed until quality releases it. */
  PENDING_RELEASE,
  /** Fit for use: the only status in which a production step can consume the lot. */
  RELEASED,
  /** On hold, with a reason, until the lot is released or recalled. */
  QUARANTINED,
  /** Withdrawn together with its descendants. It is final. */
  RECALLED
}
