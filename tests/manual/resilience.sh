#!/usr/bin/env bash
# Mutating test: creates a new planner plan; temporarily stops ONLY Glow recommendation.
set -euo pipefail
cd "$(dirname "$0")/../.."
BASE=${BASE_URL:-http://localhost:3000}
source tests/manual/jwt-login.sh
login_role CLIENT
if [ -n "${PROFILE_ID:-}" ] && [ "$PROFILE_ID" != "$USER_ID" ]; then echo "PROFILE_ID must match the logged-in client"; exit 1; fi
PROFILE_ID=$USER_ID
read -rp 'Stop recommendation-service briefly and create a test plan? [yes/N] ' ans
[ "$ans" = yes ] || exit 0
trap 'docker compose start recommendation-service >/dev/null' EXIT
docker compose stop recommendation-service
curl -fsS --max-time 60 -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d "{\"profileId\":$PROFILE_ID,\"occasion\":\"DAILY\",\"budget\":150,\"includeRoutine\":false}" "$BASE/api/v1/plans/generate" | python3 -c 'import json,sys; d=json.load(sys.stdin); print(json.dumps(d,indent=2)); assert d["status"]=="PARTIAL",d'
docker compose logs --tail=100 planner-service | grep 'RECOMMENDATION_RETRY' || true
