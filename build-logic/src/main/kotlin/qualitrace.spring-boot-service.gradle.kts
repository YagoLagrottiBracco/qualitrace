// Conventions for the Spring Boot services: the Java conventions, executable
// jars, and Spring Boot's dependency versions in every configuration.
plugins {
    id("qualitrace.java-conventions")
    id("org.springframework.boot")
}

val libs = the<VersionCatalogsExtension>().named("libs")
val springBootDependencies = libs.findLibrary("spring-boot-dependencies").get()

// Spring Boot's test support brings Mockito, which otherwise attaches itself as
// an agent at runtime: the JDK warns about that and will forbid it. The
// integration test JVM loads it at startup instead, as Mockito's documentation
// recommends.
val mockitoAgent = configurations.dependencyScope("mockitoAgent")
val mockitoAgentClasspath =
    configurations.resolvable("mockitoAgentClasspath") {
        extendsFrom(mockitoAgent.get())
    }

dependencies {
    implementation(platform(springBootDependencies))

    "mockitoAgent"(platform(springBootDependencies))
    "mockitoAgent"("org.mockito:mockito-core") { isTransitive = false }
}

// Every test suite takes its versions from the same BOM, JUnit's included.
testing.suites.withType<JvmTestSuite>().configureEach {
    dependencies {
        implementation(platform(springBootDependencies))
    }
}

tasks.named<Test>("integrationTest") {
    val agent: FileCollection = mockitoAgentClasspath.get()
    jvmArgumentProviders.add(CommandLineArgumentProvider { listOf("-javaagent:${agent.singleFile}") })
    // Mockito extends the bootstrap class path, which makes the JVM warn that
    // class data sharing then covers only part of the classes.
    jvmArgs("-Xshare:off")
}
