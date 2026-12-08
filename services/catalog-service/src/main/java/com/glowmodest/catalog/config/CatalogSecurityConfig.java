package com.glowmodest.catalog.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
public class CatalogSecurityConfig {
    @Bean
    SecretKey catalogJwtSecretKey(@Value("${glow.jwt.secret:}") String secret) {
        byte[] key = secret.getBytes(StandardCharsets.UTF_8);
        if (key.length < 32) throw new IllegalStateException("GLOW_JWT_SECRET doit contenir au moins 32 caractères.");
        return new SecretKeySpec(key, "HmacSHA256");
    }

    @Bean
    JwtDecoder catalogJwtDecoder(SecretKey catalogJwtSecretKey) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(catalogJwtSecretKey)
                .macAlgorithm(org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256).build();
        decoder.setJwtValidator(org.springframework.security.oauth2.jwt.JwtValidators.createDefaultWithIssuer("glow-modest-style"));
        return decoder;
    }

    @Bean
    JwtAuthenticationConverter catalogJwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            String role = jwt.getClaimAsString("role");
            return role == null ? List.of() : List.of(new SimpleGrantedAuthority("ROLE_" + role));
        });
        return converter;
    }

    @Bean
    SecurityFilterChain catalogSecurityFilterChain(HttpSecurity http,
                                                    JwtAuthenticationConverter catalogJwtAuthenticationConverter) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/v1/products", "/api/v1/products/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/media-assets", "/api/v1/media-assets/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/media-assets", "/api/v1/media-assets/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/products", "/api/v1/products/**").hasAnyRole("ADMIN", "PARTNER")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/products", "/api/v1/products/**").hasAnyRole("ADMIN", "PARTNER")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/products", "/api/v1/products/**").hasAnyRole("ADMIN", "PARTNER")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/products", "/api/v1/products/**").hasAnyRole("ADMIN", "PARTNER")
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/actuator/health/**").permitAll()
                        .anyRequest().permitAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(catalogJwtAuthenticationConverter)))
                .build();
    }
}
