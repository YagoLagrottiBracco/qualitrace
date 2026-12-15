package com.qualitrace.traceability.domain.lot;

import static com.qualitrace.traceability.domain.Examples.NOW;
import static com.qualitrace.traceability.domain.Examples.available;
import static com.qualitrace.traceability.domain.Examples.lotCode;
import static com.qualitrace.traceability.domain.Examples.operator;
import static com.qualitrace.traceability.domain.Examples.quantity;

import java.time.Duration;
import java.util.List;

/**
 * Builds a lot in a given state, such as {@code aLot().quarantined().build()}. By default the lot
 * is {@code SPO-20261215-0001}, with 100 KG, all available, pending release.
 *
 * <p>It restores the lot with {@link Lot#restore}, so a test of one command does not depend on the
 * others, and the lot starts with no events and an empty history.
 */
public final class LotBuilder {

  private String code = "SPO-20261215-0001";
  private String amount = "100";
  private UnitOfMeasure unit = UnitOfMeasure.KG;
  // Null until withAvailable is called: then the whole quantity is available.
  private String availableAmount;
  private LotStatus status = LotStatus.PENDING_RELEASE;

  private LotBuilder() {}

  /** A lot with the default values. */
  public static LotBuilder aLot() {
    return new LotBuilder();
  }

  /** Sets the lot code, such as {@code "SPO-20261215-0002"}. */
  public LotBuilder withCode(String code) {
    this.code = code;
    return this;
  }

  /** Sets the quantity, all of it available unless {@link #withAvailable} says otherwise. */
  public LotBuilder withQuantity(String amount, UnitOfMeasure unit) {
    this.amount = amount;
    this.unit = unit;
    return this;
  }

  /** Sets the available amount, in the lot's unit. */
  public LotBuilder withAvailable(String amount) {
    this.availableAmount = amount;
    return this;
  }

  /** Sets the status. */
  public LotBuilder withStatus(LotStatus status) {
    this.status = status;
    return this;
  }

  /** A lot pending release, the status of a new lot. */
  public LotBuilder pendingRelease() {
    return withStatus(LotStatus.PENDING_RELEASE);
  }

  /** A released lot. */
  public LotBuilder released() {
    return withStatus(LotStatus.RELEASED);
  }

  /** A quarantined lot. */
  public LotBuilder quarantined() {
    return withStatus(LotStatus.QUARANTINED);
  }

  /** A recalled lot. */
  public LotBuilder recalled() {
    return withStatus(LotStatus.RECALLED);
  }

  /** Restores the lot. */
  public Lot build() {
    return Lot.restore(
        lotCode(code),
        quantity(amount, unit),
        available(availableAmount == null ? amount : availableAmount, unit),
        status,
        operator(),
        NOW.minus(Duration.ofDays(1)),
        List.of());
  }
}
