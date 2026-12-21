# Minimal Java 21 runtime
FROM eclipse-temurin:21-jre-alpine AS runtime

# Upgrade packages and create non-root user
RUN apk upgrade --no-cache \
    && addgroup -S spring \
    && adduser -S spring -G spring

WORKDIR /app
# Copy pre-built JAR from Maven/CI
COPY --chown=spring:spring outbox-notification-service/target/*.jar app.jar

# Run as non-root user
USER spring:spring

# Application port
EXPOSE 8083

# Start Spring Boot application
ENTRYPOINT ["java", "-XX:+UseZGC", "-XX:+ZGenerational", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]