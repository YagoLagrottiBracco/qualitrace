package com.qualitrace.quality;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** The dependency rules of ADR-0001: dependencies point inward, and the domain is plain Java. */
@AnalyzeClasses(packagesOf = QualityApplication.class)
class HexagonalArchitectureTest {

  // Layers stay optional until each one has code: the rules hold from the first class.
  @ArchTest
  static final ArchRule dependencies_point_inward =
      layeredArchitecture()
          .consideringOnlyDependenciesInLayers()
          .withOptionalLayers(true)
          .layer("Domain")
          .definedBy("..quality.domain..")
          .layer("Application")
          .definedBy("..quality.application..")
          .layer("Adapters")
          .definedBy("..quality.adapter..")
          .layer("Configuration")
          .definedBy("..quality.config..")
          .whereLayer("Domain")
          .mayNotAccessAnyLayer()
          .whereLayer("Application")
          .mayOnlyAccessLayers("Domain")
          .whereLayer("Adapters")
          .mayOnlyAccessLayers("Application", "Domain");

  @ArchTest
  static final ArchRule domain_depends_only_on_itself_and_the_jdk =
      classes()
          .that()
          .resideInAPackage("..quality.domain..")
          .should()
          .onlyDependOnClassesThat()
          .resideInAnyPackage("..quality.domain..", "java..")
          .allowEmptyShould(true);
}
