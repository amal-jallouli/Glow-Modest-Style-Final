package tn.iit.glow.recommendation.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import tn.iit.glow.recommendation.grpc.Criteria;
import tn.iit.glow.recommendation.model.Product;
import tn.iit.glow.recommendation.model.ScoredProduct;

class RecommendationEngineTest {

    @Test
    void usesAiRankingWhileKeepingTheExistingGrpcResult() {
        Product hijab = new Product(
                "1", "Hijab beige", "HIJAB", 33.0,
                "elegant", List.of("beige"), List.of("wedding"));

        Product top = new Product(
                "2", "Blazer beige", "TOP", 119.0,
                "elegant", List.of("beige"), List.of("wedding"));

        ProductSource source = mock(ProductSource.class);
        ScoringService scoring = mock(ScoringService.class);
        OpenAiFashionRanker ai = mock(OpenAiFashionRanker.class);

        when(source.findAll()).thenReturn(List.of(hijab, top));

        when(scoring.scoreAll(
                anyList(), any(), anyList(), any(), anyDouble()))
                .thenReturn(List.of(
                        new ScoredProduct(hijab, 60.0, "Fallback hijab"),
                        new ScoredProduct(top, 70.0, "Fallback blazer")));

        when(ai.isEnabled()).thenReturn(true);

        when(ai.rank(anyList(), any(Criteria.class)))
                .thenReturn(List.of(
                        new ScoredProduct(top, 98.0, "Couleur et occasion harmonieuses"),
                        new ScoredProduct(hijab, 94.0, "Complément élégant")));

        when(scoring.inBudget(any(Product.class), anyDouble()))
                .thenReturn(true);

        RecommendationEngine engine =
                new RecommendationEngine(source, scoring, ai);

        Criteria criteria = Criteria.newBuilder()
                .setStyle("elegant")
                .addColors("beige")
                .setOccasion("WEDDING")
                .setMaxBudget(500.0)
                .build();

        var result = engine.recommend(criteria, 2);

        assertEquals(2, result.size());
        assertEquals("2", result.get(0).getProductId());
        assertEquals("1", result.get(1).getProductId());
        assertEquals(1, result.get(0).getRank());
        assertEquals("Couleur et occasion harmonieuses",
                result.get(0).getReason());
    }
}
