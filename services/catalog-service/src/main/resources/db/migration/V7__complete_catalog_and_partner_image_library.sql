-- Complete the shared catalogue with the 27 reference products that were present in the
-- frontend and partner stock initializer but missing from the original V3 database seed.
-- Existing rows are never overwritten: products created/edited by staff remain unchanged.
INSERT INTO products (id, name, description, category, brand, price, currency, image_url, partner_slug)
VALUES
 (16, 'Hijab jersey gris perle', 'Jersey doux · Gris perle', 'HIJAB', 'Glow & Modest', 19.00, 'TND', '/images/products/hijab-jersey-gris-perle.jpg', 'lune-modeste'),
 (17, 'Sweat long oversize beige', 'Molleton doux · Coupe longue · Beige', 'TOP', 'Glow & Modest', 59.00, 'TND', '/images/products/sweat-long-oversize-beige.jpg', 'lune-modeste'),
 (18, 'Jean large brut', 'Coupe wide leg · Denim brut', 'BOTTOM', 'Glow & Modest', 69.00, 'TND', '/images/products/jean-large-brut.jpg', 'lune-modeste'),
 (19, 'Tote bag en toile écru', 'Toile de coton · Écru', 'BAG', 'Glow & Modest', 25.00, 'TND', '/images/products/tote-bag-toile-ecru.jpg', 'atelier-nova'),
 (20, 'Hijab mousseline bleu marine', 'Mousseline légère · Bleu marine', 'HIJAB', 'Glow & Modest', 22.00, 'TND', '/images/products/hijab-mousseline-bleu-marine.jpg', 'lune-modeste'),
 (21, 'Blazer long noir', 'Coupe longue · Revers satiné · Noir', 'TOP', 'Glow & Modest', 119.00, 'TND', '/images/products/blazer-long-noir.jpg', 'lune-modeste'),
 (22, 'Chemise longue blanche', 'Coupe tunique · Blanc', 'TOP', 'Glow & Modest', 65.00, 'TND', '/images/products/chemise-longue-blanche.jpg', 'lune-modeste'),
 (23, 'Pantalon tailleur noir', 'Coupe droite · Noir', 'BOTTOM', 'Glow & Modest', 75.00, 'TND', '/images/products/pantalon-tailleur-noir.jpg', 'lune-modeste'),
 (24, 'Sac cabas en cuir camel', 'Cuir lisse · Camel', 'BAG', 'Glow & Modest', 89.00, 'TND', '/images/products/sac-cabas-cuir-camel.jpg', 'atelier-nova'),
 (25, 'Hijab modal rose poudré', 'Modal doux · Rose poudré', 'HIJAB', 'Glow & Modest', 21.00, 'TND', '/images/products/hijab-modal-rose-poudre.jpg', 'lune-modeste'),
 (26, 'Tunique en lin vert sauge', 'Lin léger · Vert sauge', 'TOP', 'Glow & Modest', 72.00, 'TND', '/images/products/tunique-lin-vert-sauge.jpg', 'lune-modeste'),
 (27, 'Jupe plissée longue beige', 'Plissé fluide · Beige', 'BOTTOM', 'Glow & Modest', 58.00, 'TND', '/images/products/jupe-plissee-longue-beige.jpg', 'lune-modeste'),
 (28, 'Sac bandoulière rose', 'Daim · Chaîne argentée · Rose', 'BAG', 'Glow & Modest', 49.00, 'TND', '/images/products/sac-bandouliere-rose.jpg', 'atelier-nova'),
 (29, 'Hijab satin doré', 'Satin lumineux · Doré champagne', 'HIJAB', 'Glow & Modest', 32.00, 'TND', '/images/products/hijab-satin-dore.jpg', 'lune-modeste'),
 (30, 'Robe de soirée vert émeraude', 'Paillettes · Vert émeraude', 'DRESS', 'Glow & Modest', 159.00, 'TND', '/images/products/robe-soiree-vert-emeraude.jpg', 'atelier-nova'),
 (31, 'Abaya brodée noire', 'Broderies ton sur ton · Noir', 'DRESS', 'Glow & Modest', 139.00, 'TND', '/images/products/abaya-brodee-noire.jpg', 'atelier-nova'),
 (32, 'Pochette de soirée dorée', 'Strass · Chaîne dorée', 'BAG', 'Glow & Modest', 55.00, 'TND', '/images/products/pochette-soiree-doree.jpg', 'atelier-nova'),
 (33, 'Gel nettoyant doux', 'Nettoie et purifie · 150 ml', 'SKINCARE', 'Glow & Modest', 24.00, 'TND', '/images/products/gel-nettoyant-doux.jpg', 'maison-eclat'),
 (34, 'Lotion tonique', 'Tonifie et clarifie · 250 ml', 'SKINCARE', 'Glow & Modest', 21.00, 'TND', '/images/products/lotion-tonique.jpg', 'maison-eclat'),
 (35, 'Crème solaire SPF 50', 'Très haute protection · 50 ml', 'SKINCARE', 'Glow & Modest', 39.00, 'TND', '/images/products/creme-solaire-spf50.jpg', 'maison-eclat'),
 (36, 'Contour des yeux', 'Soin illuminateur · 15 ml', 'SKINCARE', 'Glow & Modest', 45.00, 'TND', '/images/products/contour-des-yeux.jpg', 'maison-eclat'),
 (37, 'Masque hydratant', 'Masque de nuit · 100 ml', 'SKINCARE', 'Glow & Modest', 36.00, 'TND', '/images/products/masque-hydratant.jpg', 'maison-eclat'),
 (38, 'Fond de teint fluide', 'Fini mat · Tenue 24 h', 'MAKEUP', 'Glow & Modest', 48.00, 'TND', '/images/products/fond-de-teint-fluide.jpg', 'maison-eclat'),
 (39, 'Correcteur anticernes', 'Couvrance modulable · Applicateur éponge', 'MAKEUP', 'Glow & Modest', 29.00, 'TND', '/images/products/correcteur-anticernes.jpg', 'maison-eclat'),
 (40, 'Rouge à lèvres nude', 'Fini satiné · Nude rosé', 'MAKEUP', 'Glow & Modest', 27.00, 'TND', '/images/products/rouge-a-levres-nude.jpg', 'maison-eclat'),
 (41, 'Palette de fards à paupières', '18 teintes · Mat et pailleté', 'MAKEUP', 'Glow & Modest', 42.00, 'TND', '/images/products/palette-fards-paupieres.jpg', 'maison-eclat'),
 (42, 'Eyeliner noir', 'Pointe feutre · Noir intense', 'MAKEUP', 'Glow & Modest', 18.00, 'TND', '/images/products/eyeliner-noir.jpg', 'maison-eclat')
