package com.glowmodest.partnerstore.config;

import com.glowmodest.partnerstore.model.StockItem;
import com.glowmodest.partnerstore.repository.StockItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.util.List;
import java.util.Map;

/** Synchronises initial stock from the real catalogue, without resetting any existing quantity. */
@Component
public class ImportedProductStockInitializer {
    private static final Logger log = LoggerFactory.getLogger(ImportedProductStockInitializer.class);
    private final StockItemRepository repository;
    private final RestClient client;
    private volatile boolean complete = false;
    private static final Map<String,String> STORES = Map.of(
        "atelier-nova", "Atelier Nova", "lune-modeste", "Lune Modeste", "maison-eclat", "Maison Éclat");

    public ImportedProductStockInitializer(StockItemRepository repository, RestClient.Builder builder,
            @Value("${catalog.service.base-url:http://localhost:8082}") String baseUrl) {
        this.repository = repository;
        this.client = builder.requestFactory(networkRequestFactory()).baseUrl(baseUrl).build();
    }

    @Scheduled(initialDelay = 10000, fixedDelay = 30000)
    public void seedImportedStock() {
        if (complete) return;
        try {
            int imported = 0;
            int inserted = 0;
            for (int page = 0; page < 10000; page++) {
                CatalogPage response = client.get().uri("/api/v1/products?page={page}&size=100&sort=id,asc", page)
                        .retrieve().body(CatalogPage.class);
                if (response == null || response.content() == null) return;
                for (CatalogProduct p : response.content()) {
                    if (p.imageUrl() == null || !p.imageUrl().startsWith("/images/partner-catalog/")) continue;
                    String owner = p.partnerSlug();
                    if (owner == null || !STORES.containsKey(owner)) continue;
                    imported++;
                    String id = p.id().toString();
                    if (repository.findByProductId(id).isEmpty()) {
                        int quantity = initialQuantity(p.imageUrl(), p.category());
                        repository.save(new StockItem(id, quantity, STORES.get(owner), owner));
                        inserted++;
                    }
                }
                if (response.last() || page + 1 >= response.totalPages()) {
                    // If catalog is an old image, do not falsely mark the import complete.
                    complete = imported >= 136;
                    log.info("Catalogue SOA : {} articles avec image importée, {} stocks initialisés.", imported, inserted);
                    return;
                }
            }
        } catch (Exception failure) {
            log.warn("Initialisation des stocks SOA reportée : {}", failure.getMessage());
        }
    }

    static int initialQuantity(String url, String category) {
        java.util.regex.Matcher match = java.util.regex.Pattern.compile("-(\\d{3})\\.[^.]+$").matcher(url);
        int n = match.find() ? Integer.parseInt(match.group(1)) : 1;
        int base = switch (category == null ? "" : category) {
            case "HIJAB", "MAKEUP", "SKINCARE" -> 12;
            case "DRESS" -> 5;
            default -> 8;
        };
        return base + n % 9;
    }

    public record CatalogPage(List<CatalogProduct> content, int totalPages, boolean last) {}
    public record CatalogProduct(Long id, String category, String imageUrl, String partnerSlug) {}
    private static org.springframework.http.client.SimpleClientHttpRequestFactory networkRequestFactory() {
        var factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000); factory.setReadTimeout(10000); return factory;
    }
}
