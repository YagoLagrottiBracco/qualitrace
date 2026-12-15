package com.qualitrace.quality;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Starts the Quality service: inspections, nonconformities and corrective actions. */
@SpringBootApplication
public class QualityApplication {

  public static void main(String[] args) {
    SpringApplication.run(QualityApplication.class, args);
  }
}
