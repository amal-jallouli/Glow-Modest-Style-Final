package com.example.Projet;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "glow.jwt.secret=gateway-test-only-secret-32-characters")
class ProjetApplicationTests {

	@Test
	void contextLoads() {
	}

}
