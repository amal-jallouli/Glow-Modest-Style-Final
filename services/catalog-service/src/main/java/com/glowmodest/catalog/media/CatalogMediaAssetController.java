package com.glowmodest.catalog.media;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;

/**
 * Public read-only catalogue image library.
 * The partner/category fields describe where an image came from; they are not access restrictions.
 */
@RestController
@RequestMapping("/api/v1/media-assets")
public class CatalogMediaAssetController {
    private final CatalogMediaAssetRepository repository;

    private final JdbcTemplate jdbc;
    private final PartnerDirectory partners;
    public CatalogMediaAssetController(CatalogMediaAssetRepository repository, JdbcTemplate jdbc, PartnerDirectory partners) {
        this.repository = repository; this.jdbc = jdbc; this.partners = partners;
    }
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public MediaAssetResponse upload(@RequestParam("file") MultipartFile file, @RequestParam("label") String label,
        @RequestParam("category") String category, @RequestParam("partnerSlug") String partnerSlug) throws IOException {
        if (file.isEmpty() || file.getSize() > 4194304 || label.isBlank() || label.length()>180 ||
            !Set.of("HIJAB","TOP","BOTTOM","CLOTHING","BAG","ACCESSORY","DRESS","MAKEUP","SKINCARE").contains(category) ||
            !partnerSlug.matches("[a-z0-9]+(?:-[a-z0-9]+)*") || partnerSlug.length()>80)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Image, libellé, catégorie ou partenaire invalide (4 Mo maximum).");
        if (!partners.isActive(partnerSlug)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Partenaire inconnu ou inactif.");
        byte[] bytes = file.getBytes();
        String type;
        try (var stream = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (stream == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Image invalide.");
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Formats autorisés : JPEG et PNG.");
            var reader = readers.next();
            try {
                reader.setInput(stream, true, true);
                String format = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
                if (!Set.of("jpeg","jpg","png").contains(format) || (long)reader.getWidth(0)*reader.getHeight(0)>16000000L)
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"JPEG/PNG uniquement, 16 mégapixels maximum.");
                type = format.equals("png") ? "image/png" : "image/jpeg";
                reader.read(0);
            } finally { reader.dispose(); }
        } catch (IOException ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Image illisible.",ex); }
        String key = "upload-" + UUID.randomUUID();
        String original = java.util.Optional.ofNullable(file.getOriginalFilename()).orElse("image").replaceAll("[\\/]+", "_");
        if (original.length()>255) original=original.substring(0,255);
        var asset=repository.saveAndFlush(new CatalogMediaAsset(key,label.trim(),original,category,partnerSlug,"/api/catalog/media-assets/file/"+key));
        jdbc.update("INSERT INTO catalog_uploaded_images(asset_key,content_type,image_data) VALUES (?,?,?)",key,type,bytes);
        return MediaAssetResponse.from(asset);
    }
    @GetMapping("/file/{key}")
    public ResponseEntity<byte[]> image(@PathVariable("key") String key) {
        return jdbc.query("SELECT content_type,image_data FROM catalog_uploaded_images WHERE asset_key=?", (rs,n) -> ResponseEntity.ok().contentType(MediaType.parseMediaType(rs.getString(1))).header("X-Content-Type-Options","nosniff").body(rs.getBytes(2)),key)
            .stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Image introuvable."));
    }

    @GetMapping
    public List<MediaAssetResponse> list() {
        // Return the complete shared library to every account (and to the public catalogue).
        // No partner/category filter and no pagination limit are applied.
        return repository.findAllByOrderByPartnerSlugAscCategoryAscIdAsc()
                .stream().map(MediaAssetResponse::from).toList();
    }
}
