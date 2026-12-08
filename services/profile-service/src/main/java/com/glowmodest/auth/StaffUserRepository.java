package com.glowmodest.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface StaffUserRepository extends JpaRepository<StaffUser, Long> {
    Optional<StaffUser> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    Optional<StaffUser> findByPartnerSlug(String partnerSlug);
    java.util.List<StaffUser> findAllByOrderByCreatedAtDesc();
}
