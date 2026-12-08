package com.glowmodest.partnerstore.config;

import com.glowmodest.partnerstore.model.StockItem;
import com.glowmodest.partnerstore.repository.StockItemRepository;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;

@Configuration
public class DataInitializer {
    private static final Map<String,Integer> CATALOG_STOCK = new TreeMap<>(Map.ofEntries(
        Map.entry("1",10), Map.entry("2",8), Map.entry("3",14), Map.entry("4",6), Map.entry("5",5),
        Map.entry("6",10), Map.entry("7",7), Map.entry("8",4), Map.entry("9",3), Map.entry("10",2),
        Map.entry("11",20), Map.entry("12",0), Map.entry("13",8), Map.entry("14",5), Map.entry("15",12),
        Map.entry("16",15), Map.entry("17",9), Map.entry("18",7), Map.entry("19",18), Map.entry("20",11),
        Map.entry("21",4), Map.entry("22",8), Map.entry("23",6), Map.entry("24",3), Map.entry("25",14),
        Map.entry("26",6), Map.entry("27",9), Map.entry("28",5), Map.entry("29",7), Map.entry("30",3),
        Map.entry("31",4), Map.entry("32",6), Map.entry("33",20), Map.entry("34",16), Map.entry("35",12),
        Map.entry("36",8), Map.entry("37",10), Map.entry("38",9), Map.entry("39",13), Map.entry("40",15),
        Map.entry("41",6), Map.entry("42",17)));

    @Bean
    CommandLineRunner loadDemoStock(StockItemRepository repo) {
        return args -> {
            seed(repo, "DRESS-001", 12, "lune-modeste");
            seed(repo, "HIJAB-001", 3, "lune-modeste");
            CATALOG_STOCK.forEach((productId, quantity) -> seed(repo, productId, quantity, ownerFor(productId)));

            // Upgrade des anciennes lignes du stock partagé vers un propriétaire explicite.
            for (StockItem item : repo.findAll()) {
                // Les références du catalogue de démonstration suivent exactement leur propriétaire
                // dans Catalog Service, y compris lorsqu'une ancienne ligne avait un slug différent.
                if (item.getPartnerSlug() == null || item.getPartnerSlug().isBlank()) {
                    String owner = ownerFor(item.getProductId());
                    if (!owner.equals(item.getPartnerSlug()) || !storeName(owner).equals(item.getStoreName())) {
                        item.setPartnerSlug(owner);
                        item.setStoreName(storeName(owner));
                        repo.save(item);
                    }
                }
            }
        };
    }

    private void seed(StockItemRepository repo, String id, int quantity, String owner) {
        if (repo.findByProductId(id).isEmpty()) {
            repo.save(new StockItem(id, quantity, storeName(owner), owner));
        }
    }

    private String ownerFor(String id) {
        try {
            int numeric = Integer.parseInt(id);
            if (java.util.Set.of(2, 3, 6, 7, 12, 33, 34, 35, 36, 37, 38, 39, 40, 41, 42).contains(numeric)) {
                return "maison-eclat";
            }
            if (java.util.Set.of(10, 11, 19, 24, 28, 30, 31, 32).contains(numeric)) {
                return "atelier-nova";
            }
        } catch (NumberFormatException ignored) { }
        return "lune-modeste";
    }

    private String storeName(String slug) {
        return switch (slug) {
            case "lune-modeste" -> "Lune Modeste";
            case "atelier-nova" -> "Atelier Nova";
            default -> "Maison Éclat";
        };
    }
}