ON CONFLICT (id) DO NOTHING;

-- Use product-specific images for the original 15 seeded products so the database
-- becomes the source of truth for both the customer catalogue and professional views.
UPDATE products SET image_url = CASE id
 WHEN 1 THEN '/images/products/hijab-chiffon-nude.jpg'
 WHEN 2 THEN '/images/products/serum-hydratant.jpg'
 WHEN 3 THEN '/images/products/gloss-rose-nude.jpg'
 WHEN 4 THEN '/images/products/pantalon-fluide-taupe.jpg'
 WHEN 5 THEN '/images/products/hijab-satin-moka.jpg'
 WHEN 6 THEN '/images/products/creme-hydratante.jpg'
 WHEN 7 THEN '/images/products/blush-rose-peche.jpg'
 WHEN 8 THEN '/images/products/chemise-oversize-creme.jpg'
 WHEN 9 THEN '/images/products/cardigan-lilas.jpg'
 WHEN 10 THEN '/images/products/sac-minimaliste.jpg'
 WHEN 11 THEN '/images/products/epingles-hijab.jpg'
 WHEN 12 THEN '/images/products/mascara-definition.jpg'
 WHEN 13 THEN '/images/products/abaya-fluide-beige.jpg'
 WHEN 14 THEN '/images/products/robe-longue-rose-poudre.jpg'
 WHEN 15 THEN '/images/products/hijab-leger-ivoire.jpg'
 ELSE image_url END
WHERE id BETWEEN 1 AND 15
  AND (image_url IS NULL OR btrim(image_url) = '');

-- One shared image library. partner_slug/category are source metadata only; every account can read and select every image.
CREATE TABLE catalog_media_assets (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    asset_key VARCHAR(140) NOT NULL UNIQUE,
    label VARCHAR(180) NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    category VARCHAR(40) NOT NULL,
    partner_slug VARCHAR(80) NOT NULL,
    image_url VARCHAR(1000) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_catalog_media_partner CHECK (partner_slug IN ('lune-modeste', 'atelier-nova', 'maison-eclat'))
);
CREATE INDEX idx_catalog_media_partner_category ON catalog_media_assets(partner_slug, category);

