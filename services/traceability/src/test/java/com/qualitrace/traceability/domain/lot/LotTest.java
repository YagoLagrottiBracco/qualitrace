package com.qualitrace.traceability.domain.lot;

import static com.qualitrace.traceability.domain.Examples.NOW;
import static com.qualitrace.traceability.domain.Examples.aReason;
import static com.qualitrace.traceability.domain.Examples.available;
import static com.qualitrace.traceability.domain.Examples.inspector;
import static com.qualitrace.traceability.domain.Examples.kg;
import static com.qualitrace.traceability.domain.Examples.liters;
import static com.qualitrace.traceability.domain.Examples.lotCode;
import static com.qualitrace.traceability.domain.Examples.manager;
import static com.qualitrace.traceability.domain.Examples.operator;
import static com.qualitrace.traceability.domain.Examples.reason;
import static com.qualitrace.traceability.domain.lot.LotBuilder.aLot;
import static com.qualitrace.traceability.domain.lot.LotStatus.PENDING_RELEASE;
import static com.qualitrace.traceability.domain.lot.LotStatus.QUARANTINED;
import static com.qualitrace.traceability.domain.lot.LotStatus.RECALLED;
import static com.qualitrace.traceability.domain.lot.LotStatus.RELEASED;
import static com.qualitrace.traceability.domain.lot.UnitOfMeasure.KG;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Behaviors: docs/domain/behaviors/traceability-lot.md, "Lot" (T3 to T8, OQ-1, OQ-2). */
class LotTest {

  @Nested
  class Creation {

    @Test
    void should_start_pending_release() {
      Lot lot = Lot.create(lotCode("SPO-20261215-0001"), kg("100"), operator(), NOW);

      assertThat(lot.status()).isEqualTo(PENDING_RELEASE);
    }

    @Test
    void should_keep_its_code_and_quantity() {
      Lot lot = Lot.create(lotCode("SPO-20261215-0007"), liters("25.5"), operator(), NOW);

      assertThat(lot.code()).isEqualTo(lotCode("SPO-20261215-0007"));
      assertThat(lot.quantity()).isEqualTo(liters("25.5"));
    }

    @Test
    void should_make_the_whole_quantity_available() {
      Lot lot = Lot.create(lotCode("SPO-20261215-0001"), kg("100"), operator(), NOW);

      assertThat(lot.availableQuantity()).isEqualTo(available("100", KG));
    }

    @Test
    void should_record_who_created_it_and_when() {
      Lot lot = Lot.create(lotCode("SPO-20261215-0001"), kg("100"), operator(), NOW);

      assertThat(lot.createdBy()).isEqualTo(operator());
      assertThat(lot.createdAt()).isEqualTo(NOW);
    }

    @Test
    void should_start_with_an_empty_history() {
      Lot lot = Lot.create(lotCode("SPO-20261215-0001"), kg("100"), operator(), NOW);

      assertThat(lot.history()).isEmpty();
    }

    @Test
    void should_record_a_lot_created_event() {
      Lot lot = Lot.create(lotCode("SPO-20261215-0001"), kg("100"), operator(), NOW);

      assertThat(lot.pullEvents())
          .containsExactly(
              new LotCreated(lotCode("SPO-20261215-0001"), kg("100"), operator(), NOW));
    }
  }

  @Nested
  class Release {

    @Test
    void should_release_a_lot_pending_release() {
      Lot lot = aLot().pendingRelease().build();

      lot.release(reason("Supplier certificate checked"), manager(), NOW);

      assertThat(lot.status()).isEqualTo(RELEASED);
    }

    @Test
    void should_release_a_quarantined_lot() {
      Lot lot = aLot().quarantined().build();

      lot.release(reason("Laboratory results within limits"), manager(), NOW);

      assertThat(lot.status()).isEqualTo(RELEASED);
    }

    @Test
    void should_reject_releasing_a_released_lot() {
      Lot lot = aLot().released().build();

      assertThatThrownBy(() -> lot.release(aReason(), manager(), NOW))
          .isInstanceOf(InvalidLotTransitionException.class);
    }

    @Test
    void should_reject_releasing_a_recalled_lot() {
      Lot lot = aLot().recalled().build();

      assertThatThrownBy(() -> lot.release(aReason(), manager(), NOW))
          .isInstanceOf(InvalidLotTransitionException.class);
    }

    @Test
    void should_record_a_lot_released_event() {
      Lot lot = aLot().withCode("SPO-20261215-0003").quarantined().build();

      lot.release(reason("Laboratory results within limits"), manager(), NOW);

      assertThat(lot.pullEvents())
          .containsExactly(
              new LotReleased(
                  lotCode("SPO-20261215-0003"),
                  reason("Laboratory results within limits"),
                  manager(),
                  NOW));
    }
  }

