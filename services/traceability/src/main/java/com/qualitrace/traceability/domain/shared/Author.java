package com.qualitrace.traceability.domain.shared;

/**
 * Who issued a command: the username of the signed-in user, kept in the audit trail (T7).
 *
 * <p>Rules: a username is required, so a missing or blank one throws {@link
 * MissingAuthorException}.
 *
 * <p>Hybrid mode: a compile-only skeleton for the owner to implement. The behaviors are in {@code
 * docs/domain/behaviors/traceability-lot.md}.
 */
public record Author(String username) {

  public Author {
    throw new UnsupportedOperationException("Not implemented yet");
  }
}
