// Conventions for the services built as a hexagon (ADR-0001): the Spring Boot
// conventions plus an ArchUnit suite that fails the build on a layer violation.
plugins {
    id("qualitrace.spring-boot-service")
}

val libs = the<VersionCatalogsExtension>().named("libs")

testing {
    suites {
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
}
