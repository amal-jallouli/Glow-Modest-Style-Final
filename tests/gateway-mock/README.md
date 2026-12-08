# API Gateway – Tests de routage

## 1. Objectif

Vérifier que l'API Gateway reçoit les requêtes HTTP et les redirige vers le microservice correspondant.

## 2. Configuration

- API Gateway : `http://localhost:8087`
- Profile Service : port `8081`
- Catalog Service : port `8082`
- Favorites Service : port `8083`
- Planner Service : port `8084`
- Recommendation Service : port `8085`
- Partner Store Service : port `8086`

## 3. Résultats des tests

| Microservice | Endpoint testé | Résultat |
|---|---|---|
| Profile | `/api/profiles/test` | Succès |
| Catalog | `/api/catalog/test` | Succès |
| Favorites | `/api/favorites/test` | Succès |
| Planner | `/api/planner/test` | Succès |
| Recommendation | `/api/recommendations/test` | Succès |
| Partner Store | `/api/partners/test` | Succès |

## 4. Conclusion

Les six routes configurées dans l'API Gateway ont été testées avec succès à l'aide de serveurs Python simulant les microservices.

Les réponses HTTP confirment que les requêtes sont correctement redirigées vers les ports correspondants.

**Remarque :** les tests utilisent des services simulés (mocks). L'intégration avec les véritables microservices devra être vérifiée lorsque ceux-ci seront disponibles.