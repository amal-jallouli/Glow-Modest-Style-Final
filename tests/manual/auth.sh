#!/usr/bin/env bash
set -euo pipefail
BASE=${BASE_URL:-http://localhost:3000}
read -rp 'Compte local (e-mail): ' EMAIL
read -rsp 'Mot de passe: ' PASSWORD;echo
export EMAIL PASSWORD
TMP=$(mktemp);chmod 600 "$TMP";trap 'rm -f "$TMP";unset PASSWORD EMAIL' EXIT
python3 -c 'import json,os;print(json.dumps({"email":os.environ["EMAIL"],"password":os.environ["PASSWORD"]}))' | curl -fsS --max-time 20 -H 'Content-Type: application/json' --data-binary @- "$BASE/api/v1/auth/login" > "$TMP"
TOKEN=$(python3 -c 'import json,sys;d=json.load(open(sys.argv[1]));print(d["token"])' "$TMP")
curl -fsS --max-time 20 -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/auth/me" | python3 -m json.tool
