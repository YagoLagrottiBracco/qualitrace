package com.qualitrace.traceability.domain.lot;

import static com.qualitrace.traceability.domain.Examples.available;
import static com.qualitrace.traceability.domain.Examples.kg;
import static com.qualitrace.traceability.domain.Examples.liters;
import static com.qualitrace.traceability.domain.lot.UnitOfMeasure.KG;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Assume;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Behaviors: docs/domain/behaviors/traceability-lot.md, "Available quantity" (T2, T4). */
class AvailableQuantityTest {

  @Test
  void should_start_with_the_whole_quantity() {
    assertThat(AvailableQuantity.of(kg("100"))).isEqualTo(available("100", KG));
  }

  @Test
  void should_subtract_a_consumption() {
    assertThat(available("100", KG).minus(kg("30"))).isEqualTo(available("70", KG));
  }

  @Test
  void should_reach_zero_when_everything_is_consumed() {
    assertThat(available("100", KG).minus(kg("100")).isZero()).isTrue();
  }

  @Test
  void should_not_be_zero_while_something_is_left() {
    assertThat(available("0.001", KG).isZero()).isFalse();
  }

  @Test
  void should_accept_zero_for_a_lot_that_is_fully_consumed() {
    assertThat(available("0", KG).isZero()).isTrue();
  }

  @ParameterizedTest
  @ValueSource(strings = {"-1", "-0.001"})
  void should_reject_a_negative_amount(String amount) {
    assertThatThrownBy(() -> available(amount, KG)).isInstanceOf(InvalidQuantityException.class);
  }

  @Test
  void should_reject_a_consumption_above_the_available_amount() {
    AvailableQuantity available = available("70", KG);
    Quantity consumption = kg("70.001");

    assertThatThrownBy(() -> available.minus(consumption))
        .isInstanceOf(InsufficientAvailableQuantityException.class);
  }

  @Test
  void should_reject_a_consumption_in_another_unit() {
    AvailableQuantity available = available("70", KG);
    Quantity consumption = liters("1");

    assertThatThrownBy(() -> available.minus(consumption))
        .isInstanceOf(UnitMismatchException.class);
  }

  @Test
  void should_equal_an_available_quantity_with_the_same_amount_written_differently() {
    assertThat(available("70.0", KG))
        .isEqualTo(available("70", KG))
        .hasSameHashCodeAs(available("70", KG));
  }

  @Property
  void should_subtract_any_consumption_up_to_the_available_amount(
      @ForAll("kilograms") BigDecimal first, @ForAll("kilograms") BigDecimal second) {
    BigDecimal availableAmount = first.max(second);
    BigDecimal consumed = first.min(second);

    AvailableQuantity rest =
        new AvailableQuantity(availableAmount, KG).minus(new Quantity(consumed, KG));

    assertThat(rest.amount()).isEqualByComparingTo(availableAmount.subtract(consumed));
  }

  @Property
  void should_reject_any_consumption_above_the_available_amount(
      @ForAll("kilograms") BigDecimal first, @ForAll("kilograms") BigDecimal second) {
    Assume.that(first.compareTo(second) != 0);
    AvailableQuantity available = new AvailableQuantity(first.min(second), KG);
    Quantity consumption = new Quantity(first.max(second), KG);

    assertThatThrownBy(() -> available.minus(consumption))
        .isInstanceOf(InsufficientAvailableQuantityException.class);
  }

  @Provide
  Arbitrary<BigDecimal> kilograms() {
    return Arbitraries.bigDecimals()
        .between(new BigDecimal("0.001"), new BigDecimal("1000"))
        .ofScale(3);
  }
}
