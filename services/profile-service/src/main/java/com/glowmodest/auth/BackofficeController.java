package com.glowmodest.auth;

import com.glowmodest.auth.AuthDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class BackofficeController {
    private final BackofficeService service;
    public BackofficeController(BackofficeService service) { this.service = service; }

    @PostMapping("/login")
    @ResponseStatus(HttpStatus.OK)
    public LoginResponse login(@Valid @RequestBody LoginRequest request) { return service.login(request); }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public LoginResponse register(@Valid @RequestBody ClientSignupRequest request) { return service.registerClient(request); }

    @GetMapping("/me")
    public StaffView me(@AuthenticationPrincipal Jwt jwt) {
        return "CLIENT".equals(jwt.getClaimAsString("role"))
                ? service.findClient(jwt.getSubject()) : service.findStaff(jwt.getSubject());
    }

    /** Liste publique minimale : uniquement les boutiques actives, sans e-mail ni données de compte. */
    @GetMapping("/public/partners")
    public List<PublicPartnerView> publicPartners() { return service.listPublicPartners(); }


    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ManagedUserView> users() { return service.listManagedUsers(); }

    @PostMapping("/users/clients")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ManagedUserView createClient(@Valid @RequestBody ClientSignupRequest request) {
        return service.createClient(request);
    }

    @PutMapping("/users/clients/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ManagedUserView updateClient(@PathVariable Long id, @Valid @RequestBody ClientUserUpdateRequest request) {
        return service.updateClient(id, request);
    }

    @PatchMapping("/users/clients/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ManagedUserView setClientStatus(@PathVariable Long id, @Valid @RequestBody UserStatusRequest request) {
        return service.setClientActive(id, request.active());
    }

    @PatchMapping("/users/staff/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ManagedUserView setStaffStatus(@PathVariable Long id, @Valid @RequestBody UserStatusRequest request,
                                          @AuthenticationPrincipal Jwt jwt) {
        return service.setStaffActive(id, request.active(), jwt.getSubject());
    }

    @GetMapping("/partners")
    @PreAuthorize("hasRole('ADMIN')")
    public List<PartnerView> partners() { return service.listPartners(); }

    @PostMapping("/partners")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public PartnerView createPartner(@Valid @RequestBody PartnerRequest request) { return service.createPartner(request); }

    @PutMapping("/partners/{slug}")
    @PreAuthorize("hasRole('ADMIN')")
    public PartnerView updatePartner(@PathVariable String slug, @Valid @RequestBody PartnerRequest request) {
        return service.updatePartner(slug, request);
    }

    @PostMapping("/partners/{slug}/account")
    @PreAuthorize("hasRole('ADMIN')")
    public PartnerView createOrUpdateAccount(@PathVariable String slug, @Valid @RequestBody PartnerAccountRequest request) {
        return service.createOrUpdatePartnerAccount(slug, request);
    }
}
