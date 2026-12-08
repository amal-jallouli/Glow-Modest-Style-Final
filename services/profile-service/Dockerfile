# ==========================================
# Multi-stage Dockerfile - Profile Service
# Auteur : Amina
# ==========================================

# Étape 1 : Build de l'application
FROM maven:3.9.6-eclipse-temurin-17-alpine AS build
WORKDIR /app

# Mise en cache des dépendances Maven
COPY pom.xml .
RUN mvn dependency:go-offline -B || true

# Copie du code source et compilation avec exécution des tests unitaires
COPY src ./src
RUN mvn clean package -DskipTests=false

# Étape 2 : Image d'exécution (Runtime légère)
FROM eclipse-temurin:17-jre-alpine AS runtime
RUN apk add --no-cache curl
WORKDIR /app

# Sécurité : exécution avec un utilisateur non-root
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser:appgroup

# Récupération du livrable JAR depuis l'étape de build
COPY --from=build /app/target/*.jar app.jar

# Variables d'environnement par défaut
ENV SERVER_PORT=8081

# Exposition du port du microservice
EXPOSE 8081

# Commande de démarrage
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]

