# Minimal JRE 21 runtime using pre-built JAR from CI (no Maven Central calls during Docker build)
FROM eclipse-temurin:21-jre-alpine AS runtime
RUN apk upgrade --no-cache \
    && addgroup -S spring \
    && adduser -S spring -G spring

WORKDIR /app
COPY --chown=spring:spring outbox-notification-service/target/*.jar app.jar

USER spring:spring
EXPOSE 8083

ENTRYPOINT ["java", "-XX:+UseZGC", "-XX:+ZGenerational", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
