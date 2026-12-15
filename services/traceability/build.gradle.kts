plugins {
    id("qualitrace.hexagonal-service")
}

dependencies {
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.boot.starter.webmvc)

    integrationTestImplementation(libs.spring.boot.starter.webmvc.test)
}
