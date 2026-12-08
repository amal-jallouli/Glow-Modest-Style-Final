#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
BASE=${BASE_URL:-http://localhost:8087}
source tests/manual/jwt-login.sh
check() {
  local label="$1" expected="$2" actual; shift 2
  actual=$(curl -sS --max-time 30 -o /dev/null -w '%{http_code}' "$@")
  if [ "$actual" != "$expected" ]; then echo "FAIL $label: expected $expected, got $actual"; return 1; fi
  echo "OK $label ($actual)"
}
check 'Catalogue public' 200 "$BASE/api/v1/catalog/products"
check 'Absence JWT' 401 "$BASE/api/v1/auth/me"
check 'JWT invalide' 401 -H 'Authorization: Bearer fake.invalid.token' "$BASE/api/v1/auth/me"
login_role CLIENT
check 'JWT client valide' 200 -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/auth/me"
check 'Client et propre profil' 200 -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/profiles/$USER_ID"
OTHER=$((USER_ID+1000000))
check 'Client et autre profil' 403 -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/profiles/$OTHER"
check 'Client interdit stock pro' 403 -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/stock"
check 'Client interdit admin' 403 -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/auth/users"
check 'Favoris du client' 200 -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/favorites/users/$USER_ID"
check 'Favoris autre client' 403 -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/favorites/users/$OTHER"
check 'Challenges client' 200 -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/challenges?userId=profile-$USER_ID"
check 'Challenges autre client' 403 -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/challenges?userId=profile-$OTHER"
check 'Parametre requis' 400 -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/challenges"
BAD=$(TOKEN="$TOKEN" python3 -c 'import os;a,b,c=os.environ["TOKEN"].split(".");print(a+"."+b+"."+("B" if c[0]=="A" else "A")+c[1:])')
check 'Signature modifiee' 401 -H "Authorization: Bearer $BAD" "$BASE/api/v1/auth/me"
unset BAD TOKEN
login_role PARTNER
check 'Partenaire stock' 200 -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/stock"
check 'Partenaire interdit admin' 403 -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/auth/users"
unset TOKEN
login_role ADMIN
check 'Admin utilisateurs' 200 -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/auth/users"
check 'Admin stock' 200 -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/stock"
unset TOKEN
printf 'ALL JWT GATEWAY TESTS PASSED\n'
