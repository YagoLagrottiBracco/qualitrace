package com.qualitrace.traceability.domain.lot;

import com.qualitrace.traceability.domain.shared.DomainException;

/** A lot code breaks its format (T1). */
public final class InvalidLotCodeException extends DomainException {

  public InvalidLotCodeException(String message) {
    super("lot-code.invalid", message);
  }
}
