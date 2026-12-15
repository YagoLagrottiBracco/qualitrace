package com.qualitrace.traceability.domain;

import com.qualitrace.traceability.domain.lot.AvailableQuantity;
import com.qualitrace.traceability.domain.lot.Quantity;
import com.qualitrace.traceability.domain.lot.UnitOfMeasure;
import java.math.BigDecimal;

/**
 * Example values for the tests. Each method builds a new value, so while a value object is not
 * implemented, only the tests that use it fail.
 */
public final class Examples {

  private Examples() {}

  /** A quantity, such as {@code quantity("12.5", KG)}. */
  public static Quantity quantity(String amount, UnitOfMeasure unit) {
    return new Quantity(new BigDecimal(amount), unit);
  }

  /** A quantity in kilograms. */
  public static Quantity kg(String amount) {
    return quantity(amount, UnitOfMeasure.KG);
  }

  /** A quantity in liters. */
  public static Quantity liters(String amount) {
    return quantity(amount, UnitOfMeasure.L);
  }

  /** A quantity in units. */
  public static Quantity units(String amount) {
    return quantity(amount, UnitOfMeasure.UN);
  }

  /** An available quantity, such as {@code available("70", KG)}. */
  public static AvailableQuantity available(String amount, UnitOfMeasure unit) {
    return new AvailableQuantity(new BigDecimal(amount), unit);
  }
}
