// Conventions for the services built as a hexagon (ADR-0001): the Spring Boot
// conventions, an ArchUnit suite that fails the build on a layer violation, the
// libraries of the domain tests, test fixtures for the test data builders and
// fakes, and the line coverage target of the domain (ADR-0014).
plugins {
    id("qualitrace.spring-boot-service")
    `java-test-fixtures`
    jacoco
}

val libs = the<VersionCatalogsExtension>().named("libs")

testing {
    suites {
        named<JvmTestSuite>("test") {
            dependencies {
                implementation(libs.findLibrary("assertj-core").get())
                // Property-based tests for the value objects and state machines (§6.3).
                implementation(libs.findLibrary("jqwik").get())
            }
        }
        register<JvmTestSuite>("architectureTest") {
            useJUnitJupiter()
            dependencies {
                implementation(project())
                implementation(libs.findLibrary("archunit-junit5").get())
            }
        }
    }
}

tasks.named("check") {
    dependsOn(testing.suites.named("architectureTest"))
    dependsOn(tasks.named("jacocoTestCoverageVerification"))
}

// Declared as dependencies rather than through jacoco.toolVersion, so that
// Dependabot finds JaCoCo in the version catalog and keeps it up to date.
dependencies {
    "jacocoAgent"(libs.findLibrary("jacoco-agent").get())
    "jacocoAnt"(libs.findLibrary("jacoco-ant").get())
}

// The coverage target belongs to the domain (master prompt §1), so the report
// and the threshold leave the other layers out.
val domainClasses =
    sourceSets.main.map { main ->
        main.output.classesDirs.asFileTree.matching { include("com/qualitrace/*/domain/**") }
    }

tasks.named<JacocoReport>("jacocoTestReport") {
    classDirectories.setFrom(domainClasses)
    reports {
        xml.required = true
        html.required = true
    }
}

tasks.named<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    classDirectories.setFrom(domainClasses)
    violationRules {
        rule {
            limit {
                counter = "LINE"
                minimum = "0.90".toBigDecimal()
            }
        }
    }
}

tasks.named<Test>("test") {
    finalizedBy(tasks.named("jacocoTestReport"))
}
