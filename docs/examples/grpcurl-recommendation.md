# Exemples d'appels - Recommendation Service (gRPC)

Service demarre sur `localhost:9090` (reflexion gRPC activee, pas besoin de `-proto`).

## Lister les services et methodes
    grpcurl -plaintext localhost:9090 list
    grpcurl -plaintext localhost:9090 describe glow.recommendation.v1.RecommendationService

## RPC unaire - RankProducts (Windows CMD)
    grpcurl -plaintext -d "{\"criteria\":{\"style\":\"casual\",\"colors\":[\"beige\"],\"occasion\":\"quotidien\",\"max_budget\":100},\"limit\":5}" localhost:9090 glow.recommendation.v1.RecommendationService/RankProducts

## RPC streaming - StreamRecommendations
    grpcurl -plaintext -d "{\"criteria\":{\"style\":\"elegant\",\"occasion\":\"soiree\",\"max_budget\":150}}" localhost:9090 glow.recommendation.v1.RecommendationService/StreamRecommendations

## Cas d'erreur
Budget negatif -> `INVALID_ARGUMENT` :
    grpcurl -plaintext -d "{\"criteria\":{\"max_budget\":-5}}" localhost:9090 glow.recommendation.v1.RecommendationService/RankProducts

Criteres absents -> `INVALID_ARGUMENT` :
    grpcurl -plaintext -d "{}" localhost:9090 glow.recommendation.v1.RecommendationService/RankProducts

## Linux / macOS / Git Bash
Remplacer les guillemets echappes par des apostrophes :
    grpcurl -plaintext -d '{"criteria":{"style":"casual","max_budget":100}}' localhost:9090 glow.recommendation.v1.RecommendationService/RankProducts
