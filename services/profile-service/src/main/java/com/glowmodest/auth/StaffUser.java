package com.glowmodest.auth;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "staff_users", uniqueConstraints = {
        @UniqueConstraint(name = "uk_staff_users_email", columnNames = "email"),
        @UniqueConstraint(name = "uk_staff_users_partner_slug", columnNames = "partner_slug")
})
public class StaffUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "staff_role", nullable = false, length = 20)
    private StaffRole role;

    @Column(name = "partner_slug", length = 80)
    private String partnerSlug;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() { if (createdAt == null) createdAt = Instant.now(); }

    protected StaffUser() {}

    public StaffUser(String fullName, String email, String passwordHash, StaffRole role, String partnerSlug) {
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.partnerSlug = partnerSlug;
        this.active = true;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public StaffRole getRole() { return role; }
    public void setRole(StaffRole role) { this.role = role; }
    public String getPartnerSlug() { return partnerSlug; }
    public void setPartnerSlug(String partnerSlug) { this.partnerSlug = partnerSlug; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
}
