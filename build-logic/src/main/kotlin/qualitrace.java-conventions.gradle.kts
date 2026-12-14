// Conventions for every JVM project: the Java toolchain, formatting and static
// analysis (ADR-0018), and the unit and integration test suites.
import net.ltgt.gradle.errorprone.errorprone
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    java
    `jvm-test-suite`
    id("com.diffplug.spotless")
    id("net.ltgt.errorprone")
}

val libs = the<VersionCatalogsExtension>().named("libs")

fun versionOf(alias: String): String = libs.findVersion(alias).get().requiredVersion

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(versionOf("java"))
    }
}

dependencies {
    errorprone(libs.findLibrary("errorprone-core").get())
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    // -parameters keeps parameter names, which Spring uses for binding.
    options.compilerArgs.addAll(listOf("-parameters", "-Xlint:all,-serial", "-Werror"))
    options.errorprone.disableWarningsInGeneratedCode = true
}

// Compiling is the type check of Java, and it runs Error Prone too.
tasks.register("compileAll") {
    group = LifecycleBasePlugin.BUILD_GROUP
    description = "Compiles the classes of every source set."
    dependsOn(tasks.withType<JavaCompile>())
}

spotless {
    java {
        googleJavaFormat(versionOf("google-java-format"))
        formatAnnotations()
    }
}

testing {
    suites {
        // Unit tests: no framework, no container, each under 200 ms (master prompt §6.3).
        named<JvmTestSuite>("test") {
            useJUnitJupiter()
        }
        // Integration tests: an application context, a database or a broker.
        register<JvmTestSuite>("integrationTest") {
            useJUnitJupiter()
            dependencies {
                implementation(project())
            }
            targets.all {
                testTask.configure { shouldRunAfter(tasks.named("test")) }
            }
        }
    }
}

tasks.named("check") {
    dependsOn(testing.suites.named("integrationTest"))
}

tasks.withType<Test>().configureEach {
    testLogging {
        events("failed", "skipped")
        exceptionFormat = TestExceptionFormat.FULL
    }
}
