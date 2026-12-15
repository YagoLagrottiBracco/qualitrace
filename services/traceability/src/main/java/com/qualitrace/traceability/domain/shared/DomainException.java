package com.qualitrace.traceability.domain.shared;

/**
 * Base type of the exceptions that business rules throw. The web adapter turns each one into a
 * problem detail, with {@link #code()} as its stable error code (ADR-0001).
 */
public abstract class DomainException extends RuntimeException {

  private final String code;

  protected DomainException(String code, String message) {
    super(message);
    this.code = code;
  }

  /** The stable identifier of the broken rule, such as {@code lot.not-released}. */
  public String code() {
    return code;
  }
}
