package com.qualitrace.traceability.domain.production;

import com.qualitrace.traceability.domain.lot.LotCode;
import com.qualitrace.traceability.domain.lot.Quantity;

/** The quantity of an input lot that a production step uses. */
public record Consumption(LotCode lotCode, Quantity quantity) {}
