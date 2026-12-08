package tn.iit.glow.planner.client.benefits;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

/** Reads badge entitlements from Glow Challenges; the Planner never trusts a frontend badge flag. */
@Component
public class UserBenefitsClient {
    private final RestClient restClient;

    public UserBenefitsClient(@Qualifier("benefitsRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public UserBenefitsResponse getBenefits(String userId) {
        try {
            UserBenefitsResponse response = restClient.get()
                    .uri("/internal/benefits/{userId}", userId)
                    .retrieve()
                    .body(UserBenefitsResponse.class);
            if (response == null) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Le service des badges n'a pas retourné de réponse.");
            }
            return response;
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Impossible de vérifier les privilèges Glow. Réessaie lorsque le service Challenges sera disponible.", exception);
        }
    }
}