  @Nested
  class Quarantine {

    @Test
    void should_quarantine_a_lot_pending_release() {
      Lot lot = aLot().pendingRelease().build();

      lot.quarantine(reason("Damaged packaging"), inspector(), NOW);

      assertThat(lot.status()).isEqualTo(QUARANTINED);
    }

    @Test
    void should_quarantine_a_released_lot() {
      Lot lot = aLot().released().build();

      lot.quarantine(reason("Customer complaint"), inspector(), NOW);

      assertThat(lot.status()).isEqualTo(QUARANTINED);
    }

    @Test
    void should_reject_quarantining_a_quarantined_lot() {
      Lot lot = aLot().quarantined().build();

      assertThatThrownBy(() -> lot.quarantine(aReason(), inspector(), NOW))
          .isInstanceOf(InvalidLotTransitionException.class);
    }

    @Test
    void should_reject_quarantining_a_recalled_lot() {
      Lot lot = aLot().recalled().build();

      assertThatThrownBy(() -> lot.quarantine(aReason(), inspector(), NOW))
          .isInstanceOf(InvalidLotTransitionException.class);
    }

    @Test
    void should_record_a_lot_quarantined_event() {
      Lot lot = aLot().withCode("SPO-20261215-0004").released().build();

      lot.quarantine(reason("Customer complaint"), inspector(), NOW);

      assertThat(lot.pullEvents())
          .containsExactly(
              new LotQuarantined(
                  lotCode("SPO-20261215-0004"), reason("Customer complaint"), inspector(), NOW));
    }
  }

  @Nested
  class Recall {

    @ParameterizedTest
    @EnumSource(names = {"PENDING_RELEASE", "RELEASED", "QUARANTINED"})
    void should_recall_a_lot_that_is_not_recalled_yet(LotStatus status) {
      Lot lot = aLot().withStatus(status).build();

      lot.recall(reason("Salmonella found in the raw material"), manager(), NOW);

      assertThat(lot.status()).isEqualTo(RECALLED);
    }

    @Test
    void should_reject_recalling_a_recalled_lot() {
      Lot lot = aLot().recalled().build();

      assertThatThrownBy(() -> lot.recall(aReason(), manager(), NOW))
          .isInstanceOf(InvalidLotTransitionException.class);
    }

    @Test
    void should_record_a_lot_recalled_event() {
      Lot lot = aLot().withCode("SPO-20261215-0005").released().build();

      lot.recall(reason("Salmonella found in the raw material"), manager(), NOW);

      assertThat(lot.pullEvents())
          .containsExactly(
              new LotRecalled(
                  lotCode("SPO-20261215-0005"),
                  reason("Salmonella found in the raw material"),
                  manager(),
                  NOW));
    }
  }

  @Nested
  class Consumption {

    @Test
    void should_lower_the_available_quantity() {
      Lot lot = aLot().withQuantity("100", KG).released().build();

      lot.consume(kg("30"), NOW);

      assertThat(lot.availableQuantity()).isEqualTo(available("70", KG));
    }

    @Test
    void should_keep_its_quantity() {
      Lot lot = aLot().withQuantity("100", KG).released().build();

      lot.consume(kg("30"), NOW);

      assertThat(lot.quantity()).isEqualTo(kg("100"));
    }

    @Test
    void should_allow_consuming_everything_that_is_available() {
      Lot lot = aLot().withQuantity("100", KG).withAvailable("40").released().build();

      lot.consume(kg("40"), NOW);

      assertThat(lot.availableQuantity().isZero()).isTrue();
    }

    @Test
    void should_reject_consuming_more_than_is_available() {
      Lot lot = aLot().withQuantity("100", KG).withAvailable("40").released().build();

      assertThatThrownBy(() -> lot.consume(kg("40.001"), NOW))
          .isInstanceOf(InsufficientAvailableQuantityException.class);
    }

    @Test
    void should_reject_consuming_in_another_unit() {
      Lot lot = aLot().withQuantity("100", KG).released().build();

      assertThatThrownBy(() -> lot.consume(liters("1"), NOW))
          .isInstanceOf(UnitMismatchException.class);
    }

    @ParameterizedTest
    @EnumSource(names = {"PENDING_RELEASE", "QUARANTINED", "RECALLED"})
    void should_reject_consuming_a_lot_that_is_not_released(LotStatus status) {
      Lot lot = aLot().withStatus(status).build();

      assertThatThrownBy(() -> lot.consume(kg("1"), NOW))
          .isInstanceOf(LotNotReleasedException.class);
    }

