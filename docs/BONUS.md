# Trois bonus retenus

## JWT à la Gateway
Profile émet des JWT HS256 de 2 heures. Gateway vérifie signature, émetteur, dates et rôle; les API personnelles exigent CLIENT, les opérations professionnelles ADMIN/PARTNER selon la route. Le catalogue, les inscriptions et la consultation SOAP de disponibilité restent publics. Planner, Favorites, Catalog, Partner Store et Profile conservent/ajoutent des contrôles métier. Les photos personnelles sont téléchargées avec Authorization: Bearer. Les ports backend sont liés à 127.0.0.1 pour les tests locaux; les appels internes REST/SOAP/gRPC utilisent le réseau Compose de confiance, pas un JWT de service à service. Ne pas exposer ces ports en production. TLS, mTLS, révocation immédiate et identité de service ne sont pas fournis.

Démonstration : `bash tests/manual/jwt.sh` (sans mutation de données). Tester les trois comptes, les faux tokens, 401/403 et l'accès aux ressources d'un autre client. `mvn -f api-gateway/pom.xml -Dtest=GatewayJwtDecoderTest test` vérifie aussi l'expiration et l'émetteur. Les utilisateurs visiteurs doivent se connecter pour les modules IA et challenges; le catalogue et la sélection locale restent accessibles.

## Pact
`cd tests/pact && npm install && npm run consumer && npm run provider`. Le consumer génère un contrat de lecture produit et le provider vérifie Catalog réel sur 8082. Un contrat représentatif uniquement. `Content-Type` est une chaîne MIME littérale. Vérifier `npm audit` avant toute mise à niveau majeure.

## Testcontainers
`mvn -f services/profile-service/pom.xml -Dtest=ProfilePostgresIntegrationTest test`. Test PostgreSQL temporaire, version 1.21.4 validée localement le 5 décembre 2026 (1 réussi, 0 ignoré).

Les autres bonus (RabbitMQ, tracing distribué, Kubernetes, CI) ne sont pas retenus. La résilience Resilience4j, les healthchecks et les tests ordinaires restent obligatoires et conservés. Les modifications JWT et Pact doivent encore être exécutées et validées sur la machine locale.
