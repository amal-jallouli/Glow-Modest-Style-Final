-- One purchasable product per imported image, in addition to existing products.
-- Demo prices in TND; staff can edit them. Keep all existing products and prices.
INSERT INTO products (name, description, category, brand, price, currency, image_url, partner_slug)
SELECT
    CASE a.category
        WHEN 'HIJAB' THEN 'Hijab'
        WHEN 'TOP' THEN 'Pull / haut'
        WHEN 'BOTTOM' THEN 'Pantalon'
        WHEN 'BAG' THEN 'Sac'
        WHEN 'DRESS' THEN 'Total look'
        WHEN 'MAKEUP' THEN 'Article maquillage'
        WHEN 'SKINCARE' THEN 'Soin visage'
        ELSE 'Article'
    END || ' - Modèle ' || right(a.asset_key, 3),
    'Article du catalogue partenaire. Référence : ' || a.asset_key,
    a.category, NULL,
    CASE a.category
        WHEN 'HIJAB' THEN 18 + (right(a.asset_key, 3)::int % 6) * 3
        WHEN 'TOP' THEN 39 + (right(a.asset_key, 3)::int % 7) * 5
        WHEN 'BOTTOM' THEN 45 + (right(a.asset_key, 3)::int % 7) * 5
        WHEN 'BAG' THEN 35 + (right(a.asset_key, 3)::int % 8) * 7
        WHEN 'DRESS' THEN 69 + (right(a.asset_key, 3)::int % 9) * 10
        WHEN 'MAKEUP' THEN 12 + (right(a.asset_key, 3)::int % 8) * 4
        WHEN 'SKINCARE' THEN 20 + (right(a.asset_key, 3)::int % 8) * 5
        ELSE 25
    END,
    'TND', a.image_url, a.partner_slug
FROM catalog_media_assets a
WHERE a.image_url LIKE '/images/partner-catalog/%'
  AND a.asset_key ~ '[0-9]{3}$'
  AND NOT EXISTS (SELECT 1 FROM products p WHERE p.image_url = a.image_url)
ORDER BY a.asset_key;

-- Repair only missing ownership (normally V6 already enforces it).
UPDATE products SET partner_slug = CASE
  WHEN upper(category) IN ('MAKEUP','SKINCARE') THEN 'maison-eclat'
  WHEN upper(category) IN ('BAG','ACCESSORY','DRESS') THEN 'atelier-nova'
  ELSE 'lune-modeste' END
WHERE partner_slug IS NULL OR btrim(partner_slug) = '';

-- Repair known generic pictures of the 15 original products only, preserving custom photos.
UPDATE products p SET image_url = v.new_url
FROM (VALUES
 (1, 'Hijab chiffon nude', '/glow-editorial.png', '/images/products/hijab-chiffon-nude.jpg'),
 (2, 'Sérum hydratant', '/images/serum.jpg', '/images/products/serum-hydratant.jpg'),
 (3, 'Gloss rose nude', '/images/makeup.jpg', '/images/products/gloss-rose-nude.jpg'),
 (4, 'Pantalon fluide taupe', '/images/clothes.jpg', '/images/products/pantalon-fluide-taupe.jpg'),
 (5, 'Hijab satin moka', '/glow-editorial.png', '/images/products/hijab-satin-moka.jpg'),
 (6, 'Crème hydratante', '/images/cream.jpg', '/images/products/creme-hydratante.jpg'),
 (7, 'Blush rose pêche', '/images/makeup.jpg', '/images/products/blush-rose-peche.jpg'),
 (8, 'Chemise oversize crème', '/images/clothes.jpg', '/images/products/chemise-oversize-creme.jpg'),
 (9, 'Cardigan lilas', '/images/clothes.jpg', '/images/products/cardigan-lilas.jpg'),
 (10, 'Sac minimaliste', '/images/bag.jpg', '/images/products/sac-minimaliste.jpg'),
 (11, 'Épingles hijab', '/glow-editorial.png', '/images/products/epingles-hijab.jpg'),
 (12, 'Mascara définition', '/images/makeup.jpg', '/images/products/mascara-definition.jpg'),
 (13, 'Abaya fluide beige', '/illustrations/abaya.svg', '/images/products/abaya-fluide-beige.jpg'),
 (14, 'Robe longue rose poudré', '/illustrations/dress.svg', '/images/products/robe-longue-rose-poudre.jpg'),
 (15, 'Hijab léger ivoire', '/illustrations/hijab.svg', '/images/products/hijab-leger-ivoire.jpg')
) AS v(id, name, old_url, new_url)
WHERE p.id = v.id AND p.name = v.name AND p.brand = 'Glow & Modest'
  AND (p.image_url IS NULL OR btrim(p.image_url) = '' OR p.image_url = v.old_url
       OR p.image_url IN ('/illustrations/chemise.svg','/illustrations/cardigan.svg') AND p.id IN (8,9));
