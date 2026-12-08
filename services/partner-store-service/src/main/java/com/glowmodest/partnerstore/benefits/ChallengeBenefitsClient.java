package com.glowmodest.partnerstore.benefits;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

/** Server-to-server lookup. Partner Store does not trust coupon eligibility sent by the browser. */
@Component
public class ChallengeBenefitsClient {
    private final RestClient restClient;

    public ChallengeBenefitsClient(
            RestClient.Builder builder,
            @Value("${glow.challenges.base-url:http://localhost:8094}") String baseUrl) {
        this.restClient = builder.requestFactory(networkRequestFactory()).baseUrl(baseUrl).build();
    }

    public UserBenefitsResponse getBenefits(String userId) {
        try {
            UserBenefitsResponse response = restClient.get()
                    .uri("/internal/benefits/{userId}", userId)
                    .retrieve()
                    .body(UserBenefitsResponse.class);
            if (response == null) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Le service Glow Challenges n'a pas retourné les privilèges.");
            }
            return response;
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Impossible de vérifier le badge Acheteuse avisée pour le moment.", exception);
        }
    }
    private static org.springframework.http.client.SimpleClientHttpRequestFactory networkRequestFactory() {
        var factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000); factory.setReadTimeout(10000); return factory;
    }
}
