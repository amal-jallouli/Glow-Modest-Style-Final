package com.glowmodest.catalog.media;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@Component
public class PartnerDirectory {
 private final RestClient client;
 public PartnerDirectory(@Value("${PROFILE_SERVICE_URL:http://profile-service:8081}") String url) { var factory=new org.springframework.http.client.SimpleClientHttpRequestFactory(); factory.setConnectTimeout(3000); factory.setReadTimeout(5000); client=RestClient.builder().requestFactory(factory).baseUrl(url).build(); }
 public boolean isActive(String slug) {
  try {
   PublicPartner[] rows = client.get().uri("/api/auth/public/partners").retrieve().body(PublicPartner[].class);
   return rows != null && java.util.Arrays.stream(rows).anyMatch(p -> slug.equals(p.slug()));
  } catch (RestClientException ex) { throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Liste des partenaires indisponible."); }
 }
 public record PublicPartner(String name, String slug) {}
}
