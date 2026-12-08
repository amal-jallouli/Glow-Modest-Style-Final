#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
catalog_sql() {
  docker compose exec -T catalog-db sh -c 'psql -X -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" "$@"' -- "$@"
}
stock_sql() {
  docker compose exec -T partner-store-db sh -c 'psql -X -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" "$@"' -- "$@"
}
echo "=== Migrations Flyway ==="
catalog_sql -c "SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;"
echo "=== Catalogue total et articles importés ==="
catalog_sql -c "SELECT partner_slug, COUNT(*) AS produits, COUNT(*) FILTER (WHERE image_url LIKE '/images/partner-catalog/%') AS articles_soa FROM products GROUP BY partner_slug ORDER BY partner_slug;"
catalog_sql -c "SELECT COUNT(*) AS total, COUNT(DISTINCT image_url) FILTER (WHERE image_url LIKE '/images/partner-catalog/%') AS images_soa_distinctes, COUNT(*) FILTER (WHERE partner_slug IS NULL OR btrim(partner_slug)='') AS sans_partenaire FROM products;"
echo "=== Stocks par partenaire ==="
stock_sql -c "SELECT partner_slug, COUNT(*) AS lignes_stock, SUM(quantity) AS quantite FROM stock_items GROUP BY partner_slug ORDER BY partner_slug;"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
catalog_sql -At -F '|' -c "SELECT id, partner_slug FROM products ORDER BY id;" > "$tmp/catalog"
stock_sql -At -F '|' -c "SELECT product_id, partner_slug, quantity FROM stock_items;" > "$tmp/stock"
python3 - "$tmp/catalog" "$tmp/stock" <<'PY'
import sys
catalog = [line.rstrip("\n").split("|") for line in open(sys.argv[1]) if line.strip()]
stock = {parts[0]: parts[1:] for line in open(sys.argv[2]) if line.strip() for parts in [line.rstrip("\n").split("|")]}
missing = [i for i, p in catalog if i not in stock]
mismatch = [i for i,p in catalog if i in stock and stock[i][0] != p]
print("Produits :", len(catalog))
print("Produits sans stock :", len(missing), missing)
print("Propriétaires de stock incohérents :", len(mismatch), mismatch)
if missing or mismatch:
    sys.exit(1)
PY
