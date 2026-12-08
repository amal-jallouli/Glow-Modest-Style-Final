package tn.iit.glow.beautyscanner.client;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.fasterxml.jackson.databind.JsonNode;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class OpenBeautyFactsClient {

    private static final String FIELDS =
            "code,product_name,brands,categories,ingredients_text,ingredients,image_front_url";

    private final RestClient restClient;

    public OpenBeautyFactsClient(
            @Value("${openbeautyfacts.base-url:https://world.openbeautyfacts.org}") String baseUrl,
            @Value("${openbeautyfacts.timeout-ms:5000}") long timeoutMs) {

        Duration timeout = Duration.ofMillis(Math.max(1000L, timeoutMs));

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(timeout);

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.USER_AGENT, "GlowModestStyle/1.0")
                .build();
    }

    public Optional<BeautyProduct> findByBarcode(String barcode) {

        if (barcode == null || !barcode.matches("\\d{8,14}")) {
            throw new IllegalArgumentException(
                    "Le code-barres doit contenir entre 8 et 14 chiffres.");
        }

        JsonNode response;

        try {
            response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/v3/product/{barcode}.json")
                            .queryParam("fields", FIELDS)
                            .build(barcode))
                    .retrieve()
                    .body(JsonNode.class);

        } catch (HttpClientErrorException.NotFound ex) {
            return Optional.empty();

        } catch (RestClientException ex) {
            throw new OpenBeautyFactsUnavailableException(
                    "Open Beauty Facts est temporairement indisponible.",
                    ex);
        }

        if (response == null
                || !"success".equalsIgnoreCase(response.path("status").asText())) {
            return Optional.empty();
        }

        JsonNode product = response.path("product");

        if (product.isMissingNode() || product.isNull()) {
            return Optional.empty();
        }

        List<String> ingredients = new ArrayList<>();
        JsonNode ingredientArray = product.path("ingredients");

        if (ingredientArray.isArray()) {
            for (JsonNode ingredient : ingredientArray) {
                String value = ingredient.isTextual()
                        ? ingredient.asText()
                        : ingredient.path("text").asText("");

                if (!value.isBlank()) {
                    ingredients.add(value.trim());
                }
            }
        }

        if (ingredients.isEmpty()) {
            String ingredientsText =
                    product.path("ingredients_text").asText("");

            for (String ingredient : ingredientsText.split(",")) {
                if (!ingredient.isBlank()) {
                    ingredients.add(ingredient.trim());
                }
            }
        }

        if (ingredients.isEmpty()) {
            return Optional.of(new BeautyProduct(
                    product.path("product_name").asText(""),
                    product.path("brands").asText(""),
                    product.path("categories").asText(""),
                    product.path("image_front_url").asText(""),
                    List.of()
            ));
        }

        return Optional.of(new BeautyProduct(
                product.path("product_name").asText(""),
                product.path("brands").asText(""),
                product.path("categories").asText(""),
                product.path("image_front_url").asText(""),
                List.copyOf(ingredients)
        ));
    }

    public record BeautyProduct(
            String productName,
            String brand,
            String category,
            String imageUrl,
            List<String> ingredients
    ) { }

    public static class OpenBeautyFactsUnavailableException
            extends RuntimeException {

        public OpenBeautyFactsUnavailableException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
