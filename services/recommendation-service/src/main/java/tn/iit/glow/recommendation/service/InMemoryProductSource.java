package tn.iit.glow.recommendation.service;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tn.iit.glow.recommendation.model.Product;

/** Donnees de test (a remplacer par le Catalog). */
@Component
@Profile("demo")
public class InMemoryProductSource implements ProductSource {

    private final List<Product> products = List.of(
            new Product("P1", "Hijab jersey beige", "hijab", 25.0, "casual",
                    List.of("beige"), List.of("quotidien")),
            new Product("P2", "Hijab satin noir", "hijab", 45.0, "elegant",
                    List.of("noir"), List.of("soiree", "mariage")),
            new Product("P3", "Abaya lin sable", "clothing", 90.0, "casual",
                    List.of("beige", "sable"), List.of("quotidien", "travail")),
            new Product("P4", "Robe longue bordeaux", "clothing", 120.0, "elegant",
                    List.of("bordeaux"), List.of("soiree", "mariage")),
            new Product("P5", "Serum hydratant", "skincare", 30.0, "natural",
                    List.of(), List.of("quotidien", "routine")),
            new Product("P6", "Palette makeup nude", "makeup", 35.0, "natural",
                    List.of("beige", "rose"), List.of("soiree", "quotidien")),
            new Product("P7", "Hijab coton blanc", "hijab", 20.0, "casual",
                    List.of("blanc"), List.of("quotidien", "travail")));

    @Override
    public List<Product> findAll() {
        return products;
    }
}
