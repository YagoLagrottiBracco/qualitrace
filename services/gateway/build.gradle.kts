plugins {
    id("qualitrace.spring-boot-service")
}

dependencies {
    implementation(platform(libs.spring.cloud.dependencies))
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.cloud.starter.gateway.server.webmvc)

    integrationTestImplementation(libs.spring.boot.starter.webmvc.test)
}
