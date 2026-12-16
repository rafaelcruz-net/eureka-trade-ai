# syntax=docker/dockerfile:1
# Image of the TxSigner (ADR-010): only the Java 21 JRE and the JAR, non-root user, base images pinned by digest (same
# digests as apps/api). The kms-sim is NOT in this image: it is a separate test-only container (NFR1.6).

# Maven Central refuses downloads to the CI runners now and then (429), so the build downloads as little as it can:
# - the official Maven image (same Maven 3.9.11 as .mvn/wrapper, Java 21) brings Maven itself;
# - the local Maven repository is a BuildKit cache mount, kept by the Docker daemon between builds, so there is no
#   separate dependency:go-offline layer (it also resolved every plugin the Spring Boot parent manages);
# - the CI seeds it from the runner's ~/.m2/repository with --build-context maven-repository=<dir>. Without that
#   argument (a local build) the seed is this empty stage and the dependencies come from Maven Central.
FROM scratch AS maven-repository

FROM maven:3.9.11-eclipse-temurin-21-alpine@sha256:922927df2c662cdd47ddb116443d6bec4696cfae3de1a0ddac8fcc7b87ce61ae AS build
WORKDIR /src
COPY pom.xml ./
COPY src src
RUN --mount=type=bind,from=maven-repository,target=/seed \
    --mount=type=cache,id=maven-repository,target=/root/.m2/repository \
    cp -a /seed/. /root/.m2/repository/ \
    && mvn -B -ntp -DskipTests -Djacoco.skip=true -Dspotless.check.skip=true package

FROM eclipse-temurin:21-jre-alpine@sha256:b48e02e0ea88d7bfb305335df94923bdef394905f4147dccd52e873cf17b1088
# 261113-trading-real-bot U5 (security-design.md "CI"): the commit of the image, the same marking as the api.
ARG BUILD_SHA=
ENV MEMETRADE_BUILD_SHA=$BUILD_SHA
RUN addgroup -S txsigner && adduser -S -G txsigner -H -s /sbin/nologin txsigner
WORKDIR /app
COPY --from=build --chown=txsigner:txsigner /src/target/memetrade-txsigner.jar /app/app.jar
# 261201-mainnet-beta-launch U1 (SP-17, NFR2.3; change authorized by the founder): the RDS CA bundle of the
# verify-full connection (TXSIGNER_DB_URL_PARAMS sslrootcert=/app/rds/global-bundle.pem), owned by root and read-only
# for the app user. Downloaded on 2026-12-01 from https://truststore.pki.rds.amazonaws.com/global/global-bundle.pem; a
# changed file fails the build here. The same hash is pinned in apps/api, infra/postgres/bootstrap and RdsCaBundleTest.
COPY rds/global-bundle.pem /app/rds/global-bundle.pem
RUN echo "90a6f1a7978a1b1b096dca6c57511ca48d3b8cf052f8e704baf358f34ea2f21b  /app/rds/global-bundle.pem" | sha256sum -c -
USER txsigner
EXPOSE 8443 8444
ENV JAVA_TOOL_OPTIONS="-Xmx384m -XX:+ExitOnOutOfMemoryError"
HEALTHCHECK --interval=10s --timeout=5s --retries=6 --start-period=60s \
  CMD wget -q -O - http://127.0.0.1:8444/actuator/health/liveness || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
