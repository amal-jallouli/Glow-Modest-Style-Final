package com.glowmodest.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class JwtTokenService {
    private final JwtEncoder encoder;
    private final String issuer;

    public JwtTokenService(JwtEncoder encoder,
                           @Value("${glow.jwt.issuer:glow-modest-style}") String issuer) {
        this.encoder = encoder;
        this.issuer = issuer;
    }

    public Token issue(StaffUser user) {
        Instant now = Instant.now();
        Instant expires = now.plus(2, ChronoUnit.HOURS);
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .expiresAt(expires)
                .subject(user.getEmail())
                .claim("uid", user.getId())
                .claim("name", user.getFullName())
                .claim("role", user.getRole().name())
                .claim("authorities", List.of("ROLE_" + user.getRole().name()));
        if (user.getPartnerSlug() != null) claims.claim("partnerSlug", user.getPartnerSlug());
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        String value = encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
        return new Token(value, expires);
    }

    public Token issueClient(com.glowmodest.profile.Profile profile) {
        Instant now = Instant.now();
        Instant expires = now.plus(2, ChronoUnit.HOURS);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer).issuedAt(now).expiresAt(expires)
                .subject(profile.getEmail()).claim("uid", profile.getId())
                .claim("name", profile.getFullName()).claim("role", "CLIENT")
                .claim("authorities", List.of("ROLE_CLIENT")).build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        return new Token(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(), expires);
    }

    public record Token(String value, Instant expiresAt) {}
}
