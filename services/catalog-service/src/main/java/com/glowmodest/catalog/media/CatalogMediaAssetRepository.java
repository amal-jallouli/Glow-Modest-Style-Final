package com.glowmodest.catalog.media;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CatalogMediaAssetRepository extends JpaRepository<CatalogMediaAsset, Long> {
    List<CatalogMediaAsset> findAllByOrderByPartnerSlugAscCategoryAscIdAsc();
    List<CatalogMediaAsset> findAllByPartnerSlugOrderByCategoryAscIdAsc(String partnerSlug);
}
