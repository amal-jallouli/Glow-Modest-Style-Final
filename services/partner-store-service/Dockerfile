# Build context = racine Glow-Modest-Style
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY services/partner-store-service/ ./services/partner-store-service/
COPY contracts/ ./contracts/
WORKDIR /workspace/services/partner-store-service
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /workspace/services/partner-store-service/target/partner-store-service-1.0.0.jar app.jar
EXPOSE 8086
ENTRYPOINT ["java", "-jar", "app.jar"]
