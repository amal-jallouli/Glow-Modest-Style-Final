package com.glowmodest.partnerstore.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
public class StockSecurityConfig {
    @Bean
    SecretKey partnerStoreJwtSecretKey(@Value("${glow.jwt.secret:}") String secret) {
        byte[] key = secret.getBytes(StandardCharsets.UTF_8);
        if (key.length < 32) throw new IllegalStateException("GLOW_JWT_SECRET doit contenir au moins 32 caractères.");
        return new SecretKeySpec(key, "HmacSHA256");
    }

    @Bean
    JwtDecoder partnerStoreJwtDecoder(SecretKey partnerStoreJwtSecretKey) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(partnerStoreJwtSecretKey).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(org.springframework.security.oauth2.jwt.JwtValidators.createDefaultWithIssuer("glow-modest-style"));
        return decoder;
    }

    @Bean
    JwtAuthenticationConverter partnerStoreJwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            String role = jwt.getClaimAsString("role");
            return role == null ? List.of() : List.of(new SimpleGrantedAuthority("ROLE_" + role));
        });
        return converter;
    }

    @Bean
    SecurityFilterChain partnerStoreSecurityFilterChain(HttpSecurity http,
            JwtAuthenticationConverter partnerStoreJwtAuthenticationConverter) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/ws", "/ws/**", "/actuator/health/**").permitAll()
                        .requestMatchers("/api/v1/partner-store/admin/orders", "/api/v1/partner-store/admin/orders/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/partner-store/payments/**").hasRole("CLIENT")
                        .requestMatchers("/api/v1/partner-store/discounts/**").hasRole("CLIENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/stock", "/api/v1/stock/**").hasAnyRole("ADMIN", "PARTNER")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/stock/**").hasAnyRole("ADMIN", "PARTNER")
                        .anyRequest().permitAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(partnerStoreJwtAuthenticationConverter)))
                .build();
    }
}
