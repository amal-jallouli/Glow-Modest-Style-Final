-- Chaque produit appartient à une seule boutique partenaire.
-- Répartition initiale déterministe pour les produits déjà présents.
UPDATE products
SET partner_slug = CASE
    WHEN upper(category) IN ('MAKEUP', 'SKINCARE') THEN 'maison-eclat'
    WHEN upper(category) IN ('BAG', 'ACCESSORY', 'DRESS') THEN 'atelier-nova'
    ELSE 'lune-modeste'
END
WHERE partner_slug IS NULL OR trim(partner_slug) = '';

ALTER TABLE products ALTER COLUMN partner_slug SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_products_partner_slug ON products(partner_slug);
