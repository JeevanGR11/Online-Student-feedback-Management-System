# Multi-stage Dockerfile for Online Student Feedback Management System
# Build context should be StudentFeedbackSystem/ (e.g., docker build -f devops/Dockerfile .)

FROM maven:3.9.9-eclipse-temurin-17 AS builder
WORKDIR /build

COPY backend/pom.xml backend/pom.xml
RUN mvn -f backend/pom.xml -B dependency:go-offline

COPY backend/src backend/src
COPY frontend/ backend/src/main/resources/static/

RUN mvn -f backend/pom.xml -B clean package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup
COPY --from=builder /build/backend/target/student-feedback-system-1.0.0.jar app.jar

USER appuser
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
  CMD wget -qO- http://localhost:8080/api/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
