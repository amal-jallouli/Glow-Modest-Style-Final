package com.glowmodest.catalog.look.dto;

import com.glowmodest.catalog.common.dto.AssociatedProductResponse;

import java.time.Instant;
import java.util.List;

public record LookResponse(
        Long id,
        String title,
        String description,
        String occasion,
        String imageUrl,
        List<AssociatedProductResponse> products,
        Instant createdAt
) {}
