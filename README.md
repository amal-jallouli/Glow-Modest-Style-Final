# Glow & Modest Style — Mini-projet SOA

Application de mode modeste et beauté : catalogue partagé, partenaires, stocks, comptes clients, favoris et avis, recommandations et planification de looks, assistant, scanner beauté, défis à preuves photo et coupons, commandes et paiement simulé. React/Vite + Spring Boot, PostgreSQL, REST, SOAP et gRPC. Les versions de Java/Spring existantes sont conservées.

## Architecture

```mermaid
flowchart LR
  F[React / Nginx 3000] -->|HTTP| G[API Gateway 8087]
  G -->|REST| P[Profile 8081]
  G -->|REST| C[Catalog 8082]
  G -->|REST| V[Favorites 8085]
  G -->|REST| L[Planner 8083]
  G -->|REST / SOAP| S[Partner Store 8086]
  G -->|gRPC| A[Assistant 9091]
  G -->|gRPC| B[Beauty Scanner 9093]
  G -->|gRPC / REST| H[Glow Challenges 9094 / 8094]
  L -->|REST| P
  L -->|REST| C
  L -->|gRPC| R[Recommendation 9090]
  L -->|SOAP| S
  L -->|REST| H
  R -->|REST| C
  A -->|REST| C
  S -->|REST| C
  S -->|REST| H
  H -->|REST| C
  H -->|REST| P
  H -->|HTTPS| M[Gemini]
  A -->|HTTPS| M
  P --> PD[(profile-db)]
  C --> CD[(catalog-db)]
  V --> VD[(favorites-db)]
  L --> LD[(planner-db)]
  S --> SD[(partner-store-db)]
  H --> HD[(challenges-db)]
```

| Service | Choix du protocole et responsabilité | Stockage | Ports locaux |
|---|---|---|---|
| Profile | REST : comptes/profils/partenaires, CRUD web | PostgreSQL dédié | 8081 |
| Catalog | REST : recherche paginée, produits/looks/routines/médias | PostgreSQL dédié | 8082 |
| Favorites & Feedback | REST : favoris et avis | PostgreSQL dédié | 8085 |
| Planner | REST : composition de plans; clients REST, SOAP et gRPC | PostgreSQL dédié | 8083 |
| Partner Store | SOAP contract-first : interopérabilité des stocks; REST : commandes, coupons et paiement | PostgreSQL dédié | 8086 |
| Recommendation | gRPC : classement unaire et streaming de résultats | Calcul sans état, source Catalog | 9090 (HTTP santé interne 8080) |
| Assistant | gRPC : réponses unaires et streaming de texte | Calcul sans état; historique transmis par client | 9091 / 8091 |
| Beauty Scanner | gRPC : analyse et streaming d'ingrédients | Calcul sans état | 9093 / 8093 |
| Glow Challenges | gRPC : progression, récompenses et leaderboard streaming; REST administratif | PostgreSQL dédié | 9094 / 8094 |
| API Gateway | Entrée HTTP et adaptateurs gRPC/SOAP, routage | Sans état | 8087 |
| Frontend | React servi par Nginx, même origine pour les API | Fichiers statiques | 3000 |

REST est choisi pour les ressources web, SOAP pour un contrat partenaire explicite et gRPC pour les appels internes typés et les flux. Les trois services de calcul n'enregistrent pas de données métier durables: la source de vérité reste le catalogue/profil selon le cas. Six bases isolées; réseau Docker `glow-network`, découverte via DNS Compose. Les contrats `.proto` sont versionnés v1; les anciens numéros de champs restent stables.

## Démarrage sur machine neuve

Prérequis : Docker Engine + Compose v2, Bash, Python 3, connexion Internet pour construire les images et télécharger les dépendances. Prévoir suffisamment de RAM et d'espace disque. Java 21/Maven et Node 22 ne sont nécessaires que pour les tests hors Docker.

```bash
bash scripts/init-env.sh
# Renseigner GEMINI_API_KEY dans .env si les fonctions IA sont à tester.
# Option : générer les comptes de démonstration
bash scripts/prepare-demo-accounts.sh
docker compose up -d --build
docker compose ps
```

Le premier script crée les mots de passe de base, un secret JWT et le mot de passe admin aléatoires; le fichier `.env` reste local. Voir la valeur `ADMIN_EMAIL`/`ADMIN_PASSWORD` localement (ne pas partager). Les comptes de démonstration optionnels sont générés sans écraser les comptes existants. En absence de clé Gemini, l'assistant dispose d'un repli local; les challenges exigeant une validation IA refusent la progression. Le catalogue est initialisé automatiquement par Flyway V1 à V10 : 178 fiches initiales dont 136 images SOA transformées en articles. Les stocks correspondants sont initialisés sans réécrire une quantité existante.

