package com.qualitrace.traceability.domain.lot;

import com.qualitrace.traceability.domain.shared.DomainException;

/** A consumption asks for more than a lot has available (T4). */
public final class InsufficientAvailableQuantityException extends DomainException {

  public InsufficientAvailableQuantityException(AvailableQuantity available, Quantity requested) {
    super(
        "lot.insufficient-available-quantity",
        "Cannot consume "
            + requested.amount().toPlainString()
            + " "
            + requested.unit()
            + ": only "
            + available.amount().toPlainString()
            + " "
            + available.unit()
            + " available");
  }
}
