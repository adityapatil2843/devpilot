# Build stage
FROM maven:3.9.9-eclipse-temurin-17-alpine AS build
WORKDIR /app

# Cache dependencies
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Build application
COPY src ./src
RUN mvn clean package -DskipTests -B

# Runtime stage
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Create a non-root user for container security
RUN addgroup -S devpilot && adduser -S devpilot -G devpilot
USER devpilot

# Copy the built jar from the build stage
COPY --from=build /app/target/*.jar app.jar

# Render automatically sets the PORT environment variable
ENV PORT=8080
EXPOSE ${PORT}

# Memory optimization for cloud environments (Render Free Tier: 512MB RAM)
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
