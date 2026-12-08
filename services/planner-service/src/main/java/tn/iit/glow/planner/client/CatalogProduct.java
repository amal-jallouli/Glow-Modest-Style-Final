package tn.iit.glow.planner.client;

import java.math.BigDecimal;

public record CatalogProduct(
        Long id,
        String name,
        String description,
        String category,
        String brand,
        BigDecimal price,
        String currency,
        String imageUrl) {
}
