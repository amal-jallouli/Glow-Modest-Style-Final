-- Images dédiées pour la chemise et le cardigan (auparavant la photo générique du pantalon).
UPDATE products SET image_url = '/illustrations/chemise.svg'  WHERE id = 8 AND image_url = '/images/clothes.jpg';
UPDATE products SET image_url = '/illustrations/cardigan.svg' WHERE id = 9 AND image_url = '/images/clothes.jpg';
