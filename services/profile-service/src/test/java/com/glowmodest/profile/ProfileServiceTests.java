package com.glowmodest.profile;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class ProfileServiceTests {

    @Autowired
    private ProfileService profileService;

    @Autowired
    private ProfileRepository profileRepository;

    @Autowired
    private com.glowmodest.auth.BackofficeService authService;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        profileRepository.deleteAll();
    }

    @Test
    void createsAndFindsProfile() {
        Profile created = profileService.create(profile("Amina Ben Ali", "amina@example.com"));

        assertThat(created.getId()).isNotNull();
        assertThat(profileService.findById(created.getId()).getEmail()).isEqualTo("amina@example.com");
    }

    @Test
    void updatesProfilePreferences() {
        Profile created = profileService.create(profile("Amina Ben Ali", "amina@example.com"));
        Profile update = profile("Amina Ben Ali", "amina@example.com");
        update.setStylePreference("Elegant");
        update.setFavoriteColors("Beige, Black");
        update.setBudget(new BigDecimal("250.00"));

        Profile updated = profileService.update(created.getId(), update);

        assertThat(updated.getStylePreference()).isEqualTo("Elegant");
        assertThat(updated.getFavoriteColors()).isEqualTo("Beige, Black");
        assertThat(updated.getBudget()).isEqualByComparingTo("250.00");
    }

    @Test
    void deletesProfile() {
        Profile created = profileService.create(profile("Amina Ben Ali", "amina@example.com"));
        profileService.delete(created.getId());

        assertThatThrownBy(() -> profileService.findById(created.getId()))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void rejectsDuplicateEmail() {
        profileService.create(profile("Amina Ben Ali", "amina@example.com"));

        assertThatThrownBy(() -> profileService.create(profile("Another User", "AMINA@example.com")))
                .isInstanceOf(DuplicateEmailException.class);
    }

    @Test
    void disabledClientProfileCannotBeLoaded() {
        Profile created = profileService.create(profile("Amina Ben Ali", "amina@example.com"));
        created.setActive(false);
        profileRepository.save(created);

        assertThatThrownBy(() -> profileService.findById(created.getId()))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
    }

    @Test
    void registersAndAuthenticatesClientWithPassword() {
        var result = authService.registerClient(new com.glowmodest.auth.AuthDtos.ClientSignupRequest(
                profile("Client Test", "client-auth@example.com"), "ClientTest2027!"));
        assertThat(result.user().role()).isEqualTo("CLIENT");
        assertThat(result.token()).isNotBlank();
        Profile stored = profileRepository.findByEmailIgnoreCase("client-auth@example.com").orElseThrow();
        assertThat(stored.getPasswordHash()).isNotEqualTo("ClientTest2027!");
        assertThat(passwordEncoder.matches("ClientTest2027!", stored.getPasswordHash())).isTrue();
        assertThat(authService.login(new com.glowmodest.auth.AuthDtos.LoginRequest(
                "client-auth@example.com", "ClientTest2027!")).user().id()).isEqualTo(stored.getId());
        assertThatThrownBy(() -> authService.login(new com.glowmodest.auth.AuthDtos.LoginRequest(
                "client-auth@example.com", "incorrect")))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
    }

    @Test
    void oldClientRequiresAdminPasswordInitialization() {
        Profile stored = profileService.create(profile("Ancien Client", "legacy-auth@example.com"));
        assertThatThrownBy(() -> authService.login(new com.glowmodest.auth.AuthDtos.LoginRequest(
                "legacy-auth@example.com", "ClientTest2027!")))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        authService.updateClient(stored.getId(), new com.glowmodest.auth.AuthDtos.ClientUserUpdateRequest(
                stored.getFullName(), stored.getEmail(), "ClientTest2027!"));
        assertThat(authService.login(new com.glowmodest.auth.AuthDtos.LoginRequest(
                stored.getEmail(), "ClientTest2027!")).user().role()).isEqualTo("CLIENT");
    }

    private Profile profile(String name, String email) {
        Profile profile = new Profile();
        profile.setFullName(name);
        profile.setEmail(email);
        profile.setStylePreference("Casual");
        profile.setFavoriteColors("Black, Beige");
        profile.setBudget(new BigDecimal("150.00"));
        return profile;
    }
}
