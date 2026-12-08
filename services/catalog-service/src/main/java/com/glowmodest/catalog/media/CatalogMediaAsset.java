package com.glowmodest.catalog.media;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "catalog_media_assets")
public class CatalogMediaAsset {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "asset_key", nullable = false, unique = true, length = 140)
    private String assetKey;

    @Column(nullable = false, length = 180)
    private String label;

    @Column(name = "original_name", nullable = false, length = 255)
    private String originalName;

    @Column(nullable = false, length = 40)
    private String category;

    @Column(name = "partner_slug", nullable = false, length = 80)
    private String partnerSlug;

    @Column(name = "image_url", nullable = false, length = 1000)
    private String imageUrl;

    protected CatalogMediaAsset() { }

    public CatalogMediaAsset(String key, String label, String originalName, String category, String partnerSlug, String imageUrl) {
        this.assetKey=key; this.label=label; this.originalName=originalName; this.category=category; this.partnerSlug=partnerSlug; this.imageUrl=imageUrl;
    }

    public Long getId() { return id; }
    public String getAssetKey() { return assetKey; }
    public String getLabel() { return label; }
    public String getOriginalName() { return originalName; }
    public String getCategory() { return category; }
    public String getPartnerSlug() { return partnerSlug; }
    public String getImageUrl() { return imageUrl; }
}
