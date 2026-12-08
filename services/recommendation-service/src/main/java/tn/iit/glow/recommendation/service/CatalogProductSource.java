package tn.iit.glow.recommendation.service;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tn.iit.glow.recommendation.model.Product;

@Component
public class CatalogProductSource implements ProductSource {
    private static final ParameterizedTypeReference<CatalogPage<CatalogItem>> PAGE_TYPE =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;

    @Autowired
    public CatalogProductSource(
            RestClient.Builder builder,
            @Value("${catalog.url}") String catalogUrl,
            @Value("${catalog.timeout-ms:2000}") int timeoutMillis) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(timeoutMillis));
        requestFactory.setReadTimeout(Duration.ofMillis(timeoutMillis));
        this.restClient = builder.clone().baseUrl(catalogUrl).requestFactory(requestFactory).build();
    }

    CatalogProductSource(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public List<Product> findAll() {
        List<Product> products = new ArrayList<>();
        int pageNumber = 0;
        int totalPages;
        do {
            int currentPage = pageNumber;
            CatalogPage<CatalogItem> page = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/api/v1/products")
                            .queryParam("page", currentPage)
                            .queryParam("size", 100)
                            .build())
                    .retrieve()
                    .body(PAGE_TYPE);
            if (page == null) {
                return products;
            }
            if (page.content() != null) {
                for (CatalogItem item : page.content()) {
                    if (item.id() != null && item.name() != null && item.category() != null && item.price() != null) {
                        String searchableText = normalize(item.name() + " " + safe(item.description()));
                        products.add(new Product(
                                item.id().toString(),
                                item.name(),
                                item.category(),
                                item.price().doubleValue(),
                                inferStyle(searchableText),
                                inferPalettes(searchableText),
                                inferOccasions(searchableText, item.category())));
                    }
                }
            }
            totalPages = page.totalPages();
            pageNumber++;
        } while (pageNumber < totalPages);
        return products;
    }

    private static String inferStyle(String text) {
        if (containsAny(text, "rose", "poudre", "lilas", "peche", "cardigan", "jupe", "feminin")) {
            return "Soft & féminin";
        }
        if (containsAny(text, "satin", "robe", "tailleur", "blazer", "strass", "soiree", "elegant", "dore")) {
            return "Élégant";
        }
        if (containsAny(text, "jersey", "sweat", "jean", "oversize", "coton", "tote", "lin", "confort")) {
            return "Casual confortable";
        }
        return "Minimaliste chic";
    }

    /** Les couleurs de l'interface sont des palettes, pas des noms de teintes individuelles. */
    private static List<String> inferPalettes(String text) {
        List<String> palettes = new ArrayList<>();
        if (containsAny(text, "beige", "creme", "nude", "ivoire", "gris", "taupe", "camel", "ecru", "blanc", "noir")) {
            palettes.add("Neutres");
        }
        if (containsAny(text, "rose", "poudre", "lilas", "peche", "pastel")) {
            palettes.add("Pastels");
        }
        if (containsAny(text, "moka", "sable", "camel", "taupe", "terre", "terracotta", "marron", "sauge", "olive", "lin")) {
            palettes.add("Terre");
        }
        if (containsAny(text, "noir", "blanc", "bleu", "marine", "emeraude", "bordeaux", "dore", "argente")) {
            palettes.add("Contrastes");
        }
        return List.copyOf(palettes);
    }

    private static List<String> inferOccasions(String text, String category) {
        List<String> occasions = new ArrayList<>();
        String normalizedCategory = normalize(category);
        if (containsAny(text, "robe", "soiree", "strass", "mariage", "ceremonie", "satin dore")) {
            occasions.add("WEDDING");
        }
        if (containsAny(text, "chemise", "tailleur", "blazer", "pantalon", "bureau", "professionnel")) {
            occasions.add("WORK");
        }
        if (containsAny(text, "jersey", "sweat", "jean", "oversize", "cardigan", "tote", "lin", "jupe", "coton")) {
            occasions.add("CASUAL");
            occasions.add("UNIVERSITY");
        }
        if (occasions.isEmpty() && List.of("hijab", "top", "bottom", "bag", "dress", "clothing", "accessory")
                .contains(normalizedCategory)) {
            occasions.add("UNIVERSITY");
            occasions.add("CASUAL");
        }
        return List.copyOf(occasions);
    }

    private static boolean containsAny(String text, String... tokens) {
        for (String token : tokens) {
            if (text.contains(token)) return true;
        }
        return false;
    }

    private static String normalize(String value) {
        return Normalizer.normalize(safe(value), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private record CatalogPage<T>(List<T> content, int totalPages) {}

    private record CatalogItem(Long id, String name, String description, String category, BigDecimal price) {}
}
