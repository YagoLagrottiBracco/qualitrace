package com.qualitrace.traceability.domain.shared;

/** A command came without an author, so its audit entry would not say who issued it (T7). */
public final class MissingAuthorException extends DomainException {

  public MissingAuthorException() {
    super("author.missing", "An author is required");
  }
}
