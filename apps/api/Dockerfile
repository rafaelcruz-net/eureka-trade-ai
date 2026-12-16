# syntax=docker/dockerfile:1
# Multi-stage image of the API: the runtime stage has only the Java 21 JRE and the JAR, runs as a non-root user,
# and every base image is pinned by digest (infrastructure-specification.md, Q1). Dependabot updates the digests.

# The build stage uses the official Maven image (same Maven 3.9.11 as .mvn/wrapper, Java 21), so the build never
# downloads the Maven distribution: Maven Central refused that download to the CI runners with 429. Only the
# dependencies still come from Maven Central.
FROM maven:3.9.11-eclipse-temurin-21-alpine@sha256:922927df2c662cdd47ddb116443d6bec4696cfae3de1a0ddac8fcc7b87ce61ae AS build
WORKDIR /src
COPY pom.xml ./
RUN mvn -B -ntp dependency:go-offline
COPY src src
RUN mvn -B -ntp -DskipTests -Djacoco.skip=true -Dspotless.check.skip=true package

FROM eclipse-temurin:25-jre-alpine@sha256:69c2a26e9894016e274c880fa542956d005b3755f84db765145185e87405bd89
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
