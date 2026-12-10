# Stage 1: Build with JDK 25
FROM eclipse-temurin:25-jdk AS build

WORKDIR /app

# Copy Maven wrapper and pom.xml first to leverage layer caching
COPY mvnw pom.xml ./
COPY .mvn .mvn

# Normalize line endings (Windows CRLF -> LF) and ensure mvnw is executable
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
RUN ./mvnw dependency:go-offline -B

# Copy source code and package the application
COPY src src
RUN ./mvnw clean package -DskipTests -B

# Stage 2: Runtime with JRE 25
FROM eclipse-temurin:25-jre AS runtime

WORKDIR /app

# Run as a non-root user
RUN groupadd --system spring && useradd --system --gid spring spring
USER spring:spring

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
