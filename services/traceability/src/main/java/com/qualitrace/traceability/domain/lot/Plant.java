package com.qualitrace.traceability.domain.lot;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * A manufacturing site. Its code opens the code of every lot made there, and its time zone gives
 * the date in that code (OQ-4).
 *
 * <p>Hybrid mode: {@link #localDateAt(Instant)} is a compile-only skeleton for the owner to
 * implement. The behaviors are in {@code docs/domain/behaviors/traceability-lot.md}.
 */
@SuppressWarnings("DoNotCallSuggester") // Each method throws until the owner implements it.
public record Plant(PlantCode code, ZoneId timeZone) {

  /** The plant's local date at an instant. */
  public LocalDate localDateAt(Instant instant) {
    throw new UnsupportedOperationException("Not implemented yet");
  }
}
