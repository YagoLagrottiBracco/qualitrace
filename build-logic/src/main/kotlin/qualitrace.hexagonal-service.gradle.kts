// Conventions for the services built as a hexagon (ADR-0001): the Spring Boot
// conventions, an ArchUnit suite that fails the build on a layer violation, the
// libraries of the domain tests, test fixtures for the test data builders and
// fakes, the line coverage target of the domain, and its mutation tests
// (ADR-0014).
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

// PIT runs the mutation tests of the domain from its command line, because its
// Gradle plugin, at 1.19.0, still uses APIs that Gradle 9 deprecates (ADR-0014).
val pitest = configurations.dependencyScope("pitest")
val pitestClasspath = configurations.resolvable("pitestClasspath") { extendsFrom(pitest.get()) }

dependencies {
    // The BOM aligns PIT's JUnit Platform launcher with the tests' JUnit.
    "pitest"(platform(libs.findLibrary("spring-boot-dependencies").get()))
    "pitest"(libs.findLibrary("pitest-command-line").get())
    "pitest"(libs.findLibrary("pitest-junit5-plugin").get())
}

tasks.register<JavaExec>("pitest") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Runs the mutation tests of the domain with PIT."
    val domainPackage = "com.qualitrace.${project.name}.domain"
    val domainSources = layout.projectDirectory.dir("src/main/java/${domainPackage.replace('.', '/')}")
    onlyIf("the domain has code to mutate") { !domainSources.asFileTree.isEmpty }
    val sourceDir = layout.projectDirectory.dir("src/main/java")
    val reportDir = layout.buildDirectory.dir("reports/pitest")
    // With the test fixtures, the test classpath holds the main classes in a
    // jar, where PIT finds nothing to mutate. The main class directories come
    // first instead, as the code paths that PIT mutates.
    val mainClasses = sourceSets.main.map { it.output.classesDirs }
    classpath(mainClasses, sourceSets.named("test").map { it.runtimeClasspath }, pitestClasspath)
    mainClass = "org.pitest.mutationtest.commandline.MutationCoverageReport"
    javaLauncher = javaToolchains.launcherFor(java.toolchain)
    argumentProviders.add(
        CommandLineArgumentProvider {
            listOf(
                "--targetClasses=$domainPackage.*",
                "--targetTests=$domainPackage.*",
                "--sourceDirs=${sourceDir.asFile.absolutePath}",
                "--mutableCodePaths=${mainClasses.get().files.joinToString(",") { it.absolutePath }}",
                "--reportDir=${reportDir.get().asFile.absolutePath}",
                "--outputFormats=HTML,XML",
                "--timestampedReports=false",
                "--threads=4",
                // The mutation score target of the domain (master prompt §1).
                "--mutationThreshold=80",
            )
        },
    )
    outputs.dir(reportDir)
}
