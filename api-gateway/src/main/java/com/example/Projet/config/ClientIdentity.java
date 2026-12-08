package com.example.Projet.config;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
public final class ClientIdentity {
    private ClientIdentity() {}
    public static void require(Jwt jwt, String userId) {
        if (jwt == null || !"CLIENT".equals(jwt.getClaimAsString("role")) || jwt.getClaims().get("uid") == null || !("profile-" + jwt.getClaims().get("uid")).equals(userId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès au compte d'un autre utilisateur interdit");
    }
}
