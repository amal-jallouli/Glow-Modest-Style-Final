#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
mkdir -p contracts/openapi/generated
for pair in profile-service:8081 catalog-service:8082 planner-service:8083 favorites-service:8085 partner-store-service:8086 glow-challenges-service:8094 api-gateway:8087; do
 name=${pair%:*}; port=${pair#*:}
 curl --fail --silent --show-error --max-time 60 "http://localhost:$port/v3/api-docs" > "contracts/openapi/generated/$name.json.tmp"
 python3 -m json.tool "contracts/openapi/generated/$name.json.tmp" > "contracts/openapi/generated/$name.json"
 rm "contracts/openapi/generated/$name.json.tmp"
done
curl -fsS --max-time 30 http://localhost:8086/ws/partnerStore.wsdl > contracts/soap/partner-store.wsdl.tmp
python3 - <<'PYXML'
from pathlib import Path
from xml.etree import ElementTree as E
p=Path('contracts/soap/partner-store.wsdl.tmp'); E.parse(p); p.replace('contracts/soap/partner-store.wsdl')
PYXML
