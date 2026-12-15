package com.qualitrace.traceability.domain.lot;

import com.qualitrace.traceability.domain.shared.DomainException;

/** An amount breaks the rules of a quantity (T2). */
public final class InvalidQuantityException extends DomainException {

  public InvalidQuantityException(String message) {
    super("quantity.invalid", message);
  }
}
