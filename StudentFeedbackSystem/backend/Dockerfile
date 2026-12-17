# Multi-stage Dockerfile for Spring Boot 3 Backend (Java 17)
FROM maven:3.9.9-eclipse-temurin-17 AS builder
WORKDIR /build

# Leverage layer caching for Maven dependencies
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Copy application source and package executable JAR
COPY src ./src
RUN mvn -B clean package -DskipTests

# Lightweight Java 17 JRE runtime with non-root user
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup
COPY --from=builder /build/target/student-feedback-system-1.0.0.jar /app/app.jar
RUN chown -R appuser:appgroup /app

USER appuser
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8080/api/health >/dev/null 2>&1 || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
