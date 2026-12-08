# Contrats et routes
Les contrats statiques sont dans `contracts/openapi/`, `contracts/grpc/` et `contracts/soap/`. Pour chaque REST Springdoc, `/v3/api-docs` et `/swagger-ui.html` sont accessibles sur son port direct. `bash scripts/export-contracts.sh` actualise les captures générées et le WSDL dynamique depuis les conteneurs en fonctionnement. Les contrats statiques servent à la revue; comparer les résultats générés après le build.

| Ressource | Gateway publique versionnée | Route directe du service |
|---|---|---|
| Authentification et comptes | `/api/v1/auth/**` | `/api/auth/**` |
| Profils | `/api/v1/profiles/**` | `/api/profiles/**` |
| Produits, looks, routines, médias | `/api/v1/catalog/**` | `/api/v1/**` |
| Favoris et avis | `/api/v1/favorites/**` | `/api/v1/favorites/**` |
| Planner | `/api/v1/plans/**` | identique |
| Stock / commandes / paiements / coupons | `/api/v1/stock/**`, `/api/v1/partner-store/**` | identiques |
| Challenges admin | `/api/v1/admin/challenges/participations` | `/api/admin/challenges/participations` |
| Avantages | `/api/v1/benefits/{userId}` | `/internal/benefits/{userId}` |
| Adaptateurs gRPC | `/api/v1/assistant`, `/api/v1/beauty`, `/api/v1/challenges` | Contrats proto |
| SOAP | `/ws`, `/api/partners` | `/ws` |

Les anciennes routes Gateway restent disponibles (compatibilité). Les routes de service Profile et Challenges admin conservent leur chemin historique pour éviter des incohérences d'autorisations : le versionnement public est appliqué au Gateway. Les JWT existants sont conservés; aucun nouveau mécanisme JWT de Gateway n'est introduit.
