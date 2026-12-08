package com.glowmodest.profile;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
@Testcontainers(disabledWithoutDocker=true)
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={"spring.jpa.hibernate.ddl-auto=create-drop","spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect","glow.jwt.secret=testcontainers-only-secret-32-characters-long","GLOW_SEED_ACCOUNTS=false"})
class ProfilePostgresIntegrationTest {
 @Container static PostgreSQLContainer<?> postgres=new PostgreSQLContainer<>("postgres:16-alpine");
 @DynamicPropertySource static void database(DynamicPropertyRegistry r){
   r.add("spring.datasource.url",postgres::getJdbcUrl);r.add("spring.datasource.username",postgres::getUsername);
   r.add("spring.datasource.password",postgres::getPassword);r.add("spring.datasource.driver-class-name",()->"org.postgresql.Driver");
 }
 @Autowired ProfileService profiles;
 @Test void persistsAndReadsProfileOnPostgres(){
   var p=new Profile();p.setFullName("Test PostgreSQL");p.setEmail("postgres-test@example.test");p.setStylePreference("Casual");p.setBudget(BigDecimal.TEN);
   var created=profiles.create(p); assertNotNull(created.getId());assertEquals(p.getEmail(),profiles.findById(created.getId()).getEmail());
 }
}
