package com.qualitrace.traceability.domain.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Behaviors: docs/domain/behaviors/traceability-lot.md, "Reason and author". */
class AuthorTest {

  @Test
  void should_keep_the_username() {
    assertThat(new Author("manager").username()).isEqualTo("manager");
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" ", "\t\n"})
  void should_reject_a_missing_username(String username) {
    assertThatThrownBy(() -> new Author(username)).isInstanceOf(MissingAuthorException.class);
  }
}
