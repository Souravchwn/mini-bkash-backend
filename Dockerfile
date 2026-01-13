# Multi-stage build for optimized image size
FROM gradle:8.5-jdk17 AS build

WORKDIR /app
COPY build.gradle settings.gradle ./
COPY src ./src

# Build the application
RUN gradle build -x test --no-daemon

# Runtime stage
FROM openjdk:17-jre-slim

WORKDIR /app

# Create non-root user for security
RUN groupadd -r minibkash && useradd -r -g minibkash minibkash

# Copy the built JAR file
COPY --from=build /app/build/libs/*.jar app.jar

# Change ownership to non-root user
RUN chown minibkash:minibkash app.jar

# Switch to non-root user
USER minibkash

# Expose port
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
  CMD curl -f http://localhost:8080/api/v1/actuator/health || exit 1

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]