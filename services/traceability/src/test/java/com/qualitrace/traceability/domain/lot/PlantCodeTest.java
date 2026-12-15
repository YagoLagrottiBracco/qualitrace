package com.qualitrace.traceability.domain.lot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Behaviors: docs/domain/behaviors/traceability-lot.md, "Plant" (OQ-4). */
class PlantCodeTest {

  @ParameterizedTest
  @ValueSource(strings = {"SP", "SPO", "PLANT1", "123456"})
  void should_accept_two_to_six_uppercase_letters_or_digits(String value) {
    assertThat(new PlantCode(value).value()).isEqualTo(value);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "S", "PLANT12"})
  void should_reject_a_code_shorter_than_two_or_longer_than_six_characters(String value) {
    assertThatThrownBy(() -> new PlantCode(value)).isInstanceOf(InvalidPlantCodeException.class);
  }

  @ParameterizedTest
  @ValueSource(strings = {"spo", "Spo", "SP-1", "SP O", "SP\u00D3"})
  void should_reject_characters_other_than_uppercase_letters_from_a_to_z_and_digits(String value) {
    assertThatThrownBy(() -> new PlantCode(value)).isInstanceOf(InvalidPlantCodeException.class);
  }

  @Property
  void should_accept_every_code_of_two_to_six_uppercase_letters_or_digits(
      @ForAll("plantCodes") String value) {
    assertThat(new PlantCode(value).value()).isEqualTo(value);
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
