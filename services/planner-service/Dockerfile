# syntax=docker/dockerfile:1
# =====================================================================
#  Look & Routine Planner (planner-service) - Dockerfile multi-stage
#  Glow & Modest Style - S4-04  (Amal)
#  Build context : services/planner-service
# =====================================================================

# ---------- Stage 1 : build (Maven + Java 17) ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# 1) Dependances d'abord -> cache Docker reutilise tant que pom.xml ne change pas
COPY pom.xml .
RUN mvn -B -q dependency:go-offline || true

# 2) Sources (inclut src/main/proto pour le client gRPC
#    et src/main/resources/xsd pour le client SOAP)
COPY src ./src

# 3) Compilation + tests (S4-04.1). Pour ignorer les tests :
#    docker build --build-arg SKIP_TESTS=true .
ARG SKIP_TESTS=false
RUN mvn -B package -DskipTests=${SKIP_TESTS}

# ---------- Stage 2 : runtime leger (JRE 17) ----------
FROM eclipse-temurin:17-jre-jammy AS runtime

# curl uniquement pour le HEALTHCHECK
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/*

# Utilisateur non-root
RUN groupadd --system spring && useradd --system --gid spring --no-create-home spring

WORKDIR /app
COPY --from=build /app/target/*.jar /app/app.jar
RUN chown spring:spring /app/app.jar
USER spring

# Aucune URL de service n'est figee dans l'image :
# elles sont injectees au lancement (docker-compose / .env) - S4-04.2
ENV SERVER_PORT=8080 \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -Djava.security.egd=file:/dev/./urandom"

EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
  CMD curl -fs http://localhost:${SERVER_PORT}/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
