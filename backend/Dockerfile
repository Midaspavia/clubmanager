# ---- Build stage ----
FROM maven:3.9.14-eclipse-temurin-21@sha256:7bb4aed5eefd73be2d1f2b2f4f9deb034c7794525681643033c3ede32103e4ec AS builder
LABEL maintainer="Florin Buffet"

WORKDIR /app

COPY pom.xml .
RUN mvn -q -e -B -DskipTests dependency:go-offline

COPY src ./src

RUN mvn -q -DskipTests package


# ---- Run stage ----
FROM eclipse-temurin:21-jdk@sha256:6bf56c5ca5598a09f1d1c7d42c3e3819be11626398aae344e5a30b9eea1efa80

WORKDIR /app

# create non-root user
RUN useradd --create-home --uid 10001 appuser

COPY --from=builder /app/target/*.jar app.jar

# ensure the user owns the files
RUN chown appuser:appuser /app/app.jar

USER appuser

EXPOSE 8080

ENTRYPOINT ["java","-jar","/app/app.jar"]
