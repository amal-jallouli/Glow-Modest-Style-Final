CREATE TABLE IF NOT EXISTS catalog_uploaded_images (
    asset_key VARCHAR(140) PRIMARY KEY REFERENCES catalog_media_assets(asset_key) ON DELETE CASCADE,
    content_type VARCHAR(40) NOT NULL,
    image_data BYTEA NOT NULL CHECK (octet_length(image_data) <= 4194304)
);

ALTER TABLE catalog_media_assets DROP CONSTRAINT IF EXISTS chk_catalog_media_partner;
ALTER TABLE catalog_media_assets ADD CONSTRAINT chk_catalog_media_partner_slug CHECK (partner_slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$');
