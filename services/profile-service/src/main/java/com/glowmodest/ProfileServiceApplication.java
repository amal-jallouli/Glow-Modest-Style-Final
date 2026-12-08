package com.glowmodest;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@OpenAPIDefinition(
    info = @Info(
        title = "Profile Service API",
        version = "1.0.0",
        description = "API REST de gestion des profils et des préférences utilisateurs (style, couleurs, budget) - Projet Glow & Modest Style",
        contact = @Contact(name = "Amina")
    )
)
@SpringBootApplication
public class ProfileServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ProfileServiceApplication.class, args);
    }
}
