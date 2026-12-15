package com.qualitrace.traceability;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Starts the Traceability service: lots, production steps, genealogy and recall. */
@SpringBootApplication
public class TraceabilityApplication {

  public static void main(String[] args) {
    SpringApplication.run(TraceabilityApplication.class, args);
  }
}
