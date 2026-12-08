package com.glowmodest.catalog.look.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record LookRequest(
        @NotBlank @Size(max = 140) String title,
        @Size(max = 1500) String description,
        @Size(max = 80) String occasion,
        @Size(max = 1000) String imageUrl,
        Set<@NotNull @Positive Long> productIds
) {}
