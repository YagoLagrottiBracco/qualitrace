package com.qualitrace.traceability.domain.lot;

import com.qualitrace.traceability.domain.shared.DomainException;
import java.time.LocalDate;

/**
 * A plant already has 9999 lots on a day, the most that a four-digit sequence can number (OQ-4).
 */
public final class DailyLotLimitReachedException extends DomainException {

  public DailyLotLimitReachedException(PlantCode plant, LocalDate date) {
    super(
        "lot-code.daily-limit-reached",
        "Plant " + plant.value() + " reached its limit of 9999 lots on " + date);
  }
}
