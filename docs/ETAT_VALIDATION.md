# État de validation de la livraison SOA

Périmètre : parties I (critères 1–7), II (livrables techniques), III (nettoyage), IV (JWT Gateway, Pact et Testcontainers). Les versions technologiques existantes sont conservées. Rapport, soutenance et création du dépôt Git reportés.

## Vérifications effectuées avant emballage
- Analyse syntaxique JDK 21 (parse uniquement) de 168 fichiers Java : aucune erreur de syntaxe.
- Analyse syntaxique TypeScript de 43 fichiers : aucune erreur de syntaxe. Ce contrôle ne remplace pas `tsc --noEmit`.
- Lecture des YAML, JSON, POM XML, WSDL et validation du schéma XSD.
- 17 services Compose avec healthchecks, absence de cycle dans les dépendances déclarées.
- Les migrations Flyway existantes V1 à V10 et les 136 images SOA sont inchangées octet pour octet.
- Scripts Bash vérifiés par `bash -n`, aucun `.env` réel ni fichier `.bak` dans le livrable.

## Corrections apportées
- Deuxième opération SOAP GetProductStock : XSD modifié avant le code, classes JAXB, endpoint, instantané WSDL, test d'intégration Spring WS et scénario manuel.
- Routes publiques REST v1 et frontend adapté avec compatibilité des anciennes routes; contrats statiques enrichis; export Springdoc/WSDL après démarrage.
- Resilience4j retry effectif (3 tentatives maximum, 300/600 ms de backoff, deadline gRPC) et test de reprise; repli métier existant Planner conservé.
- Actuator sur tous les composants Java et healthchecks de readiness Compose; mots de passe PostgreSQL injectés depuis `.env`, scripts de préparation/adoption de configuration, timeouts ajoutés aux clients identifiés.
- README, schéma, ports, scripts de test manuels réels, exclusions Git/Docker, suppression des anciens dumps et guides obsolètes.
- Bonus retenus : JWT Gateway, Pact et Testcontainers. Testcontainers validé; JWT Gateway et Pact à retester.

## À vérifier sur environnement réel
- Compilation Maven complète (y compris nouvelles dépendances), `npm ci && npm run build`, tests Maven unitaires/intégration et démarrage complet sur installation neuve. Aucun Docker ni Maven n'est disponible pendant cette préparation; la résolution DNS de Maven Central a échoué. Ne pas présenter les tests statiques comme des tests d'intégration réussis.
- Vérifier que la totalité des routes et timeouts correspondent au runtime; exporter les spécifications OpenAPI générées et le WSDL dynamique et les comparer aux contrats statiques (certains DTO complexes Gateway restent décrits de façon synthétique).
- Démontrer les deux SOAP, les appels gRPC unaires/streaming, l'absence de fuite d'autorisations, le retry et le repli sous panne réelle, les parcours commandes, stocks et coupons.
- Tester JWT à la Gateway et Pact Consumer/Provider; conserver les preuves Testcontainers. Ne pas revendiquer un bonus non démontré.
- Revoir ensuite les secrets déjà exposés dans les anciennes archives, l'historique Git et l'accès enseignant, le rapport, la soutenance.

La livraison ne contient pas les données courantes du PC : conserver les volumes et le `.env` existants pour une mise à jour locale. Le démarrage neuf nécessite une préparation initiale de `.env` par le script. Le modèle Gemini nécessite une clé active.
