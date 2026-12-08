package com.example.Projet.config;

import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.authorization.ReactiveAuthorizationManager;
import org.springframework.security.web.server.authorization.AuthorizationContext;
import java.util.Objects;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;

@Configuration
@org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity
public class GatewaySecurityConfig {
    @Bean
    ReactiveJwtDecoder gatewayJwtDecoder(@Value("${glow.jwt.secret}") String secret) {
        byte[] key = secret.getBytes(StandardCharsets.UTF_8);
        if (key.length < 32) throw new IllegalStateException("GLOW_JWT_SECRET: minimum 32 bytes");
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withSecretKey(new SecretKeySpec(key, "HmacSHA256"))
                .macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer("glow-modest-style"));
        return decoder;
    }

    private ReactiveAuthorizationManager<AuthorizationContext> owner(String variable, String prefix, boolean allowAdmin) {
        return (auth, ctx) -> auth.<AuthorizationResult>map(a -> {
            if (!(a.getPrincipal() instanceof Jwt j)) return new AuthorizationDecision(false);
            String role = j.getClaimAsString("role");
            Object uid = j.getClaims().get("uid");
            return new AuthorizationDecision((allowAdmin && "ADMIN".equals(role)) ||
                ("CLIENT".equals(role) && uid != null && Objects.equals(ctx.getVariables().get(variable), prefix + uid)));
        }).defaultIfEmpty(new AuthorizationDecision(false));
    }

    @Bean
    SecurityWebFilterChain gatewaySecurity(ServerHttpSecurity http, ReactiveJwtDecoder decoder) {
        JwtAuthenticationConverter roles = new JwtAuthenticationConverter();
        roles.setJwtGrantedAuthoritiesConverter(jwt -> {
            String role = jwt.getClaimAsString("role");
            return role != null && List.of("ADMIN", "PARTNER", "CLIENT").contains(role)
                ? List.of(new SimpleGrantedAuthority("ROLE_" + role)) : List.of();
        });
        return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
            .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
            .logout(ServerHttpSecurity.LogoutSpec::disable)
            .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
            .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
            .authorizeExchange(a -> a
                .pathMatchers("/actuator/health", "/actuator/health/**", "/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**", "/webjars/**").permitAll()
                .pathMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/auth/login", "/api/v1/auth/register", "/api/auth/register").permitAll()
                .pathMatchers(HttpMethod.GET, "/api/v1/auth/public/partners", "/api/auth/public/partners").permitAll()
                .pathMatchers(HttpMethod.GET, "/api/v1/auth/me", "/api/auth/me").hasAnyRole("ADMIN", "PARTNER", "CLIENT")
                .pathMatchers("/api/v1/auth/**", "/api/auth/**", "/api/v1/admin/**", "/api/admin/**", "/api/v1/partner-store/admin/**").hasRole("ADMIN")
                .pathMatchers(HttpMethod.GET, "/api/v1/catalog/**", "/api/catalog/**").permitAll()
                .pathMatchers("/api/v1/catalog/products", "/api/v1/catalog/products/**", "/api/catalog/products", "/api/catalog/products/**").hasAnyRole("ADMIN", "PARTNER")
                .pathMatchers("/api/v1/catalog/**", "/api/catalog/**").hasRole("ADMIN")
                .pathMatchers(HttpMethod.GET, "/api/v1/profiles/{id}", "/api/profiles/{id}")
                    .access(owner("id", "", true))
                .pathMatchers(HttpMethod.PUT, "/api/v1/profiles/{id}", "/api/profiles/{id}")
                    .access(owner("id", "", true))
                .pathMatchers("/api/v1/profiles/**", "/api/profiles/**", "/api/v1/profiles", "/api/profiles").hasRole("ADMIN")
                .pathMatchers("/api/v1/stock", "/api/v1/stock/**").hasAnyRole("ADMIN", "PARTNER")
                .pathMatchers(HttpMethod.GET, "/api/v1/benefits/{userId}")
                    .access(owner("userId", "profile-", false))
                .pathMatchers("/api/v1/partner-store/payments/**", "/api/v1/partner-store/discounts/**", "/api/v1/plans/**", "/api/v1/favorites", "/api/v1/favorites/**", "/api/favorites", "/api/favorites/**", "/api/v1/challenges", "/api/v1/challenges/**", "/api/v1/assistant/**", "/api/v1/beauty/**").hasRole("CLIENT")
                .pathMatchers("/ws", "/ws/**", "/api/partners", "/api/partners/**").permitAll()
                .anyExchange().denyAll())
            .oauth2ResourceServer(o -> o.jwt(j -> j.jwtDecoder(decoder).jwtAuthenticationConverter(new ReactiveJwtAuthenticationConverterAdapter(roles))))
            .build();
    }
}
