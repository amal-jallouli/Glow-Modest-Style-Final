#!/usr/bin/env bash
set -euo pipefail
BASE=${BASE_URL:-http://localhost:8086}
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
TMP=$(mktemp -d);trap 'rm -rf "$TMP"' EXIT
curl -fsS --max-time 20 "$BASE/ws/partnerStore.wsdl" > "$TMP/wsdl.xml"
python3 - "$TMP/wsdl.xml" <<'PYXML'
import sys,xml.etree.ElementTree as E
r=E.parse(sys.argv[1]);ns={'w':'http://schemas.xmlsoap.org/wsdl/'}
ops={x.attrib['name'] for x in r.findall('.//w:portType/w:operation',ns)}
assert {'CheckAvailability','GetProductStock'} <= ops,ops
print('Generated WSDL:',ops)
PYXML
soap(){
  local tag=$1 content=$2 output=$3
  curl -sS --max-time 25 -o "$output" -w '%{http_code}' -H 'Content-Type: text/xml; charset=utf-8' --data-binary "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body><$tag xmlns=\"http://glowmodest.com/partner-store\">$content</$tag></soap:Body></soap:Envelope>" "$BASE/ws"
}
code=$(soap CheckAvailabilityRequest '<productId>1</productId><requestedQuantity>1</requestedQuantity>' "$TMP/check.xml");[ "$code" = 200 ];cat "$TMP/check.xml";echo
code=$(soap GetProductStockRequest '<productId>1</productId>' "$TMP/stock.xml");[ "$code" = 200 ];cat "$TMP/stock.xml";echo
code=$(soap GetProductStockRequest '<productId>missing-soa-test</productId>' "$TMP/fault.xml");[ "$code" = 500 ];grep -q 'Fault' "$TMP/fault.xml";echo 'SOAP Fault: OK'
