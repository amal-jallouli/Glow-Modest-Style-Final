package tn.iit.glow.challenges.service;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GeminiChallengeValidatorTest {
    private final ObjectMapper json = new ObjectMapper();
    private com.fasterxml.jackson.databind.JsonNode response(String finish, String text) {
        var root=json.createObjectNode();
        root.putArray("candidates").addObject().put("finishReason",finish).putObject("content")
            .putArray("parts").addObject().put("text",text);
        return root;
    }
    @Test void acceptsExplicitValidVerdict() throws Exception {
        assertTrue(GeminiChallengeValidator.parseVerdict(json,response("STOP","{\"accepted\":true,\"reason\":\"Tenue beige\"}")).accepted());
    }
    @Test void refusesExplicitNegativeVerdict() throws Exception {
        assertFalse(GeminiChallengeValidator.parseVerdict(json,response("STOP","{\"accepted\":false,\"reason\":\"Tenue rouge\"}")).accepted());
    }
    @Test void refusesStringInsteadOfBoolean() throws Exception {
        assertFalse(GeminiChallengeValidator.parseVerdict(json,response("STOP","{\"accepted\":\"true\",\"reason\":\"test\"}")).accepted());
    }
    @Test void refusesTruncatedResponse() throws Exception {
        assertFalse(GeminiChallengeValidator.parseVerdict(json,response("MAX_TOKENS","{\"accepted\":true,\"reason\":\"test\"}")).accepted());
    }
    @Test void refusesMissingCandidate() throws Exception {
        assertFalse(GeminiChallengeValidator.parseVerdict(json,json.createObjectNode()).accepted());
    }
}
