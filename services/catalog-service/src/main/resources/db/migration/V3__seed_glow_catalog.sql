-- Catalogue initial Glow & Modest Style.
-- Les identifiants 1 à 15 sont fixés pour rester alignés avec les looks éditoriaux
-- du frontend et avec le stock initial du Partner Store (productId "1" à "15").
-- Les images sont servies par le frontend (dossier public/).
INSERT INTO products (id, name, description, category, brand, price, currency, image_url) VALUES
 (1,  'Hijab chiffon nude',        'Chiffon aérien · Beige rosé',        'HIJAB',     'Glow & Modest', 18.00, 'TND', '/glow-editorial.png'),
 (2,  'Sérum hydratant',           'Acide hyaluronique · 30 ml',         'SKINCARE',  'Glow & Modest', 32.00, 'TND', '/images/serum.jpg'),
 (3,  'Gloss rose nude',           'Fini lumineux · Rose doux',          'MAKEUP',    'Glow & Modest', 19.00, 'TND', '/images/makeup.jpg'),
 (4,  'Pantalon fluide taupe',     'Coupe ample · Taille haute',         'CLOTHING',  'Glow & Modest', 55.00, 'TND', '/images/clothes.jpg'),
 (5,  'Hijab satin moka',          'Satin soyeux · Moka',                'HIJAB',     'Glow & Modest', 22.00, 'TND', '/glow-editorial.png'),
 (6,  'Crème hydratante',          'Texture légère · 50 ml',             'SKINCARE',  'Glow & Modest', 28.00, 'TND', '/images/cream.jpg'),
 (7,  'Blush rose pêche',          'Poudre veloutée · Pêche',            'MAKEUP',    'Glow & Modest', 24.00, 'TND', '/images/makeup.jpg'),
 (8,  'Chemise oversize crème',    'Coton doux · Coupe modeste',         'CLOTHING',  'Glow & Modest', 48.00, 'TND', '/images/clothes.jpg'),
 (9,  'Cardigan lilas',            'Maille douce · Lilas',               'CLOTHING',  'Glow & Modest', 42.00, 'TND', '/images/clothes.jpg'),
 (10, 'Sac minimaliste',           'Format compact · Beige',             'ACCESSORY', 'Glow & Modest', 39.00, 'TND', '/images/bag.jpg'),
 (11, 'Épingles hijab',            'Lot de 6 · Finition dorée',          'ACCESSORY', 'Glow & Modest',  8.00, 'TND', '/glow-editorial.png'),
 (12, 'Mascara définition',        'Regard naturel · Noir intense',      'MAKEUP',    'Glow & Modest', 26.00, 'TND', '/images/makeup.jpg'),
 (13, 'Abaya fluide beige',        'Coupe ample · Beige sable',          'CLOTHING',  'Glow & Modest', 79.00, 'TND', '/illustrations/abaya.svg'),
 (14, 'Robe longue rose poudré',   'Ligne épurée · Rose poudré',         'CLOTHING',  'Glow & Modest', 89.00, 'TND', '/illustrations/dress.svg'),
 (15, 'Hijab léger ivoire',        'Voile léger · Ivoire',               'HIJAB',     'Glow & Modest', 20.00, 'TND', '/illustrations/hijab.svg')
ON CONFLICT (id) DO NOTHING;

-- Réaligne la séquence d'identité pour les produits créés ensuite via l'API.
SELECT setval(pg_get_serial_sequence('products', 'id'), (SELECT COALESCE(MAX(id), 1) FROM products));