INSERT INTO catalog_media_assets (asset_key, label, original_name, category, partner_slug, image_url)
VALUES
 ('lune-modeste-hijab-001', 'Hijab importé 01', '4277011f90478e2c17c26b6a2b2f1eff.jpg', 'HIJAB', 'lune-modeste', '/images/partner-catalog/lune-modeste/hijab/hijab-001.jpg'),
 ('lune-modeste-hijab-002', 'Hijab importé 02', '602e0f055cf2f2f361d485fcb3c2392e.jpg', 'HIJAB', 'lune-modeste', '/images/partner-catalog/lune-modeste/hijab/hijab-002.jpg'),
 ('lune-modeste-hijab-003', 'Hijab importé 03', '6b1947f99c1197d712f8566891dea577.jpg', 'HIJAB', 'lune-modeste', '/images/partner-catalog/lune-modeste/hijab/hijab-003.jpg'),
 ('lune-modeste-hijab-004', 'Hijab importé 04', 'DSC01848.webp', 'HIJAB', 'lune-modeste', '/images/partner-catalog/lune-modeste/hijab/hijab-004.webp'),
 ('lune-modeste-hijab-005', 'Hijab importé 05', 'DSC04028-scaled.avif', 'HIJAB', 'lune-modeste', '/images/partner-catalog/lune-modeste/hijab/hijab-005.avif'),
 ('lune-modeste-hijab-006', 'Hijab importé 06', 'DSC09394.avif', 'HIJAB', 'lune-modeste', '/images/partner-catalog/lune-modeste/hijab/hijab-006.avif'),
 ('lune-modeste-hijab-007', 'Hijab importé 07', 'DSC_0736_copie_e0291b18-32d5-4c9e-b76b-8b7ab0e15182.webp', 'HIJAB', 'lune-modeste', '/images/partner-catalog/lune-modeste/hijab/hijab-007.webp'),
 ('lune-modeste-hijab-008', 'Hijab importé 08', 'DSC_7837-copie-scaled.webp', 'HIJAB', 'lune-modeste', '/images/partner-catalog/lune-modeste/hijab/hijab-008.webp'),
 ('lune-modeste-hijab-009', 'Hijab importé 09', 'IMG_0244.webp', 'HIJAB', 'lune-modeste', '/images/partner-catalog/lune-modeste/hijab/hijab-009.webp'),
 ('lune-modeste-hijab-010', 'Hijab importé 10', 'IMG_7677-scaled.webp', 'HIJAB', 'lune-modeste', '/images/partner-catalog/lune-modeste/hijab/hijab-010.webp'),
 ('lune-modeste-hijab-011', 'Hijab importé 11', 'OIP.webp', 'HIJAB', 'lune-modeste', '/images/partner-catalog/lune-modeste/hijab/hijab-011.webp'),
 ('lune-modeste-hijab-012', 'Hijab importé 12', 'd0758a46a82a4cd6c9dfff91a849de67.jpg', 'HIJAB', 'lune-modeste', '/images/partner-catalog/lune-modeste/hijab/hijab-012.jpg'),
 ('lune-modeste-hijab-013', 'Hijab importé 13', 'main-26158f5d.webp', 'HIJAB', 'lune-modeste', '/images/partner-catalog/lune-modeste/hijab/hijab-013.webp'),
 ('lune-modeste-hijab-014', 'Hijab importé 14', 'main-7e509d36.webp', 'HIJAB', 'lune-modeste', '/images/partner-catalog/lune-modeste/hijab/hijab-014.webp'),
 ('lune-modeste-hijab-015', 'Hijab importé 15', 'main-ce23545f.webp', 'HIJAB', 'lune-modeste', '/images/partner-catalog/lune-modeste/hijab/hijab-015.webp'),
 ('lune-modeste-hijab-016', 'Hijab importé 16', 'main-cf13e4cd.webp', 'HIJAB', 'lune-modeste', '/images/partner-catalog/lune-modeste/hijab/hijab-016.webp'),
 ('lune-modeste-pantalons-001', 'Pantalon importé 01', '0ed31be3644be50d23f7dcd31db0fc6a.jpg', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-001.jpg'),
 ('lune-modeste-pantalons-002', 'Pantalon importé 02', '1984350e61e8e5ce2f3ad71b8ca51c7a.jpg', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-002.jpg'),
 ('lune-modeste-pantalons-003', 'Pantalon importé 03', '46e43c0964e6a873075fcb49f8b28c03.jpg', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-003.jpg'),
 ('lune-modeste-pantalons-004', 'Pantalon importé 04', '47c9f3ae2d58dfb5738845a9f3e3294d.jpg', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-004.jpg'),
 ('lune-modeste-pantalons-005', 'Pantalon importé 05', '4980713507a8e92dff484aded8f1bce2.jpg', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-005.jpg'),
 ('lune-modeste-pantalons-006', 'Pantalon importé 06', '4accaf7d602472d5ed2581051afc6426.jpg', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-006.jpg'),
 ('lune-modeste-pantalons-007', 'Pantalon importé 07', '4c684fa07bbdb2cc1b05eaa6390c9b19.jpg', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-007.jpg'),
 ('lune-modeste-pantalons-008', 'Pantalon importé 08', '52fa06cd92d874dc24b743c7b197ddae.jpg', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-008.jpg'),
 ('lune-modeste-pantalons-009', 'Pantalon importé 09', '7b09fe43db3c962078ccb8d714b184f8.jpg', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-009.jpg'),
 ('lune-modeste-pantalons-010', 'Pantalon importé 10', '8415d9531160ab09a493baada3022fad.jpg', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-010.jpg'),
 ('lune-modeste-pantalons-011', 'Pantalon importé 11', 'b5f0086a7c7fadf1329307ab8baf2a9e.jpg', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-011.jpg'),
 ('lune-modeste-pantalons-012', 'Pantalon importé 12', 'c35d4a3af0e11f1484e3eb4c1871ec75.jpg', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-012.jpg'),
 ('lune-modeste-pantalons-013', 'Pantalon importé 13', 'd827755b56150dfc8c76bc112bf06943.jpg', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-013.jpg'),
 ('lune-modeste-pantalons-014', 'Pantalon importé 14', 'df0907ae8e07cbf51ac6b056ee630c6d.jpg', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-014.jpg'),
 ('lune-modeste-pantalons-015', 'Pantalon importé 15', 't#U00e9l#U00e9charger (1).png', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-015.png'),
 ('lune-modeste-pantalons-016', 'Pantalon importé 16', 't#U00e9l#U00e9charger (2).png', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-016.png'),
 ('lune-modeste-pantalons-017', 'Pantalon importé 17', 't#U00e9l#U00e9charger.png', 'BOTTOM', 'lune-modeste', '/images/partner-catalog/lune-modeste/pantalons/pantalons-017.png'),
 ('lune-modeste-pulls-001', 'Pull / haut importé 01', '0df307f04ca36d28eb7dd4eb4ebfcadb.jpg', 'TOP', 'lune-modeste', '/images/partner-catalog/lune-modeste/pulls/pulls-001.jpg'),
 ('lune-modeste-pulls-002', 'Pull / haut importé 02', '311577f7e5084e5a93a85391e4b0bbd3.jpg', 'TOP', 'lune-modeste', '/images/partner-catalog/lune-modeste/pulls/pulls-002.jpg'),
 ('lune-modeste-pulls-003', 'Pull / haut importé 03', '48385658d4f7d0998df406043dd11084.jpg', 'TOP', 'lune-modeste', '/images/partner-catalog/lune-modeste/pulls/pulls-003.jpg'),
 ('lune-modeste-pulls-004', 'Pull / haut importé 04', '57e7c80cd0f9c783b625a3c3fd957389.jpg', 'TOP', 'lune-modeste', '/images/partner-catalog/lune-modeste/pulls/pulls-004.jpg'),
 ('lune-modeste-pulls-005', 'Pull / haut importé 05', '5a7f18d19e2b13f4dfb3f01ecbb97973.jpg', 'TOP', 'lune-modeste', '/images/partner-catalog/lune-modeste/pulls/pulls-005.jpg'),
 ('lune-modeste-pulls-006', 'Pull / haut importé 06', '620104026afcbdc9fdd6e9b776fe4b48.jpg', 'TOP', 'lune-modeste', '/images/partner-catalog/lune-modeste/pulls/pulls-006.jpg'),
 ('lune-modeste-pulls-007', 'Pull / haut importé 07', '7f42f09148956d29334dd613f98466fd.jpg', 'TOP', 'lune-modeste', '/images/partner-catalog/lune-modeste/pulls/pulls-007.jpg'),
 ('lune-modeste-pulls-008', 'Pull / haut importé 08', '914d4a947ae86a1e0c63dec31c8c4ac0.jpg', 'TOP', 'lune-modeste', '/images/partner-catalog/lune-modeste/pulls/pulls-008.jpg'),
 ('lune-modeste-pulls-009', 'Pull / haut importé 09', 'b80c7f7762f61ed2c7af1f2e1d27c9ca.jpg', 'TOP', 'lune-modeste', '/images/partner-catalog/lune-modeste/pulls/pulls-009.jpg'),
 ('lune-modeste-pulls-010', 'Pull / haut importé 10', 'd25523f34002807e13145efecb4317d8.jpg', 'TOP', 'lune-modeste', '/images/partner-catalog/lune-modeste/pulls/pulls-010.jpg'),
 ('lune-modeste-pulls-011', 'Pull / haut importé 11', 'fa9a3a8929e2a549498e89c09ff48d9a.jpg', 'TOP', 'lune-modeste', '/images/partner-catalog/lune-modeste/pulls/pulls-011.jpg'),
 ('lune-modeste-pulls-012', 'Pull / haut importé 12', 't#U00e9l#U00e9charger.png', 'TOP', 'lune-modeste', '/images/partner-catalog/lune-modeste/pulls/pulls-012.png'),
 ('atelier-nova-sacs-001', 'Sac / accessoire importé 01', 'sac1.jpg', 'BAG', 'atelier-nova', '/images/partner-catalog/atelier-nova/sacs/sacs-001.jpg'),
 ('atelier-nova-sacs-002', 'Sac / accessoire importé 02', 'sac10.jpg', 'BAG', 'atelier-nova', '/images/partner-catalog/atelier-nova/sacs/sacs-002.jpg'),
 ('atelier-nova-sacs-003', 'Sac / accessoire importé 03', 'sac11.jpg', 'BAG', 'atelier-nova', '/images/partner-catalog/atelier-nova/sacs/sacs-003.jpg'),
 ('atelier-nova-sacs-004', 'Sac / accessoire importé 04', 'sac12.jpg', 'BAG', 'atelier-nova', '/images/partner-catalog/atelier-nova/sacs/sacs-004.jpg'),
 ('atelier-nova-sacs-005', 'Sac / accessoire importé 05', 'sac13.jpg', 'BAG', 'atelier-nova', '/images/partner-catalog/atelier-nova/sacs/sacs-005.jpg'),
 ('atelier-nova-sacs-006', 'Sac / accessoire importé 06', 'sac14.jpg', 'BAG', 'atelier-nova', '/images/partner-catalog/atelier-nova/sacs/sacs-006.jpg'),
 ('atelier-nova-sacs-007', 'Sac / accessoire importé 07', 'sac15.jpg', 'BAG', 'atelier-nova', '/images/partner-catalog/atelier-nova/sacs/sacs-007.jpg'),
 ('atelier-nova-sacs-008', 'Sac / accessoire importé 08', 'sac2.jpg', 'BAG', 'atelier-nova', '/images/partner-catalog/atelier-nova/sacs/sacs-008.jpg'),
 ('atelier-nova-sacs-009', 'Sac / accessoire importé 09', 'sac3.jpg', 'BAG', 'atelier-nova', '/images/partner-catalog/atelier-nova/sacs/sacs-009.jpg'),
 ('atelier-nova-sacs-010', 'Sac / accessoire importé 10', 'sac4.jpg', 'BAG', 'atelier-nova', '/images/partner-catalog/atelier-nova/sacs/sacs-010.jpg'),
 ('atelier-nova-sacs-011', 'Sac / accessoire importé 11', 'sac5.jpg', 'BAG', 'atelier-nova', '/images/partner-catalog/atelier-nova/sacs/sacs-011.jpg'),
 ('atelier-nova-sacs-012', 'Sac / accessoire importé 12', 'sac6.jpg', 'BAG', 'atelier-nova', '/images/partner-catalog/atelier-nova/sacs/sacs-012.jpg'),
 ('atelier-nova-sacs-013', 'Sac / accessoire importé 13', 'sac7.jpg', 'BAG', 'atelier-nova', '/images/partner-catalog/atelier-nova/sacs/sacs-013.jpg'),
 ('atelier-nova-sacs-014', 'Sac / accessoire importé 14', 'sac8.jpg', 'BAG', 'atelier-nova', '/images/partner-catalog/atelier-nova/sacs/sacs-014.jpg'),
 ('atelier-nova-sacs-015', 'Sac / accessoire importé 15', 'sac9.jpg', 'BAG', 'atelier-nova', '/images/partner-catalog/atelier-nova/sacs/sacs-015.jpg'),
 ('atelier-nova-total-looks-001', 'Total look importé 01', '20509a4d0f5088f617f8c6601beead89.jpg', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-001.jpg'),
 ('atelier-nova-total-looks-002', 'Total look importé 02', '215c14f0b1e9a837ab5b16856f87c0b3.jpg', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-002.jpg'),
 ('atelier-nova-total-looks-003', 'Total look importé 03', '36dc2f583d3908dc322a1c829eeb5648.jpg', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-003.jpg'),
 ('atelier-nova-total-looks-004', 'Total look importé 04', '6ce79320facb5aa63d846f9cb0caa75f.jpg', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-004.jpg'),
 ('atelier-nova-total-looks-005', 'Total look importé 05', '78f7e2d91835cbf9a55156d700d033f4.jpg', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-005.jpg'),
 ('atelier-nova-total-looks-006', 'Total look importé 06', '7d78b1fac91089ca52cb0ef94165a387.jpg', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-006.jpg'),
 ('atelier-nova-total-looks-007', 'Total look importé 07', '90e8be41937c92bdfcda969a41fd6902.jpg', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-007.jpg'),
 ('atelier-nova-total-looks-008', 'Total look importé 08', '9fec9c76cf81acc58971205cdc157780.jpg', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-008.jpg'),
 ('atelier-nova-total-looks-009', 'Total look importé 09', 'a426d8c0b94543bab26b1885ff08e6aa.jpg', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-009.jpg'),
 ('atelier-nova-total-looks-010', 'Total look importé 10', 'a7b77d7c5bc82349c5d23a56cccdb3d3.jpg', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-010.jpg'),
 ('atelier-nova-total-looks-011', 'Total look importé 11', 'bb11606c1d4e4d9671b8f0b7df7a1fdf.jpg', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-011.jpg'),
 ('atelier-nova-total-looks-012', 'Total look importé 12', 'c3e489f9e6aaeaba6566a099e3e525b3.jpg', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-012.jpg'),
 ('atelier-nova-total-looks-013', 'Total look importé 13', 'c6393910b04f09c1d201d9090c641f3d.jpg', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-013.jpg'),
 ('atelier-nova-total-looks-014', 'Total look importé 14', 'e103118110fe194b583d629a219d8674.jpg', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-014.jpg'),
 ('atelier-nova-total-looks-015', 'Total look importé 15', 'f98596dfb1b651d70d20976c75ab9d31.jpg', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-015.jpg'),
 ('atelier-nova-total-looks-016', 'Total look importé 16', 't#U00e9l#U00e9charger (1).png', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-016.png'),
 ('atelier-nova-total-looks-017', 'Total look importé 17', 't#U00e9l#U00e9charger (2).png', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-017.png'),
 ('atelier-nova-total-looks-018', 'Total look importé 18', 't#U00e9l#U00e9charger.png', 'DRESS', 'atelier-nova', '/images/partner-catalog/atelier-nova/total-looks/total-looks-018.png'),
 ('maison-eclat-makeup-001', 'Makeup importé 01', '0798d29a86c16b5c7a8257dfd84000d4.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-001.jpg'),
 ('maison-eclat-makeup-002', 'Makeup importé 02', '0869e3f0f456dcb80463987516c85dfe.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-002.jpg'),
 ('maison-eclat-makeup-003', 'Makeup importé 03', '1025f2996fd8b226ff4aa7e3ab63aa86.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-003.jpg'),
 ('maison-eclat-makeup-004', 'Makeup importé 04', '209a923d2e007a403d1e4bd5c99f7033.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-004.jpg'),
 ('maison-eclat-makeup-005', 'Makeup importé 05', '24a34217fe03554f9a1ae07d34c1bfc3.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-005.jpg'),
 ('maison-eclat-makeup-006', 'Makeup importé 06', '283e20f789bfdc81886ad048b964f938.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-006.jpg'),
 ('maison-eclat-makeup-007', 'Makeup importé 07', '3ea4e57cc535cb30499fcdb5fa0e6c22.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-007.jpg'),
 ('maison-eclat-makeup-008', 'Makeup importé 08', '40b17ebbd8a80acad548027ec542869b.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-008.jpg'),
 ('maison-eclat-makeup-009', 'Makeup importé 09', '44097c6d4751f42f5c2c1cea5466a9a7.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-009.jpg'),
 ('maison-eclat-makeup-010', 'Makeup importé 10', '45cfaa9d491f3bc290d1511b90a3b3ad.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-010.jpg'),
 ('maison-eclat-makeup-011', 'Makeup importé 11', '4e94c292c1147b6065b97438e366c8d1.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-011.jpg'),
 ('maison-eclat-makeup-012', 'Makeup importé 12', '52862cf1506eb2882b28bcd74b98cc88.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-012.jpg'),
 ('maison-eclat-makeup-013', 'Makeup importé 13', '5c21b2c0846d58f68a4e8232714661fd.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-013.jpg'),
 ('maison-eclat-makeup-014', 'Makeup importé 14', '68c2396538f2c7f7b0101738dbf50025.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-014.jpg'),
 ('maison-eclat-makeup-015', 'Makeup importé 15', '69038b59fdff745e4863da941a21a0f4.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-015.jpg'),
 ('maison-eclat-makeup-016', 'Makeup importé 16', '6c47eaa6a7898c8cea8e16263b5b71e3.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-016.jpg'),
 ('maison-eclat-makeup-017', 'Makeup importé 17', '778c86a46753a7f756557cd40f9ec3ba.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-017.jpg'),
 ('maison-eclat-makeup-018', 'Makeup importé 18', '8f464d5de6d91453e984881a3a07dbdb.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-018.jpg'),
 ('maison-eclat-makeup-019', 'Makeup importé 19', '924172f3081de9fc7f2e25bcc728a61c.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-019.jpg'),
 ('maison-eclat-makeup-020', 'Makeup importé 20', 'a1ae129ee573e1d151387e05445a56c5.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-020.jpg'),
 ('maison-eclat-makeup-021', 'Makeup importé 21', 'a519709a21e469bd3d4618e2a6263ee5.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-021.jpg'),
 ('maison-eclat-makeup-022', 'Makeup importé 22', 'a848fa49d07ef87d6fb64f2256582819.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-022.jpg'),
 ('maison-eclat-makeup-023', 'Makeup importé 23', 'ab7610d594e6cedd8c590c60efe11c08.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-023.jpg'),
 ('maison-eclat-makeup-024', 'Makeup importé 24', 'b384bcd9a7dff8d6d822e0fcef18048d.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-024.jpg'),
 ('maison-eclat-makeup-025', 'Makeup importé 25', 'c4ed4c887f19c2a2a28ed36426c45ff8.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-025.jpg'),
 ('maison-eclat-makeup-026', 'Makeup importé 26', 'd03a6c01afbdf106e03aa1c1dea6034a.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-026.jpg'),
 ('maison-eclat-makeup-027', 'Makeup importé 27', 'd6f493b171977b7d53b5dae1d298e6eb.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-027.jpg'),
 ('maison-eclat-makeup-028', 'Makeup importé 28', 'e8ed2f3f702c08306cde258ddf60bff6.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-028.jpg'),
 ('maison-eclat-makeup-029', 'Makeup importé 29', 'e8f70243169b33f36745a2509c6a41a3.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-029.jpg'),
 ('maison-eclat-makeup-030', 'Makeup importé 30', 'fa0a9a2dd78574e65397fb27b21c719e.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-030.jpg'),
 ('maison-eclat-makeup-031', 'Makeup importé 31', 'faf6c9e0d076fa5b11505f8e6908813e.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-031.jpg'),
 ('maison-eclat-makeup-032', 'Makeup importé 32', 'fb543907ca76bad97915e893d1caad3c.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-032.jpg'),
 ('maison-eclat-makeup-033', 'Makeup importé 33', 'lip gloss.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-033.jpg'),
 ('maison-eclat-makeup-034', 'Makeup importé 34', 'lipstick1.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-034.jpg'),
 ('maison-eclat-makeup-035', 'Makeup importé 35', 'masscara.jpg', 'MAKEUP', 'maison-eclat', '/images/partner-catalog/maison-eclat/makeup/makeup-035.jpg'),
 ('maison-eclat-skincare-001', 'Skincare importé 01', '101b108d0644db1152418ada97ff6dff.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-001.jpg'),
 ('maison-eclat-skincare-002', 'Skincare importé 02', '114a8f1a1703873f9a486dcf810a9cd6.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-002.jpg'),
 ('maison-eclat-skincare-003', 'Skincare importé 03', '2d07073f956ba3cb1710cd90a4b296e3.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-003.jpg'),
 ('maison-eclat-skincare-004', 'Skincare importé 04', '45b2653610e4cc923d21a15bc9ee4af4.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-004.jpg'),
 ('maison-eclat-skincare-005', 'Skincare importé 05', '4bdbf2841d7fcc439587c2b98b40c1e1.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-005.jpg'),
 ('maison-eclat-skincare-006', 'Skincare importé 06', '5a8364acc3b6a4e55c09eb5263c08987.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-006.jpg'),
 ('maison-eclat-skincare-007', 'Skincare importé 07', '622dfa17595019ac2f95c4189f7a3137.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-007.jpg'),
 ('maison-eclat-skincare-008', 'Skincare importé 08', '66a3c0c49fa2f7953062023c32f9f753.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-008.jpg'),
 ('maison-eclat-skincare-009', 'Skincare importé 09', '6ba1b46441f104bd0c927c805952460f.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-009.jpg'),
 ('maison-eclat-skincare-010', 'Skincare importé 10', '74aa9a6b7bb99da204341ede6168b8da.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-010.jpg'),
 ('maison-eclat-skincare-011', 'Skincare importé 11', '769f9d013a0bbc7f29787ce6f9334af3.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-011.jpg'),
 ('maison-eclat-skincare-012', 'Skincare importé 12', '83393a204d59b02613a41a5c623b01e1.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-012.jpg'),
 ('maison-eclat-skincare-013', 'Skincare importé 13', '96d6d4f0c7c4f7a716c83f78f1ba7bc6.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-013.jpg'),
 ('maison-eclat-skincare-014', 'Skincare importé 14', '97422c4aae42f2673f99a2363a5a11e2.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-014.jpg'),
 ('maison-eclat-skincare-015', 'Skincare importé 15', '9c01d0cc1ed98979001b1baecae2d80c.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-015.jpg'),
 ('maison-eclat-skincare-016', 'Skincare importé 16', 'b2924b81c31d1ee43bd3999c9ef9fed7.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-016.jpg'),
 ('maison-eclat-skincare-017', 'Skincare importé 17', 'b743d65d525e1af5a39ac7d2300f430a.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-017.jpg'),
 ('maison-eclat-skincare-018', 'Skincare importé 18', 'b77d4f223734fc4a20a6b13ccb9ab04a.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-018.jpg'),
 ('maison-eclat-skincare-019', 'Skincare importé 19', 'c10946c3d1a3927d2bc63646551cc172.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-019.jpg'),
 ('maison-eclat-skincare-020', 'Skincare importé 20', 'ce94e00676cf125742ad0f240ed736c9.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-020.jpg'),
 ('maison-eclat-skincare-021', 'Skincare importé 21', 'd0b295ee2df95dfc9dc54b0b3bf7bc0e.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-021.jpg'),
 ('maison-eclat-skincare-022', 'Skincare importé 22', 'ee5942fdac23a2268e419f6a97522ef4.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-022.jpg'),
 ('maison-eclat-skincare-023', 'Skincare importé 23', 'ef8f75d76b8477d59c230d96e2e1d42d.jpg', 'SKINCARE', 'maison-eclat', '/images/partner-catalog/maison-eclat/skincare/skincare-023.jpg')
ON CONFLICT (asset_key) DO NOTHING;

SELECT setval(pg_get_serial_sequence('products', 'id'), (SELECT COALESCE(MAX(id), 1) FROM products));
SELECT setval(pg_get_serial_sequence('catalog_media_assets', 'id'), (SELECT COALESCE(MAX(id), 1) FROM catalog_media_assets));
