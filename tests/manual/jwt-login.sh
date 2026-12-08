#!/usr/bin/env bash
# Source this file; BASE must be defined by caller. Never print a JWT.
login_role() {
  local expected="$1" email password response
  read -rp "E-mail ($expected): " email
  read -rsp 'Mot de passe: ' password; echo >&2
  response=$(EMAIL="$email" PASSWORD="$password" python3 -c 'import json,os;print(json.dumps({"email":os.environ["EMAIL"],"password":os.environ["PASSWORD"]}))' | curl -fsS --max-time 30 -H 'Content-Type: application/json' --data-binary @- "$BASE/api/v1/auth/login") || return 1
  unset password
  TOKEN=$(printf '%s' "$response" | python3 -c 'import json,sys;d=json.load(sys.stdin);assert d["user"]["role"]==sys.argv[1],"Wrong role";print(d["token"])' "$expected") || return 1
  USER_ID=$(printf '%s' "$response" | python3 -c 'import json,sys;print(json.load(sys.stdin)["user"]["id"])') || return 1
}
