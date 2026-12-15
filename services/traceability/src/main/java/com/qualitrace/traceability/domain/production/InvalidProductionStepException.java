package com.qualitrace.traceability.domain.production;

import com.qualitrace.traceability.domain.shared.DomainException;

/** A production step breaks its rules (T9, T10). */
public final class InvalidProductionStepException extends DomainException {

  public InvalidProductionStepException(String message) {
    super("production-step.invalid", message);
  }
}
