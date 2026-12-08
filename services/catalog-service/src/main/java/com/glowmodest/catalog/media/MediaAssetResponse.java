package com.glowmodest.catalog.media;

public record MediaAssetResponse(
        Long id,
        String assetKey,
        String label,
        String originalName,
        String category,
        String partnerSlug,
        String imageUrl
) {
    public static MediaAssetResponse from(CatalogMediaAsset asset) {
        return new MediaAssetResponse(
                asset.getId(), asset.getAssetKey(), asset.getLabel(), asset.getOriginalName(),
                asset.getCategory(), asset.getPartnerSlug(), asset.getImageUrl()
        );
    }
}
