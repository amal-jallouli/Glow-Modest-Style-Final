package com.glowmodest.catalog.common.dto;

import com.glowmodest.catalog.product.entity.Product;

import java.math.BigDecimal;

/** Small product representation embedded in Look and Routine responses. */
public record AssociatedProductResponse(
        Long id,
        String name,
        String category,
        BigDecimal price,
        String currency,
        String imageUrl
) {
    public static AssociatedProductResponse from(Product product) {
        return new AssociatedProductResponse(
                product.getId(),
                product.getName(),
                product.getCategory(),
                product.getPrice(),
                product.getCurrency(),
                product.getImageUrl()
        );
    }
}
