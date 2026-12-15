// The JVM services build as one multi-project build (ADR-0003).
pluginManagement {
    // Convention plugins shared by the JVM projects.
    includeBuild("build-logic")
}

plugins {
    // Downloads the JDK that a toolchain asks for when the machine lacks it.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
    }
}

rootProject.name = "qualitrace"

include("services:gateway")
include("services:quality")
include("services:traceability")
