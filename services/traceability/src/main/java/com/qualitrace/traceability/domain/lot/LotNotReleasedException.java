package com.qualitrace.traceability.domain.lot;

import com.qualitrace.traceability.domain.shared.DomainException;

/** A production step tried to consume a lot that is not released (OQ-1, T3, T8). */
public final class LotNotReleasedException extends DomainException {

  public LotNotReleasedException(LotCode lot, LotStatus status) {
    super(
        "lot.not-released",
        "Lot " + lot.value() + " is " + status + ": only a released lot can be consumed");
  }
}
