package com.qualitrace.traceability.domain.lot;

import java.math.BigDecimal;

/**
 * The part of a lot's quantity that production steps have not consumed yet. Unlike a {@link
 * Quantity}, it can reach zero (OQ-2).
 *
 * <p>Rules:
 *
 * <ul>
 *   <li>the amount is zero or greater, or {@link InvalidQuantityException} is thrown;
 *   <li>a consumption never exceeds the available amount (T4, {@link
 *       InsufficientAvailableQuantityException}) and is in the same unit (T2, {@link
 *       UnitMismatchException});
 *   <li>two available quantities with the same amount and unit are equal, however the amount is
 *       written.
 * </ul>
 *
 * <p>Hybrid mode: a compile-only skeleton for the owner to implement. The behaviors are in {@code
 * docs/domain/behaviors/traceability-lot.md}.
 */
@SuppressWarnings("DoNotCallSuggester") // Each method throws until the owner implements it.
public record AvailableQuantity(BigDecimal amount, UnitOfMeasure unit) {

  public AvailableQuantity {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** All of a quantity, before any consumption. */
  public static AvailableQuantity of(Quantity quantity) {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** What remains after a production step consumes a quantity. */
  public AvailableQuantity minus(Quantity consumption) {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** Whether nothing is left. */
  public boolean isZero() {
    throw new UnsupportedOperationException("Not implemented yet");
  }
}
