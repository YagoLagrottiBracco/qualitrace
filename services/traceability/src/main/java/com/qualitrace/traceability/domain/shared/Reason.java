package com.qualitrace.traceability.domain.shared;

/**
 * Text that explains why a lot changes status; for a release it is also called a justification (T3,
 * T7).
 *
 * <p>Rules: a reason is required, so missing or blank text throws {@link MissingReasonException}.
 *
 * <p>Hybrid mode: a compile-only skeleton for the owner to implement. The behaviors are in {@code
 * docs/domain/behaviors/traceability-lot.md}.
 */
public record Reason(String text) {

  public Reason {
    throw new UnsupportedOperationException("Not implemented yet");
  }
}
