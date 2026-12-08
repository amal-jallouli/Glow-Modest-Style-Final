#!/usr/bin/env bash
# Only a test account and stock may be used. Confirms one simulated payment and consumes one unit of stock.
set -euo pipefail
BASE=${BASE_URL:-http://localhost:3000}
read -rp 'E-mail de la cliente de test: ' EMAIL
read -rsp 'Mot de passe: ' PASSWORD;echo
read -rp 'ID produit réellement en stock: ' PRODUCT
read -rp 'Code promo facultatif: ' PROMO
read -rp 'Confirmer un paiement simulé qui décrémente le stock? [yes/N] ' ans
[ "$ans" = yes ] || exit 0
export EMAIL PASSWORD PRODUCT PROMO
TMP=$(mktemp -d);chmod 700 "$TMP";trap 'rm -rf "$TMP";unset PASSWORD EMAIL' EXIT
python3 -c 'import os,json;print(json.dumps({"email":os.environ["EMAIL"],"password":os.environ["PASSWORD"]}))' | curl -fsS --max-time 30 -H 'Content-Type: application/json' --data-binary @- "$BASE/api/v1/auth/login" > "$TMP/login"
TOKEN=$(python3 -c 'import json,sys;print(json.load(open(sys.argv[1]))["token"])' "$TMP/login")
USERID=$(python3 -c 'import json,sys;u=json.load(open(sys.argv[1]))["user"];assert u["role"]=="CLIENT";print("profile-"+str(u["id"]))' "$TMP/login")
python3 - "$TMP/login" <<'PYPAY' | curl -fsS --max-time 40 -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' --data-binary @- "$BASE/api/v1/partner-store/payments/initiate" > "$TMP/order"
import json,os,sys
u=json.load(open(sys.argv[1]))['user'];print(json.dumps(dict(userId='profile-'+str(u['id']),fullName=u['fullName'],email=u['email'],phone='22123456',deliveryAddress='Adresse de test',items=[dict(productId=int(os.environ['PRODUCT']),quantity=1)],promoCode=os.environ['PROMO'] or None)))
PYPAY
ORDER=$(python3 -c 'import json,sys;print(json.load(open(sys.argv[1]))["orderId"])' "$TMP/order")
curl -fsS --max-time 40 -H "Authorization: Bearer $TOKEN" -X POST "$BASE/api/v1/partner-store/payments/$ORDER/simulate-success?userId=$USERID" | python3 -c 'import json,sys;d=json.load(sys.stdin);print(json.dumps(d,indent=2));assert d["status"]=="PAID",d'
