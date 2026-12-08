package com.glowmodest.catalog.routine.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record RoutineRequest(
        @NotBlank @Size(max = 140) String title,
        @Size(max = 1500) String description,
        @Size(max = 80) String routineType,
        String instructions,
        @Positive Integer durationMinutes,
        Set<@NotNull @Positive Long> productIds
) {}
