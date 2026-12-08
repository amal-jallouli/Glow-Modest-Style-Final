package tn.iit.glow.assistant.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Fournit au modèle un extrait du catalogue réel (Catalog Service, REST) afin qu'il recommande
 * uniquement des produits existants. Le résultat est mis en cache quelques minutes ;
 * si le catalogue est indisponible, l'assistant répond sans liste de produits.
 */
@Component
public class CatalogContext {

    public record CatalogProduct(long id, String name, String category, double price, String description) { }

    private static final Logger log = LoggerFactory.getLogger(CatalogContext.class);
    private static final Duration TTL = Duration.ofMinutes(5);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final ObjectMapper mapper;
    private final String catalogUrl;
    private volatile List<CatalogProduct> cache = List.of();
    private volatile Instant loadedAt = Instant.EPOCH;

    public CatalogContext(ObjectMapper mapper, @Value("${glow.assistant.catalog-url:}") String catalogUrl) {
        this.mapper = mapper;
        this.catalogUrl = catalogUrl == null ? "" : catalogUrl.replaceAll("/+$", "");
    }

    public List<CatalogProduct> products() {
        if (catalogUrl.isEmpty()) return List.of();
        if (!cache.isEmpty() && Instant.now().isBefore(loadedAt.plus(TTL))) return cache;
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(catalogUrl + "/api/v1/products?page=0&size=100&sort=id"))
                    .timeout(Duration.ofSeconds(4)).GET().build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() / 100 != 2) return cache;
            List<CatalogProduct> products = new ArrayList<>();
            for (JsonNode item : mapper.readTree(response.body()).path("content")) {
                if (!item.hasNonNull("id") || !item.hasNonNull("name")) continue;
                products.add(new CatalogProduct(item.path("id").asLong(), item.path("name").asText(),
                        item.path("category").asText(""), item.path("price").asDouble(0),
                        item.path("description").asText("")));
            }
            cache = List.copyOf(products);
            loadedAt = Instant.now();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (Exception ex) {
            log.warn("Catalogue indisponible pour l'assistant : {}", ex.getMessage());
        }
        return cache;
    }
}
