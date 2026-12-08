package com.example.Projet.config;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.Duration;
import java.util.Date;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtException;
import static org.junit.jupiter.api.Assertions.*;
class GatewayJwtDecoderTest {
    private static final String KEY = "gateway-test-only-secret-32-characters";
    private String signed(String key, String issuer, Instant expiration) throws Exception {
        SignedJWT t = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), new JWTClaimsSet.Builder()
            .subject("demo@example.test").issuer(issuer).issueTime(Date.from(Instant.now().minusSeconds(300)))
            .expirationTime(Date.from(expiration)).claim("role", "CLIENT").claim("uid", 2).build());
        t.sign(new MACSigner(key.getBytes(StandardCharsets.UTF_8))); return t.serialize();
    }
    @Test void validatesRealSignatureAndClaims() throws Exception {
        var d = new GatewaySecurityConfig().gatewayJwtDecoder(KEY);
        assertEquals("CLIENT", d.decode(signed(KEY, "glow-modest-style", Instant.now().plusSeconds(300))).block(Duration.ofSeconds(5)).getClaimAsString("role"));
    }
    @Test void rejectsForgedSignature() throws Exception {
        var d = new GatewaySecurityConfig().gatewayJwtDecoder(KEY);
        String token = signed("different-test-only-secret-32-characters", "glow-modest-style", Instant.now().plusSeconds(300));
        assertThrows(JwtException.class, () -> d.decode(token).block(Duration.ofSeconds(5)));
    }
    @Test void rejectsExpiredAndWrongIssuer() throws Exception {
        var d = new GatewaySecurityConfig().gatewayJwtDecoder(KEY);
        String expired = signed(KEY, "glow-modest-style", Instant.now().minusSeconds(180));
        String issuer = signed(KEY, "other-issuer", Instant.now().plusSeconds(300));
        assertThrows(JwtException.class, () -> d.decode(expired).block(Duration.ofSeconds(5)));
        assertThrows(JwtException.class, () -> d.decode(issuer).block(Duration.ofSeconds(5)));
    }
}
