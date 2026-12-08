package com.glowmodest.partnerstore.catalog;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

/** Reads the canonical product owner from Catalog Service before a stock write. */
@Component
public class CatalogProductClient {
    private final RestClient client;

    public CatalogProductClient(RestClient.Builder builder,
                                @Value("${catalog.service.base-url:http://localhost:8082}") String baseUrl) {
        this.client = builder.requestFactory(networkRequestFactory()).baseUrl(baseUrl).build();
    }

    public CatalogProduct getProduct(String productId) {
        try {
            CatalogProduct product = client.get()
                    .uri("/api/v1/products/{id}", productId)
                    .retrieve()
                    .body(CatalogProduct.class);
            if (product == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Le catalogue a retourné une réponse vide.");
            }
            return product;
        } catch (HttpClientErrorException.NotFound notFound) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Produit introuvable dans le catalogue.");
        } catch (RestClientException unavailable) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Le catalogue est temporairement indisponible ; le stock n'a pas été modifié.");
        }
    }

    public record CatalogProduct(Long id, String name, java.math.BigDecimal price, String partnerSlug) {}
    private static org.springframework.http.client.SimpleClientHttpRequestFactory networkRequestFactory() {
        var factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000); factory.setReadTimeout(10000); return factory;
    }
}
