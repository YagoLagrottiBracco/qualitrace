package com.qualitrace.traceability.domain.production;

import static com.qualitrace.traceability.domain.Examples.NOW;
import static com.qualitrace.traceability.domain.Examples.kg;
import static com.qualitrace.traceability.domain.Examples.liters;
import static com.qualitrace.traceability.domain.Examples.lotCode;
import static com.qualitrace.traceability.domain.Examples.operator;
import static com.qualitrace.traceability.domain.Examples.units;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.qualitrace.traceability.domain.lot.LotCode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Behaviors: docs/domain/behaviors/traceability-production-step.md (T9, T10). */
class ProductionStepTest {

  private static final ProductionStepId STEP =
      new ProductionStepId(UUID.fromString("0e6f2c1a-7b3d-4f5e-9a8c-1d2e3f4a5b6c"));

  @Test
  void should_keep_its_inputs_output_author_and_time() {
    List<Consumption> inputs =
        List.of(
            new Consumption(lotCode("SPO-20261215-0001"), kg("30")),
            new Consumption(lotCode("SPO-20261215-0002"), kg("12.5")));

    ProductionStep step =
        ProductionStep.record(STEP, inputs, lotCode("SPO-20261215-0003"), operator(), NOW);

    assertThat(step.id()).isEqualTo(STEP);
    assertThat(step.inputs()).isEqualTo(inputs);
    assertThat(step.output()).isEqualTo(lotCode("SPO-20261215-0003"));
    assertThat(step.recordedBy()).isEqualTo(operator());
    assertThat(step.recordedAt()).isEqualTo(NOW);
  }

  @Test
  void should_reject_a_step_without_inputs() {
    List<Consumption> inputs = List.of();
    LotCode output = lotCode("SPO-20261215-0003");

    assertThatThrownBy(() -> ProductionStep.record(STEP, inputs, output, operator(), NOW))
        .isInstanceOf(InvalidProductionStepException.class);
  }

  @Test
  void should_reject_a_step_that_consumes_the_same_lot_twice() {
    List<Consumption> inputs =
        List.of(
            new Consumption(lotCode("SPO-20261215-0001"), kg("10")),
            new Consumption(lotCode("SPO-20261215-0001"), kg("5")));
    LotCode output = lotCode("SPO-20261215-0003");

    assertThatThrownBy(() -> ProductionStep.record(STEP, inputs, output, operator(), NOW))
        .isInstanceOf(InvalidProductionStepException.class);
  }

  @Test
  void should_reject_a_step_whose_output_is_one_of_its_inputs() {
    List<Consumption> inputs = List.of(new Consumption(lotCode("SPO-20261215-0001"), kg("10")));
    LotCode output = lotCode("SPO-20261215-0001");

    assertThatThrownBy(() -> ProductionStep.record(STEP, inputs, output, operator(), NOW))
        .isInstanceOf(InvalidProductionStepException.class);
  }

  @Test
  void should_accept_inputs_in_different_units() {
    List<Consumption> inputs =
        List.of(
            new Consumption(lotCode("SPO-20261215-0001"), kg("30")),
            new Consumption(lotCode("SPO-20261215-0002"), liters("12.5")),
            new Consumption(lotCode("SPO-20261215-0003"), units("4")));

    ProductionStep step =
        ProductionStep.record(STEP, inputs, lotCode("SPO-20261215-0004"), operator(), NOW);

    assertThat(step.inputs()).isEqualTo(inputs);
  }

  @Test
  void should_record_a_production_step_recorded_event() {
    List<Consumption> inputs = List.of(new Consumption(lotCode("SPO-20261215-0001"), kg("30")));

    ProductionStep step =
        ProductionStep.record(STEP, inputs, lotCode("SPO-20261215-0002"), operator(), NOW);

    assertThat(step.pullEvents())
        .containsExactly(
            new ProductionStepRecorded(
                STEP, inputs, lotCode("SPO-20261215-0002"), operator(), NOW));
  }

  @Test
  void should_keep_its_inputs_when_the_caller_changes_the_list() {
    Consumption first = new Consumption(lotCode("SPO-20261215-0001"), kg("30"));
    List<Consumption> inputs = new ArrayList<>(List.of(first));
    ProductionStep step =
        ProductionStep.record(STEP, inputs, lotCode("SPO-20261215-0003"), operator(), NOW);

    inputs.add(new Consumption(lotCode("SPO-20261215-0002"), kg("5")));

    assertThat(step.inputs()).containsExactly(first);
  }

  @Test
  void should_not_let_callers_change_its_inputs() {
    ProductionStep step =
        ProductionStep.record(
            STEP,
            List.of(new Consumption(lotCode("SPO-20261215-0001"), kg("30"))),
            lotCode("SPO-20261215-0003"),
            operator(),
            NOW);
    List<Consumption> inputs = step.inputs();
    Consumption forged = new Consumption(lotCode("SPO-20261215-0002"), kg("5"));

    assertThatThrownBy(() -> inputs.add(forged)).isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void should_hand_over_its_events_only_once() {
    ProductionStep step =
        ProductionStep.record(
            STEP,
            List.of(new Consumption(lotCode("SPO-20261215-0001"), kg("30"))),
            lotCode("SPO-20261215-0002"),
            operator(),
            NOW);

    assertThat(step.pullEvents()).hasSize(1);
    assertThat(step.pullEvents()).isEmpty();
  }
}
