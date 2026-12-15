package com.qualitrace.traceability.domain.lot;

import java.time.LocalDate;

/**
 * The unique, immutable identifier of a lot, written {@code PLANT-YYYYMMDD-SEQ4}, for example
 * {@code SPO-20261215-0001} (T1, OQ-4).
 *
 * <p>Rules:
 *
 * <ul>
 *   <li>the sequence counts the lots of a plant and day from 1; below 1 throws {@link
 *       InvalidLotCodeException}, and above 9999 throws {@link DailyLotLimitReachedException};
 *   <li>{@link #parse(String)} reads only text in the format, with a date that exists and a
 *       sequence from 0001, or throws {@link InvalidLotCodeException}.
 * </ul>
 *
 * <p>The persistence adapter keeps codes unique; the sequence comes from a counter per plant and
 * day.
 *
 * <p>Hybrid mode: a compile-only skeleton for the owner to implement. The behaviors are in {@code
 * docs/domain/behaviors/traceability-lot.md}.
 */
@SuppressWarnings("DoNotCallSuggester") // Each method throws until the owner implements it.
public record LotCode(PlantCode plant, LocalDate date, int sequence) {

  public LotCode {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** Reads a lot code from its text, such as {@code SPO-20261215-0001}. */
  public static LotCode parse(String text) {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** The code as text, such as {@code SPO-20261215-0001}. */
  public String value() {
    throw new UnsupportedOperationException("Not implemented yet");
  }
}
