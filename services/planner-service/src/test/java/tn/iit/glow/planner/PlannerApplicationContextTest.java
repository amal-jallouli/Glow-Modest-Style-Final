package tn.iit.glow.planner;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:planner-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "grpc.client.recommendation.address=static://localhost:9090"
})
@AutoConfigureMockMvc
@org.springframework.test.context.TestPropertySource(properties="GLOW_JWT_SECRET=planner-test-only-secret-32-characters")
class PlannerApplicationContextTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void applicationStartsAndReturnsContractErrorForMissingPlan() throws Exception {
        mockMvc.perform(get("/api/v1/plans/999").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt().jwt(j -> j.claim("uid", 1)).authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PLAN_NOT_FOUND"));
    }
}
