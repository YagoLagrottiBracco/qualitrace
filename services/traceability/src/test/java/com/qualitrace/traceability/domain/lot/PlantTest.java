package com.qualitrace.traceability.domain.lot;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Behaviors: docs/domain/behaviors/traceability-lot.md, "Plant" (OQ-4). */
class PlantTest {

  @ParameterizedTest
  @CsvSource({
    "UTC,               2026-12-15T01:30:00Z, 2026-12-15",
    "America/Sao_Paulo, 2026-12-15T01:30:00Z, 2026-12-14",
    "Asia/Tokyo,        2026-12-14T20:00:00Z, 2026-12-15"
  })
  void should_take_the_date_in_its_own_time_zone(String zone, String instant, String date) {
    Plant plant = new Plant(new PlantCode("SPO"), ZoneId.of(zone));

    assertThat(plant.localDateAt(Instant.parse(instant))).isEqualTo(LocalDate.parse(date));
  }
}
