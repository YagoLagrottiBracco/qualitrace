package com.qualitrace.traceability.domain.lot;

import com.qualitrace.traceability.domain.shared.Author;
import com.qualitrace.traceability.domain.shared.Reason;
import java.time.Instant;
import java.util.List;

/**
 * An identified quantity of material, produced or received together, tracked as one unit until it
 * is consumed or recalled.
 *
 * <p>Rules:
 *
 * <ul>
 *   <li>a new lot is {@code PENDING_RELEASE}, with its whole quantity available (OQ-1, OQ-2);
 *   <li>{@code release} starts from {@code PENDING_RELEASE} or {@code QUARANTINED}; {@code
 *       quarantine} from {@code PENDING_RELEASE} or {@code RELEASED}; {@code recall} from any
 *       status except {@code RECALLED}, which is final (T3, T8). Any other change throws {@link
 *       InvalidLotTransitionException};
 *   <li>only a released lot can be consumed ({@link LotNotReleasedException}), never beyond its
 *       available quantity (T4) nor in another unit (T2). Its quantity never changes (T6);
 *   <li>each status change adds an entry with its reason, author and time to the history (T7);
 *   <li>each change records an event, and a rejected command changes nothing.
 * </ul>
 *
 * <p>Hybrid mode: a compile-only skeleton for the owner to implement. The owner may change any
 * signature, as long as the behaviors in {@code docs/domain/behaviors/traceability-lot.md} still
 * hold.
 */
@SuppressWarnings("DoNotCallSuggester") // Each method throws until the owner implements it.
public final class Lot {

  private Lot() {}

  /**
   * Creates a lot pending release, with its whole quantity available. Records {@link LotCreated}.
   */
  public static Lot create(LotCode code, Quantity quantity, Author author, Instant at) {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** Rebuilds a stored lot, without recording events. The persistence adapter uses it. */
  public static Lot restore(
      LotCode code,
      Quantity quantity,
      AvailableQuantity availableQuantity,
      LotStatus status,
      Author createdBy,
      Instant createdAt,
      List<StatusChange> history) {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** The lot's code, its identity. */
  public LotCode code() {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** The quantity produced or received. It never changes (T6). */
  public Quantity quantity() {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** What production steps have not consumed yet. */
  public AvailableQuantity availableQuantity() {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** The lot's current status. */
  public LotStatus status() {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** Who created the lot. */
  public Author createdBy() {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** When the lot was created. */
  public Instant createdAt() {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** The audit trail of status changes, oldest first. Callers cannot change it. */
  public List<StatusChange> history() {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** Releases the lot for use. Records {@link LotReleased}. */
  public void release(Reason reason, Author author, Instant at) {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** Puts the lot on hold. Records {@link LotQuarantined}. */
  public void quarantine(Reason reason, Author author, Instant at) {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** Withdraws the lot. Records {@link LotRecalled}. */
  public void recall(Reason reason, Author author, Instant at) {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** Uses part of the available quantity in a production step. Records {@link LotConsumed}. */
  public void consume(Quantity quantity, Instant at) {
    throw new UnsupportedOperationException("Not implemented yet");
  }

  /** Hands over the events recorded since the last call, oldest first, and forgets them. */
  public List<LotEvent> pullEvents() {
    throw new UnsupportedOperationException("Not implemented yet");
  }
}
