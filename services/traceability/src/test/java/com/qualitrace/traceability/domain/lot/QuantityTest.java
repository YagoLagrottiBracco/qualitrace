package com.qualitrace.traceability.domain.lot;

import static com.qualitrace.traceability.domain.Examples.kg;
import static com.qualitrace.traceability.domain.Examples.liters;
import static com.qualitrace.traceability.domain.Examples.quantity;
import static com.qualitrace.traceability.domain.Examples.units;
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
import net.jqwik.api.constraints.IntRange;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Behaviors: docs/domain/behaviors/traceability-lot.md, "Quantity" (T2). */
class QuantityTest {

  @Test
  void should_keep_its_amount_and_unit() {
    Quantity quantity = liters("12.5");

    assertThat(quantity.amount()).isEqualByComparingTo("12.5");
    assertThat(quantity.unit()).isEqualTo(UnitOfMeasure.L);
  }

  @ParameterizedTest
  @ValueSource(strings = {"0", "0.000", "-1", "-0.001"})
  void should_reject_an_amount_that_is_not_greater_than_zero(String amount) {
    assertThatThrownBy(() -> kg(amount)).isInstanceOf(InvalidQuantityException.class);
  }

  @Test
  void should_reject_a_fraction_of_a_unit() {
    assertThatThrownBy(() -> units("1.5")).isInstanceOf(InvalidQuantityException.class);
  }

  @Test
  void should_accept_a_whole_number_of_units_written_with_decimal_zeros() {
    assertThat(units("3.00")).isEqualTo(units("3"));
  }

  @ParameterizedTest
  @EnumSource(names = {"KG", "L"})
  void should_accept_three_decimal_places_in_kilograms_and_liters(UnitOfMeasure unit) {
    assertThat(quantity("1.234", unit).amount()).isEqualByComparingTo("1.234");
  }

  @ParameterizedTest
  @EnumSource(names = {"KG", "L"})
  void should_reject_more_than_three_decimal_places_in_kilograms_and_liters(UnitOfMeasure unit) {
    assertThatThrownBy(() -> quantity("1.2345", unit)).isInstanceOf(InvalidQuantityException.class);
  }

  @Test
  void should_not_count_trailing_zeros_as_decimal_places() {
    assertThat(kg("1.2340").amount()).isEqualByComparingTo("1.234");
  }

  @Test
  void should_equal_a_quantity_with_the_same_amount_written_differently() {
    assertThat(kg("10.0")).isEqualTo(kg("10")).hasSameHashCodeAs(kg("10"));
  }

  @Test
  void should_add_a_quantity_in_the_same_unit() {
    assertThat(kg("2.5").plus(kg("1.25"))).isEqualTo(kg("3.75"));
  }

  @Test
  void should_reject_adding_a_quantity_in_another_unit() {
    Quantity kilograms = kg("2");
    Quantity liters = liters("1");

    assertThatThrownBy(() -> kilograms.plus(liters)).isInstanceOf(UnitMismatchException.class);
  }

  @Property
  void should_reject_every_amount_that_is_not_greater_than_zero(
      @ForAll("notPositive") BigDecimal amount, @ForAll UnitOfMeasure unit) {
    assertThatThrownBy(() -> new Quantity(amount, unit))
        .isInstanceOf(InvalidQuantityException.class);
  }

  @Property
  void should_equal_itself_however_many_trailing_zeros_the_amount_has(
      @ForAll("kilograms") BigDecimal amount, @ForAll @IntRange(min = 1, max = 5) int zeros) {
    BigDecimal longer = amount.setScale(amount.scale() + zeros);

    assertThat(new Quantity(longer, KG)).isEqualTo(new Quantity(amount, KG));
  }

  @Property
  void should_add_the_amounts(
      @ForAll("kilograms") BigDecimal first, @ForAll("kilograms") BigDecimal second) {
    Quantity sum = new Quantity(first, KG).plus(new Quantity(second, KG));

    assertThat(sum.amount()).isEqualByComparingTo(first.add(second));
    assertThat(sum.unit()).isEqualTo(KG);
  }

  @Property
  void should_add_in_any_order(
      @ForAll("kilograms") BigDecimal first, @ForAll("kilograms") BigDecimal second) {
    Quantity a = new Quantity(first, KG);
    Quantity b = new Quantity(second, KG);

    assertThat(a.plus(b)).isEqualTo(b.plus(a));
  }

  @Property
  void should_never_add_quantities_in_different_units(
      @ForAll UnitOfMeasure first, @ForAll UnitOfMeasure second) {
    Assume.that(first != second);
    Quantity a = new Quantity(BigDecimal.ONE, first);
    Quantity b = new Quantity(BigDecimal.ONE, second);

    assertThatThrownBy(() -> a.plus(b)).isInstanceOf(UnitMismatchException.class);
  }

  @Provide
  Arbitrary<BigDecimal> kilograms() {
    return Arbitraries.bigDecimals()
        .between(new BigDecimal("0.001"), new BigDecimal("1000000"))
        .ofScale(3);
  }

  @Provide
  Arbitrary<BigDecimal> notPositive() {
    return Arbitraries.bigDecimals()
        .between(new BigDecimal("-1000000"), BigDecimal.ZERO)
        .ofScale(3);
  }
}
