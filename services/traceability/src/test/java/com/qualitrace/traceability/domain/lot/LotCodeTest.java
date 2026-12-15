package com.qualitrace.traceability.domain.lot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.time.api.constraints.DateRange;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Behaviors: docs/domain/behaviors/traceability-lot.md, "Lot code" (T1, OQ-4). */
class LotCodeTest {

  private static final LocalDate DAY = LocalDate.of(2026, 12, 15);

  @ParameterizedTest
  @CsvSource({"1, SPO-20261215-0001", "42, SPO-20261215-0042", "9999, SPO-20261215-9999"})
  void should_write_the_plant_the_date_and_a_four_digit_sequence(int sequence, String text) {
    assertThat(new LotCode(new PlantCode("SPO"), DAY, sequence).value()).isEqualTo(text);
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -1})
  void should_reject_a_sequence_below_one(int sequence) {
    PlantCode plant = new PlantCode("SPO");

    assertThatThrownBy(() -> new LotCode(plant, DAY, sequence))
        .isInstanceOf(InvalidLotCodeException.class);
  }

  @Test
  void should_reject_the_ten_thousandth_lot_of_a_day() {
    PlantCode plant = new PlantCode("SPO");

    assertThatThrownBy(() -> new LotCode(plant, DAY, 10_000))
        .isInstanceOf(DailyLotLimitReachedException.class);
  }

  @Test
  void should_read_the_plant_the_date_and_the_sequence_from_text() {
    LotCode code = LotCode.parse("SPO-20261215-0042");

    assertThat(code.plant()).isEqualTo(new PlantCode("SPO"));
    assertThat(code.date()).isEqualTo(DAY);
    assertThat(code.sequence()).isEqualTo(42);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "SPO-2026121-0001",
        "SPO-20261215-001",
        "SPO-20261215-00001",
        "SPO20261215-0001",
        "SPO-20261215",
        "spo-20261215-0001",
        "S-20261215-0001",
        "PLANT12-20261215-0001",
        "SPO-20261215-000A",
        " SPO-20261215-0001",
        "SPO-20261215-0001 "
      })
  void should_reject_text_that_does_not_follow_the_format(String text) {
    assertThatThrownBy(() -> LotCode.parse(text)).isInstanceOf(InvalidLotCodeException.class);
  }

  @ParameterizedTest
  @ValueSource(strings = {"SPO-20261301-0001", "SPO-20260230-0001", "SPO-20261200-0001"})
  void should_reject_a_date_that_does_not_exist(String text) {
    assertThatThrownBy(() -> LotCode.parse(text)).isInstanceOf(InvalidLotCodeException.class);
  }

  @Test
  void should_reject_sequence_zero_in_text() {
    assertThatThrownBy(() -> LotCode.parse("SPO-20261215-0000"))
        .isInstanceOf(InvalidLotCodeException.class);
  }

  @Property
  void should_read_back_every_code_it_writes(
      @ForAll("plantCodes") String plant,
      @ForAll @DateRange(min = "2000-01-01", max = "2999-12-31") LocalDate date,
      @ForAll @IntRange(min = 1, max = 9999) int sequence) {
    LotCode code = new LotCode(new PlantCode(plant), date, sequence);

    assertThat(LotCode.parse(code.value())).isEqualTo(code);
  }

  @Provide
  Arbitrary<String> plantCodes() {
    return Arbitraries.strings()
        .withCharRange('A', 'Z')
        .withCharRange('0', '9')
        .ofMinLength(2)
        .ofMaxLength(6);
  }
}
