-- Normalize original filenames for the imported SOA image library.
UPDATE catalog_media_assets
SET original_name = replace(original_name, 't#U00e9l#U00e9charger', 'télécharger')
WHERE original_name LIKE 't#U00e9l#U00e9charger%';
