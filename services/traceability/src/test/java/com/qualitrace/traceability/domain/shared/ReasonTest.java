package com.qualitrace.traceability.domain.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Behaviors: docs/domain/behaviors/traceability-lot.md, "Reason and author". */
class ReasonTest {

  @Test
  void should_keep_the_text() {
    assertThat(new Reason("Supplier certificate checked").text())
        .isEqualTo("Supplier certificate checked");
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" ", "\t\n"})
  void should_reject_a_missing_reason(String text) {
    assertThatThrownBy(() -> new Reason(text)).isInstanceOf(MissingReasonException.class);
  }
}
