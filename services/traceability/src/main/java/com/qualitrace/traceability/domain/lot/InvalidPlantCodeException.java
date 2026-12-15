package com.qualitrace.traceability.domain.lot;

import com.qualitrace.traceability.domain.shared.DomainException;

/** A plant code breaks its format (OQ-4). */
public final class InvalidPlantCodeException extends DomainException {

  public InvalidPlantCodeException(String value) {
    super(
        "plant-code.invalid",
        "A plant code has 2 to 6 uppercase letters or digits, not '" + value + "'");
  }
}
