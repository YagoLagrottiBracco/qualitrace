package com.qualitrace.traceability.domain.shared;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** The stable error code that the web adapter puts in each problem detail. */
class DomainExceptionTest {

  @Test
  void should_expose_the_stable_code_of_the_broken_rule() {
    assertThat(new MissingReasonException().code()).isEqualTo("reason.missing");
  }
}
