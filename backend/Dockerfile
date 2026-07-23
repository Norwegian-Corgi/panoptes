# syntax=docker/dockerfile:1.7

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml ./
COPY sdk/pom.xml sdk/
COPY backend/pom.xml backend/

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -pl sdk,backend -am dependency:go-offline

COPY sdk/src sdk/src
COPY backend/src backend/src

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -pl backend -am package -DskipTests \
    && cp backend/target/*.jar /workspace/app.jar

FROM eclipse-temurin:21-jre
WORKDIR /app

RUN useradd --system --uid 1001 --home /app --shell /usr/sbin/nologin panoptes \
    && apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

COPY --from=build --chown=panoptes:panoptes /workspace/app.jar /app/app.jar

USER panoptes
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=3s --start-period=45s --retries=5 \
    CMD curl -sf http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
