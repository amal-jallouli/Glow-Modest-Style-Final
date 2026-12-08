#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
# Use Maven with Java 21; services configured with Java 17 compile with release 17.
for service in api-gateway services/profile-service services/catalog-service services/favorites-feedback-service services/planner-service services/partner-store-service services/recommendation-service services/assistant-service services/beauty-scanner-service services/glow-challenges-service; do
 echo "=== $service ==="
 mvn -B -f "$service/pom.xml" verify
done
(cd frontend && npm ci && npm run build)
