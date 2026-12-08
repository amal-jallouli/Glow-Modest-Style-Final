package com.glowmodest.profile;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
@Transactional
public class ProfileService {

    private final ProfileRepository repository;

    public ProfileService(ProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Profile> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Profile findById(Long id) {
        Profile profile = repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Profile " + id + " not found"));
        if (!profile.isActive()) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN, "Ce compte client est désactivé.");
        }
        return profile;
    }

    public Profile create(Profile profile) {
        String normalizedEmail = normalizeEmail(profile.getEmail());
        if (repository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateEmailException(normalizedEmail);
        }
        profile.setEmail(normalizedEmail);
        profile.setFullName(profile.getFullName().trim());
        profile.setStylePreference(profile.getStylePreference().trim());
        return repository.save(profile);
    }

    public Profile update(Long id, Profile request) {
        Profile existing = findById(id);
        String normalizedEmail = normalizeEmail(request.getEmail());
        if (repository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, id)) {
            throw new DuplicateEmailException(normalizedEmail);
        }

        existing.setFullName(request.getFullName().trim());
        existing.setEmail(normalizedEmail);
        existing.setStylePreference(request.getStylePreference().trim());
        existing.setFavoriteColors(request.getFavoriteColors());
        existing.setBudget(request.getBudget());
        return repository.save(existing);
    }

    public void delete(Long id) {
        Profile existing = findById(id);
        repository.delete(existing);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}
