package tn.iit.glow.planner.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;
import tn.iit.glow.planner.client.UpstreamExceptions.ProfileNotFound;
import tn.iit.glow.planner.client.UpstreamExceptions.Timeout;
import tn.iit.glow.planner.client.UpstreamExceptions.Unavailable;

@Component
public class ProfileClient {
    private final RestClient restClient;

    public ProfileClient(@Qualifier("profileRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public ProfileResponse getProfile(Long id) {
        try {
            ProfileResponse profile = restClient.get()
                    .uri("/api/profiles/{id}", id)
                    .retrieve()
                    .body(ProfileResponse.class);
            if (profile == null) {
                throw new Unavailable("Profile", null);
            }
            return profile;
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new ProfileNotFound(id);
            }
            throw new Unavailable("Profile", exception);
        } catch (ResourceAccessException exception) {
            if (exception.getMessage() != null
                    && exception.getMessage().toLowerCase().contains("timed out")) {
                throw new Timeout("Profile", exception);
            }
            throw new Unavailable("Profile", exception);
        } catch (RestClientException exception) {
            throw new Unavailable("Profile", exception);
        }
    }
}