    @Test
    void should_keep_its_status_and_history() {
      Lot lot = aLot().released().build();

      lot.consume(kg("30"), NOW);

      assertThat(lot.status()).isEqualTo(RELEASED);
      assertThat(lot.history()).isEmpty();
    }

    @Test
    void should_record_a_lot_consumed_event() {
      Lot lot = aLot().withCode("SPO-20261215-0006").withQuantity("100", KG).released().build();

      lot.consume(kg("30"), NOW);

      assertThat(lot.pullEvents())
          .containsExactly(
              new LotConsumed(lotCode("SPO-20261215-0006"), kg("30"), available("70", KG), NOW));
    }

    @Test
    void should_leave_the_lot_unchanged_when_a_consumption_is_rejected() {
      Lot lot = aLot().withQuantity("100", KG).withAvailable("40").released().build();

      assertThatThrownBy(() -> lot.consume(kg("50"), NOW))
          .isInstanceOf(InsufficientAvailableQuantityException.class);

      assertThat(lot.availableQuantity()).isEqualTo(available("40", KG));
      assertThat(lot.pullEvents()).isEmpty();
    }
  }

  @Nested
  class AuditTrail {

    @Test
    void should_record_each_status_change_with_its_reason_author_and_time() {
      Lot lot = aLot().pendingRelease().build();
      Instant later = NOW.plus(Duration.ofHours(2));

      lot.release(reason("Supplier certificate checked"), manager(), NOW);
      lot.quarantine(reason("Customer complaint"), inspector(), later);

      assertThat(lot.history())
          .containsExactly(
              new StatusChange(
                  PENDING_RELEASE,
                  RELEASED,
                  reason("Supplier certificate checked"),
                  manager(),
                  NOW),
              new StatusChange(
                  RELEASED, QUARANTINED, reason("Customer complaint"), inspector(), later));
    }

    @Test
    void should_leave_the_lot_unchanged_when_a_status_change_is_rejected() {
      Lot lot = aLot().recalled().build();

      assertThatThrownBy(() -> lot.recall(aReason(), manager(), NOW))
          .isInstanceOf(InvalidLotTransitionException.class);

      assertThat(lot.status()).isEqualTo(RECALLED);
      assertThat(lot.history()).isEmpty();
      assertThat(lot.pullEvents()).isEmpty();
    }

    @Test
    void should_not_let_callers_change_the_history() {
      Lot lot = aLot().pendingRelease().build();
      lot.release(aReason(), manager(), NOW);
      List<StatusChange> history = lot.history();
      StatusChange forged = new StatusChange(RELEASED, RECALLED, aReason(), operator(), NOW);

      assertThatThrownBy(() -> history.add(forged))
          .isInstanceOf(UnsupportedOperationException.class);
    }
  }

  @Nested
  class Restoring {

    @Test
    void should_restore_a_stored_lot_as_it_was() {
      Instant createdAt = NOW.minus(Duration.ofDays(3));
      List<StatusChange> history =
          List.of(
              new StatusChange(PENDING_RELEASE, RELEASED, aReason(), manager(), createdAt),
              new StatusChange(RELEASED, QUARANTINED, aReason(), inspector(), NOW));

      Lot lot =
          Lot.restore(
              lotCode("SPO-20261212-0042"),
              kg("100"),
              available("60", KG),
              QUARANTINED,
              operator(),
              createdAt,
              history);

      assertThat(lot.code()).isEqualTo(lotCode("SPO-20261212-0042"));
      assertThat(lot.quantity()).isEqualTo(kg("100"));
      assertThat(lot.availableQuantity()).isEqualTo(available("60", KG));
      assertThat(lot.status()).isEqualTo(QUARANTINED);
      assertThat(lot.createdBy()).isEqualTo(operator());
      assertThat(lot.createdAt()).isEqualTo(createdAt);
      assertThat(lot.history()).isEqualTo(history);
    }

    @Test
    void should_not_record_events_when_restored() {
      Lot lot = aLot().released().build();

      assertThat(lot.pullEvents()).isEmpty();
    }
  }

  @Nested
  class Events {

    @Test
    void should_hand_over_its_events_only_once() {
      Lot lot = Lot.create(lotCode("SPO-20261215-0001"), kg("100"), operator(), NOW);

      assertThat(lot.pullEvents()).hasSize(1);
      assertThat(lot.pullEvents()).isEmpty();
    }

    @Test
    void should_hand_over_its_events_in_order() {
      Lot lot = Lot.create(lotCode("SPO-20261215-0001"), kg("100"), operator(), NOW);
      lot.release(aReason(), manager(), NOW);
      lot.consume(kg("10"), NOW);

      assertThat(lot.pullEvents())
          .extracting(LotEvent::getClass)
          .containsExactly(LotCreated.class, LotReleased.class, LotConsumed.class);
    }
  }
}
