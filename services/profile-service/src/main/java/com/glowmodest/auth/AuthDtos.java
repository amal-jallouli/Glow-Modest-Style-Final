package com.glowmodest.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Size(max = 200) String password
    ) {}

    public record ClientSignupRequest(
            @jakarta.validation.Valid @jakarta.validation.constraints.NotNull com.glowmodest.profile.Profile profile,
            @NotBlank @Size(min = 8, max = 72) String password
    ) {}
    public record StaffView(Long id, String fullName, String email, String role, String partnerSlug) {}
    public record LoginResponse(String token, Instant expiresAt, StaffView user) {}

    public record PartnerRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 80) String slug,
            @Size(max = 500) String description,
            @NotBlank @Size(max = 80) String specialty,
            Boolean active
    ) {}

    public record PartnerAccountRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Size(min = 12, max = 200) String password
    ) {}

    public record PartnerView(
            Long id, String name, String slug, String description, String specialty,
            boolean active, boolean accountConfigured, String accountEmail
    ) {}

    /** Informations publiques minimales utilisées pour afficher la boutique d'un produit. */
    public record PublicPartnerView(String name, String slug) {}
    public record ManagedUserView(
            Long id, String fullName, String email, String accountType, String role,
            String partnerSlug, boolean active, String createdAt
    ) {}

    public record UserStatusRequest(@jakarta.validation.constraints.NotNull Boolean active) {}
    public record ClientUserUpdateRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 160) String email,
            @Size(max = 72) String password
    ) {}
}
