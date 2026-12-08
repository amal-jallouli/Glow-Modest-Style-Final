
package com.glowmodest.profile;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping("/api/profiles")
@Tag(name = "Profiles", description = "Gestion des profils et préférences utilisateurs")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lister tous les profils", description = "Retourne la liste complète de tous les profils enregistrés.")
    public List<Profile> getAllProfiles() {
        return profileService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un profil", description = "Retourne les détails d'un profil à partir de son identifiant.")
    public Profile getProfile(@PathVariable Long id,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.jwt.Jwt jwt) {
        if (jwt != null && !("ADMIN".equals(jwt.getClaimAsString("role")) ||
                ("CLIENT".equals(jwt.getClaimAsString("role")) && id.toString().equals(String.valueOf(jwt.getClaims().get("uid")))))) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Accès à ce profil interdit.");
        }
        return profileService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Créer un profil", description = "Enregistre un nouveau profil avec ses préférences et son budget.")
    public ResponseEntity<Profile> createProfile(@Valid @RequestBody Profile profile) {
        Profile created = profileService.create(profile);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CLIENT')")
    @Operation(summary = "Modifier un profil", description = "Met à jour les informations et préférences d'un profil existant.")
    public Profile updateProfile(@PathVariable Long id, @Valid @RequestBody Profile profile,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.jwt.Jwt jwt) {
        if (jwt != null && "CLIENT".equals(jwt.getClaimAsString("role"))) {
            if (!id.toString().equals(String.valueOf(jwt.getClaims().get("uid")))) {
                throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Accès à ce profil interdit.");
            }
            Profile existing = profileService.findById(id);
            if (!existing.getEmail().equalsIgnoreCase(jwt.getSubject())
                    || !existing.getEmail().equalsIgnoreCase(profile.getEmail().trim())) {
                throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Modification de cette adresse réservée à l’administrateur.");
            }
        }
        return profileService.update(id, profile);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Supprimer un profil", description = "Supprime définitivement un profil.")
    public ResponseEntity<Void> deleteProfile(@PathVariable Long id) {
        profileService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
