-- Association optionnelle d'un produit à une boutique partenaire.
-- Les anciens produits restent inchangés (partner_slug = NULL).
ALTER TABLE products ADD COLUMN partner_slug VARCHAR(80);
CREATE INDEX idx_products_partner_slug ON products(partner_slug);
