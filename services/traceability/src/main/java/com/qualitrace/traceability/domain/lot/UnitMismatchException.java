package com.qualitrace.traceability.domain.lot;

import com.qualitrace.traceability.domain.shared.DomainException;

/** Two quantities in different units were combined (T2). */
public final class UnitMismatchException extends DomainException {

  public UnitMismatchException(UnitOfMeasure expected, UnitOfMeasure actual) {
    super("quantity.unit-mismatch", "Expected a quantity in " + expected + ", not in " + actual);
  }
}
