# syntax=docker/dockerfile:1
# Multi-stage image of the API: the runtime stage has only the Java 21 JRE and the JAR, runs as a non-root user,
# and every base image is pinned by digest (infrastructure-specification.md, Q1). Dependabot updates the digests.

# Maven Central refuses downloads to the CI runners now and then (429), so the build downloads as little as it can:
# - the official Maven image (same Maven 3.9.11 as .mvn/wrapper, Java 21) brings Maven itself;
# - the local Maven repository is a BuildKit cache mount, kept by the Docker daemon between builds, so there is no
#   separate dependency:go-offline layer (it also resolved every plugin the Spring Boot parent manages);
# - the CI seeds it from the runner's ~/.m2/repository with --build-context maven-repository=<dir>. Without that
#   argument (a local build) the seed is this empty stage and the dependencies come from Maven Central.
FROM scratch AS maven-repository

FROM maven:3.10.0-eclipse-temurin-27-alpine@sha256:54fd3b7b7032df11882c13099c99bbd39fccd65256221d5468fc3d04f6b7d949 AS build
WORKDIR /src
COPY pom.xml ./
COPY src src
RUN --mount=type=bind,from=maven-repository,target=/seed \
    --mount=type=cache,id=maven-repository,target=/root/.m2/repository \
    cp -a /seed/. /root/.m2/repository/ \
    && mvn -B -ntp -DskipTests -Djacoco.skip=true -Dspotless.check.skip=true package

FROM eclipse-temurin:21-jre-alpine@sha256:b48e02e0ea88d7bfb305335df94923bdef394905f4147dccd52e873cf17b1088
# 261113-trading-real-bot U5 (BR1.4, security-design.md "CI"): the commit of the image; the gates of the REAL read the
# CI of exactly this commit. Without the argument it stays empty (local build): the gates block CI_UNREACHABLE.
ARG BUILD_SHA=
ENV MEMETRADE_BUILD_SHA=$BUILD_SHA
RUN addgroup -S memetrade && adduser -S -G memetrade -H -s /sbin/nologin memetrade
WORKDIR /app
COPY --from=build --chown=memetrade:memetrade /src/target/memetrade-api.jar /app/app.jar
# 261201-mainnet-beta-launch U1 (SP-17, NFR2.3; change authorized by the founder): the RDS CA bundle of the
# verify-full connection (DB_URL_PARAMS sslrootcert=/app/rds/global-bundle.pem), owned by root and read-only for the
# app user. Downloaded on 2026-12-01 from https://truststore.pki.rds.amazonaws.com/global/global-bundle.pem; a changed
# file fails the build here. The same hash is pinned in apps/txsigner, infra/postgres/bootstrap and RdsCaBundleTest.
COPY rds/global-bundle.pem /app/rds/global-bundle.pem
RUN echo "90a6f1a7978a1b1b096dca6c57511ca48d3b8cf052f8e704baf358f34ea2f21b  /app/rds/global-bundle.pem" | sha256sum -c -
USER memetrade
EXPOSE 8080 8081
# Heap capped at 512 MB inside the 1 GB container limit.
ENV JAVA_TOOL_OPTIONS="-Xmx512m -XX:+ExitOnOutOfMemoryError"
# HealthProbe is packaged in the JAR: the slim image has no curl or wget.
HEALTHCHECK --interval=10s --timeout=5s --retries=6 --start-period=60s \
  CMD ["java", "-Dloader.main=com.memetrade.ops.HealthProbe", "-cp", "/app/app.jar", "org.springframework.boot.loader.launch.PropertiesLauncher"]
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
