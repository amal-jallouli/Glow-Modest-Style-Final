# Contrat gRPC - Recommendation Service (v1)

Fichier : `v1/recommendation.proto`. Une copie identique est dans
`services/recommendation-service/src/main/proto/` (utilisee au build).
**Toute modification du contrat doit etre faite dans les deux fichiers.**

| RPC | Type | Entree | Sortie |
|---|---|---|---|
| `RankProducts` | unaire | `RankRequest` | `RankResponse` |
| `StreamRecommendations` | server-streaming | `RankRequest` | flux de `Recommendation` |

## Statuts gRPC
| Statut | Cas |
|---|---|
| `INVALID_ARGUMENT` | `criteria` absent ou `max_budget` negatif |
| `NOT_FOUND` | aucun produit a classer |
| `UNAVAILABLE` | Catalog Service injoignable |
| `INTERNAL` | erreur inattendue |
| `DEADLINE_EXCEEDED` | delai du client depasse |

## Pour le Planner (client)
- Adresse : `recommendation-service:9090` (Docker) ou `localhost:9090` (local)
- Definir une **deadline** cote client (ex. 2 s) et convertir les erreurs gRPC en erreurs metier.
