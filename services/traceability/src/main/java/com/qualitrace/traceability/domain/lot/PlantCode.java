package com.qualitrace.traceability.domain.lot;

/**
 * The short code of a plant, which opens the code of every lot made there (OQ-4).
 *
 * <p>Rules: 2 to 6 characters, each an uppercase letter from A to Z or a digit, or {@link
 * InvalidPlantCodeException} is thrown.
 *
 * <p>Hybrid mode: a compile-only skeleton for the owner to implement. The behaviors are in {@code
 * docs/domain/behaviors/traceability-lot.md}.
 */
public record PlantCode(String value) {

  public PlantCode {
    throw new UnsupportedOperationException("Not implemented yet");
  }
}
