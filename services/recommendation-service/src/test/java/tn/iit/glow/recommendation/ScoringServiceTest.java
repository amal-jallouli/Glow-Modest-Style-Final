package tn.iit.glow.recommendation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import tn.iit.glow.recommendation.model.Product;
import tn.iit.glow.recommendation.model.ScoredProduct;
import tn.iit.glow.recommendation.service.ScoringService;

class ScoringServiceTest {

    private final ScoringService scoring = new ScoringService();

    private final Product casualBeige = new Product("A", "Hijab beige", "hijab", 25,
            "casual", List.of("beige"), List.of("quotidien"));
    private final Product elegantNoir = new Product("B", "Robe noire", "clothing", 120,
            "elegant", List.of("noir"), List.of("soiree"));

    @Test
    void bestMatchIsFirst() {
        List<ScoredProduct> r = scoring.scoreAll(List.of(elegantNoir, casualBeige),
                "casual", List.of("beige"), "quotidien", 100);
        assertEquals("A", r.get(0).product().id());
        // 40 style + 15 couleur + 25 occasion + 20 budget
        assertEquals(100.0, r.get(0).score());
    }

    @Test
    void overBudgetProductGetsNoBudgetPoints() {
        List<ScoredProduct> r = scoring.scoreAll(List.of(elegantNoir),
                "elegant", List.of(), "soiree", 50);
        assertEquals(65.0, r.get(0).score()); // 40 + 25, pas de +20
        assertTrue(r.get(0).reason().contains("hors budget"));
    }

    @Test
    void zeroBudgetMeansNoLimit() {
        assertTrue(scoring.inBudget(elegantNoir, 0));
    }
}
