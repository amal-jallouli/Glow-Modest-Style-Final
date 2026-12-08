package com.glowmodest.catalog.routine.dto;

import com.glowmodest.catalog.common.dto.AssociatedProductResponse;

import java.time.Instant;
import java.util.List;

public record RoutineResponse(
        Long id,
        String title,
        String description,
        String routineType,
        String instructions,
        Integer durationMinutes,
        List<AssociatedProductResponse> products,
        Instant createdAt
) {}
