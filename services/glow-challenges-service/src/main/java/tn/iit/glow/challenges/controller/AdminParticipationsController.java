package tn.iit.glow.challenges.controller;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import tn.iit.glow.challenges.service.AdminParticipationService;

@RestController
@RequestMapping("/api/admin/challenges/participations")
public class AdminParticipationsController {
    private final AdminParticipationService service;
    private final RestClient profile;
    public AdminParticipationsController(AdminParticipationService service,
            @Value("${PROFILE_SERVICE_URL:http://profile-service:8081}") String profileUrl) {
        this.service = service;
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.profile = RestClient.builder().baseUrl(profileUrl).requestFactory(factory).build();
    }
    public record Account(String role) {}
    private void requireAdmin(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer "))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Connexion administrateur requise.");
        Account account;
        try {
            account = profile.get().uri("/api/auth/me").header("Authorization", authorization)
                    .retrieve().body(Account.class);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 401 || e.getStatusCode().value() == 403)
                throw new ResponseStatusException(HttpStatus.valueOf(e.getStatusCode().value()), "Accès refusé.");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service Profils indisponible.");
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service Profils indisponible.");
        }
        if (account == null || !"ADMIN".equals(account.role()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès réservé à l'administrateur.");
    }
    @GetMapping
    public java.util.List<AdminParticipationService.ParticipationView> list(
            @RequestHeader(value="Authorization", required=false) String authorization) {
        requireAdmin(authorization);
        return service.list();
    }
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader(value="Authorization", required=false) String authorization,
            @RequestParam("userId") String userId, @RequestParam("challengeId") String challengeId) {
        requireAdmin(authorization);
        service.delete(userId, challengeId);
    }
}
