package com.glowmodest.auth;

import com.glowmodest.partner.Partner;
import com.glowmodest.partner.PartnerRepository;
import com.glowmodest.profile.Profile;
import com.glowmodest.profile.ProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import static com.glowmodest.auth.AuthDtos.*;

@Service
@Transactional
public class BackofficeService {
    private static final Pattern SLUG_PATTERN = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");
    private static final java.util.Set<String> CONFIGURED_PARTNERS = java.util.Set.of(
            "lune-modeste", "atelier-nova", "maison-eclat");
    private final StaffUserRepository users;
    private final PartnerRepository partners;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final ProfileRepository profiles;

    public BackofficeService(StaffUserRepository users, PartnerRepository partners,
                             PasswordEncoder passwordEncoder, JwtTokenService jwtTokenService,
                             ProfileRepository profiles) {
        this.users = users;
        this.partners = partners;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.profiles = profiles;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        StaffUser user = users.findByEmailIgnoreCase(email).orElse(null);
        if (user == null) {
            Profile profile = profiles.findByEmailIgnoreCase(email)
                    .filter(Profile::isActive)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides."));
            if (profile.getPasswordHash() == null || !validBcryptLength(request.password())
                    || !passwordEncoder.matches(request.password(), profile.getPasswordHash())) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides.");
            }
            return clientLoginResponse(profile);
        }
        if (!user.isActive() || !validBcryptLength(request.password())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides.");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides.");
        }
        if (user.getRole() == StaffRole.PARTNER && (user.getPartnerSlug() == null
                || partners.findBySlug(user.getPartnerSlug()).map(Partner::isActive).orElse(false) == false)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Cette boutique partenaire est inactive.");
        }
        JwtTokenService.Token token = jwtTokenService.issue(user);
        return new LoginResponse(token.value(), token.expiresAt(), toStaffView(user));
    }

    public LoginResponse registerClient(ClientSignupRequest request) {
        Profile input = request.profile();
        Profile profile = new Profile();
        profile.setFullName(input.getFullName());
        profile.setEmail(input.getEmail());
        profile.setStylePreference(input.getStylePreference());
        profile.setFavoriteColors(input.getFavoriteColors());
        profile.setBudget(input.getBudget());
        String email = normalizeEmail(profile.getEmail());
        if (users.existsByEmailIgnoreCase(email) || profiles.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée.");
        }
        profile.setEmail(email);
        profile.setFullName(profile.getFullName().trim());
        profile.setStylePreference(profile.getStylePreference().trim());
        profile.setActive(true);
        profile.setPasswordHash(encodeClientPassword(request.password()));
        return clientLoginResponse(profiles.save(profile));
    }

    @Transactional(readOnly = true)
    public StaffView findClient(String email) {
        Profile profile = profiles.findByEmailIgnoreCase(normalizeEmail(email))
                .filter(Profile::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Compte client inactif."));
        return clientView(profile);
    }

    private StaffView clientView(Profile profile) {
        return new StaffView(profile.getId(), profile.getFullName(), profile.getEmail(), "CLIENT", null);
    }

    private LoginResponse clientLoginResponse(Profile profile) {
        JwtTokenService.Token token = jwtTokenService.issueClient(profile);
        return new LoginResponse(token.value(), token.expiresAt(), clientView(profile));
    }

    private static boolean validBcryptLength(String password) {
        return password != null && password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72;
    }

    private String encodeClientPassword(String password) {
        if (password == null || password.length() < 8 || !validBcryptLength(password)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mot de passe : 8 caractères minimum, 72 octets maximum.");
        }
        return passwordEncoder.encode(password);
    }

    @Transactional(readOnly = true)
    public StaffView findStaff(String email) {
        StaffUser user = users.findByEmailIgnoreCase(normalizeEmail(email))
                .filter(StaffUser::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Compte professionnel inactif."));
        if (user.getRole() == StaffRole.PARTNER && (user.getPartnerSlug() == null
                || !partners.findBySlug(user.getPartnerSlug()).map(Partner::isActive).orElse(false))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Cette boutique partenaire est inactive.");
        }
        return toStaffView(user);
    }


    @Transactional(readOnly = true)
    public List<ManagedUserView> listManagedUsers() {
        List<ManagedUserView> result = new java.util.ArrayList<>();
        profiles.findAll().forEach(profile -> result.add(toManagedUserView(profile)));
        users.findAllByOrderByCreatedAtDesc().forEach(user -> result.add(toManagedUserView(user)));
        result.sort(java.util.Comparator.comparing(ManagedUserView::createdAt,
                java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())));
        return result;
    }

    public ManagedUserView createClient(ClientSignupRequest request) {
        var result = registerClient(request);
        return toManagedUserView(profiles.findById(result.user().id()).orElseThrow());
    }

    public ManagedUserView updateClient(Long id, ClientUserUpdateRequest request) {
        Profile profile = profiles.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur client introuvable."));
        String email = normalizeEmail(request.email());
        if (profiles.existsByEmailIgnoreCaseAndIdNot(email, id) || users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée.");
        }
        profile.setFullName(request.fullName().trim());
        profile.setEmail(email);
        if (request.password() != null && !request.password().isBlank()) {
            profile.setPasswordHash(encodeClientPassword(request.password()));
        }
        return toManagedUserView(profiles.save(profile));
    }

    public ManagedUserView setClientActive(Long id, boolean active) {
        Profile profile = profiles.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur client introuvable."));
        profile.setActive(active);
        return toManagedUserView(profiles.save(profile));
    }

    public ManagedUserView setStaffActive(Long id, boolean active, String authenticatedEmail) {
        StaffUser user = users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compte professionnel introuvable."));
        if (user.getEmail().equalsIgnoreCase(authenticatedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tu ne peux pas désactiver ton propre compte.");
        }
        user.setActive(active);
        return toManagedUserView(users.save(user));
    }

    @Transactional(readOnly = true)
    public List<PartnerView> listPartners() {
        return partners.findAllByOrderByNameAsc().stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<PublicPartnerView> listPublicPartners() {
        return partners.findAllByActiveTrueOrderByNameAsc().stream()
                .map(partner -> new PublicPartnerView(partner.getName(), partner.getSlug()))
                .toList();
    }

    public PartnerView createPartner(PartnerRequest request) {
        String slug = normalizeSlug(request.slug());
        if (partners.existsBySlug(slug)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet identifiant partenaire existe déjà.");
        }
        Partner partner = new Partner(request.name().trim(), slug, blankToNull(request.description()), request.specialty().trim());
        if (request.active() != null) partner.setActive(request.active());
        return toView(partners.save(partner));
    }

    public PartnerView updatePartner(String slug, PartnerRequest request) {
        Partner partner = findPartner(slug);
        String newSlug = normalizeSlug(request.slug());
        if (!partner.getSlug().equals(newSlug)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le slug ne peut pas être modifié après création, car il identifie les produits de la boutique.");
        }
        partner.setName(request.name().trim());
        partner.setDescription(blankToNull(request.description()));
        partner.setSpecialty(request.specialty().trim());
        if (request.active() != null) {
            partner.setActive(request.active());
            users.findByPartnerSlug(partner.getSlug()).ifPresent(user -> user.setActive(request.active()));
        }
        return toView(partners.save(partner));
    }

    public PartnerView createOrUpdatePartnerAccount(String slug, PartnerAccountRequest request) {
        Partner partner = findPartner(slug);
        if (!partner.isActive()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Réactivez le partenaire avant de créer son accès.");
        String email = normalizeEmail(request.email());
        if (profiles.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée par un compte client.");
        }
        StaffUser existingForEmail = users.findByEmailIgnoreCase(email).orElse(null);
        StaffUser existingForPartner = users.findByPartnerSlug(partner.getSlug()).orElse(null);
        if (existingForEmail != null && (existingForPartner == null
                || !existingForEmail.getId().equals(existingForPartner.getId()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée.");
        }
        if (existingForPartner == null) {
            StaffUser created = new StaffUser(request.fullName().trim(), email,
                    passwordEncoder.encode(request.password()), StaffRole.PARTNER, partner.getSlug());
            users.save(created);
        } else {
            existingForPartner.setFullName(request.fullName().trim());
            existingForPartner.setEmail(email);
            existingForPartner.setPasswordHash(passwordEncoder.encode(request.password()));
            existingForPartner.setActive(true);
        }
        return toView(partner);
    }

    private Partner findPartner(String slug) {
        return partners.findBySlug(normalizeSlug(slug))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Partenaire introuvable."));
    }

    private PartnerView toView(Partner partner) {
        StaffUser account = users.findByPartnerSlug(partner.getSlug()).orElse(null);
        return new PartnerView(partner.getId(), partner.getName(), partner.getSlug(), partner.getDescription(),
                partner.getSpecialty(), partner.isActive(), account != null, account == null ? null : account.getEmail());
    }

    private StaffView toStaffView(StaffUser user) {
        return new StaffView(user.getId(), user.getFullName(), user.getEmail(), user.getRole().name(), user.getPartnerSlug());
    }

    private ManagedUserView toManagedUserView(Profile profile) {
        return new ManagedUserView(profile.getId(), profile.getFullName(), profile.getEmail(),
                "CLIENT", "CLIENT", null, profile.isActive(),
                profile.getCreatedAt() == null ? null : profile.getCreatedAt().toString());
    }

    private ManagedUserView toManagedUserView(StaffUser user) {
        return new ManagedUserView(user.getId(), user.getFullName(), user.getEmail(),
                "PROFESSIONNEL", user.getRole().name(), user.getPartnerSlug(), user.isActive(),
                user.getCreatedAt() == null ? null : user.getCreatedAt().toString());
    }

    private String normalizeEmail(String email) { return email.trim().toLowerCase(Locale.ROOT); }
    private String normalizeSlug(String slug) {
        String value = slug.trim().toLowerCase(Locale.ROOT);
        if (!SLUG_PATTERN.matcher(value).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le slug doit contenir uniquement des lettres minuscules, chiffres et tirets.");
        }
        return value;
    }
    private String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