**Mise à jour d'une installation existante :** conserver `.env`, les six conteneurs DB et les volumes. Restaurer `.env` puis `bash scripts/adopt-existing-env.sh` pour récupérer les paramètres des conteneurs PostgreSQL existants (le script ne change aucun mot de passe dans la base). Ne jamais utiliser `down -v`. Les données réelles de votre installation, y compris les commandes, les clients et leurs mots de passe, ne sont pas dans ce ZIP.

Ouvrir http://localhost:3000/connexion ; connexion commune ADMIN/PARTNER/CLIENT, inscription cliente à `/inscription`. Le panier recalcule les prix et remises au serveur. Le paiement est **simulé**, aucun débit bancaire. Un coupon personnel 10/20/30 % est attribué après challenge terminé, une utilisation, selon l'éligibilité; l'administrateur voit commandes et participations.

## Contrats, supervision et tests

- REST : `contracts/openapi/`, documentation générée sur `/v3/api-docs` des ports directs, Swagger UI `/swagger-ui.html`. Routes versionnées de la Gateway : `docs/architecture/API.md`.
- SOAP : `contracts/soap/partner-store.xsd` et `partner-store.wsdl`, WSDL généré sur `/ws/partnerStore.wsdl`; opérations CheckAvailability et GetProductStock; SOAP Fault en cas d'entrée invalide.
- gRPC : `contracts/grpc/`, RPC unaires et streaming; clients avec deadline.
- Santé : `/actuator/health` sur les services HTTP (Recommendation interne 8080). Healthchecks et dépendances Compose attendent les services prêts. Logs stdout/stderr. Limite de heap JVM ajustable via `GLOW_JAVA_TOOL_OPTIONS`.
- Résilience : RecommendationClient utilise Resilience4j avec trois tentatives au maximum, backoff 300 puis 600 ms, deadline par tentative; Planner revient aux produits du catalogue en cas de panne (`PARTIAL`).

```bash
curl -fsS 'http://localhost:3000/api/v1/catalog/products?size=10'
curl -fsS http://localhost:8086/ws/partnerStore.wsdl
bash tests/manual/rest.sh
bash tests/manual/soap.sh
bash tests/manual/grpc.sh
bash scripts/run-tests.sh
bash scripts/verify-soa-import.sh
```

Tests manuels complets : `tests/manual/README.md` (auth, paiement, résilience, SOAP, REST, gRPC); tests automatisés par module dans `src/test`, REST MockMvc, SOAP Spring WS, gRPC réel sur boucle locale, retry, Testcontainers PostgreSQL. Pour mettre à jour les contrats générés après déploiement : `bash scripts/export-contracts.sh`. Les tests de simulation `tests/gateway-mock` ne remplacent pas l'intégration réelle.

## Bonus et limites

Les trois bonus retenus (JWT à la Gateway, Pact et Testcontainers) sont documentés dans `docs/BONUS.md`. Les preuves IA reposent sur une estimation probabiliste, pas une certification. Les identifiants de test ne doivent pas être utilisés en production.

## Livrables

`services/` : un dossier par service. `api-gateway/`, `frontend/`, `contracts/`, `tests/`, `scripts/`, `docs/`. Le rapport, la soutenance et le dépôt Git sont traités ultérieurement. Voir `docs/ETAT_VALIDATION.md` pour distinguer les vérifications statiques des exécutions à effectuer.


### Navigation de l’interface

L’interface utilise des chemins History API sans fragment de routage. Nginx renvoie `index.html` pour les routes de l’interface, sans modifier les proxys `/api/` et `/ws`.

- Client : `/accueil`, `/catalogue`, `/catalogue/produits/{id}`, `/looks`, `/skincare`, `/makeup`, `/assistant`, `/beauty-scanner`, `/challenges`, `/favoris`, `/profil`, `/panier`, `/connexion`, `/inscription`.
- Administration : `/admin/produits`, `/admin/images`, `/admin/partenaires`, `/admin/utilisateurs`, `/admin/stock`, `/admin/commandes`, `/admin/commandes/{id}`, `/admin/challenges`, `/admin/profil`.
- Partenaire : `/partenaire/produits`, `/partenaire/images`, `/partenaire/stock`, `/partenaire/profil`.

`/admin` et `/partenaire` redirigent vers les produits de l’espace correspondant. `/backoffice` et les anciens liens hash sont acceptés pour compatibilité puis normalisés. Le rôle professionnel est vérifié via le serveur ; les autorisations JWT du Gateway et des services restent inchangées.
Le catalogue propose un tri prix/nom et des filtres combinables par catégorie, boutique et prix maximal ; la bibliothèque d’images reste disponible dans les espaces professionnels.

Validation de la logique des routes et des filtres : `cd frontend && npm ci && npm run test:navigation`.
