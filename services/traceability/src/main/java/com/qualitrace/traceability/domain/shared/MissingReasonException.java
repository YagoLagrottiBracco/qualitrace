package com.qualitrace.traceability.domain.shared;

/** A status change came without a reason (T3, T7). */
public final class MissingReasonException extends DomainException {

  public MissingReasonException() {
    super("reason.missing", "A reason is required");
  }
}
