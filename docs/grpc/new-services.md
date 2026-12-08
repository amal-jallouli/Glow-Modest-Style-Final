# Les trois microservices gRPC actifs

Les trois services sont indépendants de l'API Gateway REST. Ils communiquent en gRPC sur HTTP/2 et sont exposés sur des ports distincts. Le Gateway expose les routes REST ; il ne transforme pas automatiquement ces RPC en endpoints REST. Les contrats sont versionnés dans `contracts/grpc/` et copiés dans `src/main/proto/` des services concernés pour générer les stubs Java avec Maven.

| Microservice | gRPC | HTTP Actuator | Responsabilité |
|---|---:|---:|---|
| AI Assistant | `9091` | `8091` | Conseils style/beauté et réponses chat |
| Beauty Product Scanner | `9093` | `8093` | Analyse indicative d'ingrédients/code-barres |
| Glow Challenges | `9094` | `8094` | Défis hebdomadaires, points, badges et classement |

## Démarrage

Depuis la racine (le dossier qui contient `docker-compose.yml`) :

```bash
docker compose config --quiet
docker compose up --build -d assistant-service beauty-scanner-service challenges-db glow-challenges-service
docker compose ps
```

Pour tout démarrer, y compris les services déjà présents :

```bash
docker compose up --build -d
```

`grpcurl` doit être installé sur la machine. La réflexion gRPC est activée dans ces services, ce qui permet à grpcurl de découvrir les méthodes.

## AI Assistant

RPC unaire :

```bash
grpcurl -plaintext -d '{"userId":"user-1","message":"Je cherche une tenue avec un hijab beige"}' localhost:9091 glow.assistant.v1.GlowAssistantService/Chat
```

Server-streaming :

```bash
grpcurl -plaintext -d '{"userId":"user-1","message":"Propose un look élégant"}' localhost:9091 glow.assistant.v1.GlowAssistantService/StreamChat
```

## Beauty Product Scanner

Code-barres synthétique de démonstration :

```bash
grpcurl -plaintext -d '{"barcode":"3700000000017","skinType":"sensitive"}' localhost:9093 glow.beautyscanner.v1.BeautyScannerService/AnalyzeProduct
```

Ou liste INCI fournie par le client :

```bash
grpcurl -plaintext -d '{"productName":"My serum","ingredients":["Aqua","Glycerin","Parfum","Niacinamide"],"skinType":"sensitive"}' localhost:9093 glow.beautyscanner.v1.BeautyScannerService/AnalyzeProduct
```

Streaming ingrédient par ingrédient :

```bash
grpcurl -plaintext -d '{"ingredients":["Aqua","Glycerin","Parfum"]}' localhost:9093 glow.beautyscanner.v1.BeautyScannerService/StreamIngredientAnalysis
```

## Glow Challenges

Lister les défis de la semaine :

```bash
grpcurl -plaintext -d '{"userId":"user-1"}' localhost:9094 glow.challenges.v1.GlowChallengesService/ListActiveChallenges
```

Rejoindre un défi (remplacer l'identifiant par celui retourné) :

```bash
grpcurl -plaintext -d '{"userId":"user-1","challengeId":"beige-week-YYYY-Www"}' localhost:9094 glow.challenges.v1.GlowChallengesService/JoinChallenge
```

Enregistrer une progression de démonstration :

```bash
grpcurl -plaintext -d '{"userId":"user-1","challengeId":"beige-week-YYYY-Www","progressIncrement":1,"proofNote":"Look beige sauvegardé"}' localhost:9094 glow.challenges.v1.GlowChallengesService/SubmitProgress
```

Classement en server-streaming :

```bash
grpcurl -plaintext -d '{"limit":10}' localhost:9094 glow.challenges.v1.GlowChallengesService/StreamLeaderboard
```

Remplacer `YYYY-Www` par l'identifiant exact renvoyé par `ListActiveChallenges` pour la semaine courante.

## Limites actuelles

- AI Assistant : réponses générées par l'API Gemini (variable `GEMINI_API_KEY`), avec le profil, l'historique et le catalogue réel en contexte ; `StreamChat` relaie les fragments au fil de la génération. Sans clé, un moteur à règles local répond (`engine = RULE_BASED_FALLBACK`).
- Beauty Scanner : règles heuristiques et codes-barres fictifs de test ; pas de base produits externe, d'OCR/caméra ou de diagnostic dermatologique. Un score élevé ne signifie pas qu'un produit est garanti sûr.
- Glow Challenges : points et badges sont persistés dans PostgreSQL ; le contrôle de preuve doit être effectué par un service backend de confiance. Les échanges d'avantages (thèmes/promotions) ne sont pas encore implémentés.
