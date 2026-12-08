#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
BASE=${BASE_URL:-http://localhost:3000}
source tests/manual/jwt-login.sh
for path in /api/v1/catalog/products /api/v1/catalog/looks /api/v1/catalog/routines /api/v1/catalog/media-assets /api/v1/auth/public/partners; do
 echo "GET $path"
 response=$(curl -fsS --max-time 40 "$BASE$path") || { echo "FAILED $path"; exit 1; }
 printf '%s\n' "$response" | python3 -c 'import json,sys;x=json.load(sys.stdin);print("OK", "count="+str(len(x)) if isinstance(x,list) else "total="+str(x.get("totalElements","n/a")))'
done
login_role CLIENT
response=$(curl -fsS --max-time 40 -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/challenges?userId=profile-$USER_ID")
printf '%s\n' "$response" | python3 -c 'import json,sys;print("Challenges OK count="+str(len(json.load(sys.stdin))))'
curl -fsS --max-time 40 "$BASE/api/v1/catalog/products/1" | python3 -m json.tool
code=$(curl -sS --max-time 20 -H "Authorization: Bearer $TOKEN" -o /dev/null -w '%{http_code}' "$BASE/api/v1/challenges")
[ "$code" = 400 ] || { echo "Expected 400, got $code"; exit 1; }
echo 'Required parameter validation: OK (400)'
code=$(curl -sS --max-time 20 -o /dev/null -w '%{http_code}' "$BASE/api/v1/admin/challenges/participations")
[ "$code" = 401 ] || { echo "Expected 401, got $code"; exit 1; }
echo 'Protected admin endpoint: OK (401)'
unset TOKEN
echo 'ALL REST TESTS PASSED'
