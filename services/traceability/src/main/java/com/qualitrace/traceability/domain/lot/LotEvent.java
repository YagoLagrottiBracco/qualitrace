package com.qualitrace.traceability.domain.lot;

import com.qualitrace.traceability.domain.shared.DomainEvent;

/** An event of the lot aggregate. */
public sealed interface LotEvent extends DomainEvent
    permits LotCreated, LotReleased, LotQuarantined, LotRecalled, LotConsumed {

  /** The lot the event is about. */
  LotCode lotCode();
}
