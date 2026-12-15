# syntax=docker/dockerfile:1
#
# The image of a JVM service: gateway, traceability or quality. It builds from
# the repository root, because the Gradle build spans the whole repository:
#
#   docker build --file services/jvm-service.Dockerfile \
#     --build-arg SERVICE=traceability --build-arg PORT=8081 .

# Gradle dependencies to start the build with: an image whose /modules-2 is a copy
# of the caches/modules-2 folder of a Gradle user home. CI passes the dependencies
# that its Java job downloaded (docs/operations/ci-cd.md). The default is none.
ARG GRADLE_DEPENDENCIES=scratch
FROM ${GRADLE_DEPENDENCIES} AS gradle-dependencies

FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS build
ARG SERVICE
WORKDIR /workspace
COPY gradlew settings.gradle.kts gradle.properties ./
COPY gradle gradle
COPY build-logic build-logic
COPY services/gateway services/gateway
COPY services/quality services/quality
COPY services/traceability services/traceability
# The cache mount keeps Gradle, the dependencies and the build cache between builds.
# Compose builds the three JVM images at once. A Gradle build asks for a busy cache
# lock over localhost, which cannot reach a build in another container, so it gives
# up after a minute. "locked" lets one build at a time use the cache.
# Given dependencies serve as Gradle's read-only dependency cache: Gradle reads
# what it finds there, and downloads the rest into the cache mount.
RUN --mount=type=cache,target=/root/.gradle,sharing=locked \
    --mount=type=bind,from=gradle-dependencies,target=/gradle-dependencies \
    if [ -d /gradle-dependencies/modules-2 ]; then export GRADLE_RO_DEP_CACHE=/gradle-dependencies; fi \
    && sh gradlew --no-daemon --console=plain ":services:${SERVICE}:bootJar" \
    && cp "services/${SERVICE}/build/libs/${SERVICE}.jar" application.jar \
    && java -Djarmode=tools -jar application.jar extract --layers --destination extracted

FROM eclipse-temurin:25.0.5.1_2-jre-noble
ARG SERVICE
ARG PORT
LABEL org.opencontainers.image.title="qualitrace-${SERVICE}" \
      org.opencontainers.image.source="https://github.com/YagoLagrottiBracco/qualitrace" \
      org.opencontainers.image.licenses="MIT"
# The security fixes published after the base image was built, then the user.
RUN apt-get update \
    && apt-get upgrade --yes --no-install-recommends \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --no-create-home --shell /usr/sbin/nologin app
WORKDIR /application
# One layer per kind of content, from the least to the most often changed.
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./
USER app
ENV SERVER_PORT=${PORT} \
    JDK_JAVA_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
EXPOSE ${PORT}
# The image has no curl or wget: bash sends the request to the readiness probe.
HEALTHCHECK --interval=10s --timeout=5s --start-period=90s --start-interval=2s --retries=3 \
    CMD ["bash", "-c", "exec 3<>/dev/tcp/127.0.0.1/${SERVER_PORT} && printf 'GET /actuator/health/readiness HTTP/1.1\\r\\nHost: localhost\\r\\nConnection: close\\r\\n\\r\\n' >&3 && head -n 1 <&3 | grep -q '^HTTP/1.1 200'"]
ENTRYPOINT ["java", "-jar", "application.jar"]
