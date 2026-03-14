# Build stage
FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline
COPY src ./src
RUN mvn package -DskipTests

# Run stage
FROM eclipse-temurin:17-jre
WORKDIR /app

# Create directory for exports
RUN mkdir -p /app/exports

COPY --from=build /app/target/*.war app.war

EXPOSE 8085

# Run with exports directory as working directory
ENTRYPOINT ["java", "-jar", "app.war"]
