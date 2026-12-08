FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -q package -DskipTests
FROM eclipse-temurin:17-jre
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
RUN useradd --system --no-create-home appuser
USER appuser
COPY --from=build /app/target/*.jar app.jar
ENV GRPC_PORT=9093 HTTP_PORT=8093
EXPOSE 9093 8093
ENTRYPOINT ["java", "-jar", "app.jar"]
