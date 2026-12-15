package com.qualitrace.traceability.domain.lot;

import java.math.BigDecimal;

/**
 * An amount greater than zero together with its unit of measure (T2).
 *
 * <p>Rules:
 *
 * <ul>
 *   <li>the amount is greater than zero;
 *   <li>a {@code UN} amount is a whole number, and a {@code KG} or {@code L} amount has at most
 *       three decimal places; trailing zeros do not count;
 *   <li>two quantities with the same amount and unit are equal, however the amount is written;
 *   <li>quantities in different units are never added.
 * </ul>
 *
 * <p>An invalid amount throws {@link InvalidQuantityException}, and mixed units throw {@link
 * UnitMismatchException}.
 *
 * <p>Hybrid mode: a compile-only skeleton for the owner to implement. The behaviors are in {@code
 * docs/domain/behaviors/traceability-lot.md}.
 */
@SuppressWarnings("DoNotCallSuggester") // Each method throws until the owner implements it.
public record Quantity(BigDecimal amount, UnitOfMeasure unit) {

  public Quantity {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** The sum of this quantity and another one in the same unit. */
  public Quantity plus(Quantity other) {
    throw new UnsupportedOperationException("Not implemented yet");
  }
}
