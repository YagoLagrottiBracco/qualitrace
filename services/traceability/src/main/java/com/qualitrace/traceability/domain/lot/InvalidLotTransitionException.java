package com.qualitrace.traceability.domain.lot;

import com.qualitrace.traceability.domain.shared.DomainException;

/** A command asks for a status change that the lot's lifecycle does not allow (OQ-1, T8). */
public final class InvalidLotTransitionException extends DomainException {

  public InvalidLotTransitionException(LotCode lot, LotStatus from, LotStatus to) {
    super("lot.invalid-transition", "Lot " + lot.value() + " cannot go from " + from + " to " + to);
  }
}
