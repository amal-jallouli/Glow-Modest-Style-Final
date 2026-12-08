package com.glowmodest.catalog.product.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(Long id, String name, String description, String category,
                              String brand, BigDecimal price, String currency,
                              String imageUrl, String partnerSlug, Instant createdAt) {}
