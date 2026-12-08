package tn.iit.glow.planner.client;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tn.iit.glow.planner.api.PlanTypes.ProductCategory;
import tn.iit.glow.planner.client.UpstreamExceptions.NoCandidateProducts;
import tn.iit.glow.planner.client.UpstreamExceptions.Timeout;
import tn.iit.glow.planner.client.UpstreamExceptions.Unavailable;

@Component
public class CatalogClient {
    private static final ParameterizedTypeReference<CatalogPage<CatalogProduct>> PAGE_TYPE =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;

    public CatalogClient(@Qualifier("catalogRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public List<CatalogProduct> findCandidates(List<ProductCategory> categories, BigDecimal budget) {
        // Le budget concerne la tenue complete, pas un article individuel.
        List<CatalogProduct> products = new ArrayList<>(search(null, null));
        if (categories != null && !categories.isEmpty()) {
            products.removeIf(product -> product.category() == null
                    || categories.stream().noneMatch(category ->
                            category.name().equalsIgnoreCase(product.category().trim())));
        }
        if (products.isEmpty()) {
            throw new NoCandidateProducts();
        }
        return products.stream().distinct().toList();
    }

    private List<CatalogProduct> search(String category, BigDecimal budget) {
        try {
            CatalogPage<CatalogProduct> page = restClient.get()
                    .uri(uriBuilder -> {
                        var builder = uriBuilder.path("/api/v1/products")
                                .queryParam("page", 0)
                                .queryParam("size", 100);
                        if (budget != null) {
                            builder.queryParam("maxPrice", budget);
                        }
                        if (category != null) {
                            builder.queryParam("category", category);
                        }
                        return builder.build();
                    })
                    .retrieve()
                    .body(PAGE_TYPE);
            return page == null || page.content() == null ? List.of() : page.content();
        } catch (ResourceAccessException exception) {
            if (exception.getMessage() != null
                    && exception.getMessage().toLowerCase().contains("timed out")) {
                throw new Timeout("Catalog", exception);
            }
            throw new Unavailable("Catalog", exception);
        } catch (RestClientException exception) {
            throw new Unavailable("Catalog", exception);
        }
    }
}
