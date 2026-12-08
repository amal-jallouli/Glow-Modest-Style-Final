package com.glowmodest.auth;

import com.glowmodest.partner.Partner;
import com.glowmodest.partner.PartnerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Locale;

@Configuration
public class BackofficeBootstrap {
    private static final Logger log = LoggerFactory.getLogger(BackofficeBootstrap.class);

    @Bean
    CommandLineRunner seedBackoffice(PartnerRepository partners, StaffUserRepository users,
                                     PasswordEncoder encoder,
                                     com.glowmodest.profile.ProfileRepository profiles,
                                     @Value("${GLOW_SEED_ACCOUNTS:false}") boolean seedAccounts,
                                     @Value("${GLOW_SEED_PASSWORD:}") String seedPassword,
                                     @Value("${glow.admin.email:admin@gmail.com}") String adminEmail,
                                     @Value("${glow.admin.password:}") String adminPassword,
                                     @Value("${glow.admin.name:Administrateur Glow}") String adminName) {
        return args -> {
            seedPartner(partners, "Lune Modeste", "lune-modeste",
                    "Une sélection de hijabs et de pièces modestes pour le quotidien.", "Hijabs, pantalons et pulls");
            seedPartner(partners, "Atelier Nova", "atelier-nova",
                    "Des accessoires et des tenues coordonnées pour chaque occasion.", "Sacs et total looks");
            seedPartner(partners, "Maison Éclat", "maison-eclat",
                    "Un univers de soins et de maquillage pour une routine lumineuse.", "Makeup et skincare");

            if (seedAccounts && seedPassword != null && seedPassword.matches("[A-Za-z0-9_-]{16,48}")) {
                seedStaff(users, profiles, partners, encoder, "Sami", "atelier.nova@gmail.com", "atelier-nova", seedPassword + "-Nova");
                seedStaff(users, profiles, partners, encoder, "Amin", "lune.modeste@gmail.com", "lune-modeste", seedPassword + "-Lune");
                seedStaff(users, profiles, partners, encoder, "Yasmine", "maison.eclat@gmail.com", "maison-eclat", seedPassword + "-Eclat");
                seedClient(users, profiles, encoder, "Ines", "ines.client@gmail.com", seedPassword + "-Ines");
                seedClient(users, profiles, encoder, "Nour", "nour.client@gmail.com", seedPassword + "-Nour");
                seedClient(users, profiles, encoder, "Lina", "lina.client@gmail.com", seedPassword + "-Lina");
            } else if (seedAccounts) {
                log.warn("Initialisation des comptes ignorée : GLOW_SEED_PASSWORD invalide.");
            }
            if (adminPassword == null || adminPassword.length() < 12) {
                log.warn("Compte administrateur non initialisé : définissez ADMIN_PASSWORD (12 caractères minimum) dans le fichier .env.");
                return;
            }
            String email = adminEmail.trim().toLowerCase(Locale.ROOT);
            StaffUser admin = users.findByEmailIgnoreCase(email).orElse(null);
            if (admin == null) {
                users.save(new StaffUser(adminName.trim(), email, encoder.encode(adminPassword), StaffRole.ADMIN, null));
                log.info("Compte administrateur initialisé pour {}.", email);
            } else if (admin.getRole() != StaffRole.ADMIN) {
                throw new IllegalStateException("L'adresse ADMIN_EMAIL est déjà utilisée par un compte non administrateur.");
            } else {
                // Le fichier .env est la source de vérité pour réinitialiser le compte administrateur.
                admin.setFullName(adminName.trim());
                admin.setPasswordHash(encoder.encode(adminPassword));
                admin.setActive(true);
                admin.setPartnerSlug(null);
                users.save(admin);
            }
        };
    }

    private void seedStaff(StaffUserRepository users, com.glowmodest.profile.ProfileRepository profiles,
                           PartnerRepository partners, PasswordEncoder encoder, String name, String email, String slug, String password) {
        if (users.findByPartnerSlug(slug).isPresent() || users.existsByEmailIgnoreCase(email) || profiles.existsByEmailIgnoreCase(email)
            || !partners.findBySlug(slug).map(Partner::isActive).orElse(false)) return;
        users.save(new StaffUser(name, email, encoder.encode(password), StaffRole.PARTNER, slug));
        log.info("Compte partenaire initialisé pour {}.", slug);
    }
    private void seedClient(StaffUserRepository users, com.glowmodest.profile.ProfileRepository profiles,
                            PasswordEncoder encoder, String name, String email, String password) {
        if (users.existsByEmailIgnoreCase(email) || profiles.existsByEmailIgnoreCase(email) || profiles.existsByEmailIgnoreCase(email.replace("@gmail.com", "@example.test"))) return;
        var p = new com.glowmodest.profile.Profile();
        p.setFullName(name); p.setEmail(email); p.setStylePreference("Minimaliste chic");
        p.setFavoriteColors(""); p.setBudget(java.math.BigDecimal.valueOf(100)); p.setActive(true);
        p.setPasswordHash(encoder.encode(password)); profiles.save(p);
        log.info("Compte client de test initialisé pour {}.", email);
    }
    private void seedPartner(PartnerRepository repository, String name, String slug, String description, String specialty) {
        if (!repository.existsBySlug(slug)) repository.save(new Partner(name, slug, description, specialty));
    }
}
