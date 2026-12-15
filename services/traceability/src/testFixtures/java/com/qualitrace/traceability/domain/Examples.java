package com.qualitrace.traceability.domain;

import com.qualitrace.traceability.domain.lot.AvailableQuantity;
import com.qualitrace.traceability.domain.lot.LotCode;
import com.qualitrace.traceability.domain.lot.Quantity;
import com.qualitrace.traceability.domain.lot.UnitOfMeasure;
import com.qualitrace.traceability.domain.shared.Author;
import com.qualitrace.traceability.domain.shared.Reason;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Example values for the tests. Each method builds a new value, so while a value object is not
 * implemented, only the tests that use it fail.
 */
public final class Examples {

  /** The time of the commands in the tests: the system clock never appears in a test (§6.3). */
  public static final Instant NOW = Instant.parse("2026-12-15T13:00:00Z");

  private Examples() {}

  /** The production operator of the demo realm. */
  public static Author operator() {
    return new Author("operator");
  }

  /** The quality inspector of the demo realm. */
  public static Author inspector() {
    return new Author("inspector");
  }

  /** The quality manager of the demo realm. */
  public static Author manager() {
    return new Author("manager");
  }

  /** A reason with the given text. */
  public static Reason reason(String text) {
    return new Reason(text);
  }

  /** Any reason, for tests where its text does not matter. */
  public static Reason aReason() {
    return reason("Routine check");
  }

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

  /** A lot code read from its text, such as {@code lotCode("SPO-20261215-0001")}. */
  public static LotCode lotCode(String text) {
    return LotCode.parse(text);
  }
}
