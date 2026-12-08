package tn.iit.glow.recommendation.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tn.iit.glow.recommendation.grpc.Criteria;
import tn.iit.glow.recommendation.grpc.Recommendation;
import tn.iit.glow.recommendation.model.Product;
import tn.iit.glow.recommendation.model.ScoredProduct;

/** Classe les produits avec IA et conserve le scoring Java comme fallback. */
@Service
public class RecommendationEngine {

    private static final Logger log =
            LoggerFactory.getLogger(RecommendationEngine.class);

    public static final int DEFAULT_LIMIT = 5;
    public static final int MAX_ALTERNATIVES = 3;

    private final ProductSource source;
    private final ScoringService scoring;
    private final OpenAiFashionRanker aiRanker;

    @Autowired
    public RecommendationEngine(
            ProductSource source,
            ScoringService scoring,
            OpenAiFashionRanker aiRanker) {
        this.source = source;
        this.scoring = scoring;
        this.aiRanker = aiRanker;
    }

    /** Constructeur de compatibilité pour les tests et consommateurs existants. */
    public RecommendationEngine(ProductSource source, ScoringService scoring) {
        this(source, scoring, null);
    }

    public List<Recommendation> recommend(Criteria criteria, int limit) {
        int max = limit > 0 ? limit : DEFAULT_LIMIT;

        List<Product> products = source.findAll();

        // Scoring Java conservé comme base de secours et pour compléter les résultats IA.
        List<ScoredProduct> fallback = new ArrayList<>(scoring.scoreAll(
                products,
                criteria.getStyle(),
                criteria.getColorsList(),
                criteria.getOccasion(),
                criteria.getMaxBudget()));

        List<ScoredProduct> ranked = fallback;
        boolean aiSucceeded = false;

        if (aiRanker != null && aiRanker.isEnabled() && !fallback.isEmpty()) {
            try {
                List<Product> candidates = fallback.stream()
                        .limit(OpenAiFashionRanker.MAX_CANDIDATES)
                        .map(ScoredProduct::product)
                        .toList();

                List<ScoredProduct> aiResults = aiRanker.rank(candidates, criteria);

                if (aiResults.isEmpty()) {
                    throw new IllegalStateException(
                            "Le classement IA est vide.");
                }

                List<ScoredProduct> merged = new ArrayList<>();
                Set<String> included = new HashSet<>();

                // Respecter l'ordre donné par l'IA, sans accepter d'identifiant dupliqué.
                for (ScoredProduct item : aiResults) {
                    if (item != null && item.product() != null
                            && included.add(item.product().id())) {
                        merged.add(item);
                    }
                }

                // Tous les produits non classés par l'IA restent disponibles grâce au fallback.
                for (ScoredProduct item : fallback) {
                    if (included.add(item.product().id())) {
                        merged.add(item);
                    }
                }

                if (!merged.isEmpty()) {
                    ranked = merged;
                    aiSucceeded = true;
                    log.info("OpenAI Fashion Ranking utilisé : {} produit(s) classé(s).",
                            aiResults.size());
                }

            } catch (RuntimeException exception) {
                log.warn(
                        "OpenAI Fashion Ranking indisponible. Fallback ScoringService activé : {}",
                        exception.getMessage());
            }
        }

        // Conserver la variété historique lorsque l'IA n'a pas pu répondre.
        if (!aiSucceeded) {
            Map<String, Double> varietyBonus = new HashMap<>();

            for (ScoredProduct product : ranked) {
                varietyBonus.put(
                        product.product().id(),
                        ThreadLocalRandom.current().nextDouble(0.0, 8.0));
            }

            ranked.sort(Comparator.comparingDouble((ScoredProduct product) ->
                    product.score() + varietyBonus.getOrDefault(
                            product.product().id(), 0.0)).reversed());
        }

        List<Recommendation> out = new ArrayList<>();
        List<ScoredProduct> alternatives = new ArrayList<>();
        int rank = 1;

        for (ScoredProduct item : ranked) {
            if (scoring.inBudget(item.product(), criteria.getMaxBudget())
                    && rank <= max) {
                out.add(toProto(item, rank++, false));
            } else {
                alternatives.add(item);
            }
        }

        int alternativeCount = 0;

        for (ScoredProduct item : alternatives) {
            if (alternativeCount >= MAX_ALTERNATIVES) break;

            out.add(toProto(item, rank++, true));
            alternativeCount++;
        }

        return out;
    }

    private Recommendation toProto(
            ScoredProduct item, int rank, boolean alternative) {

        return Recommendation.newBuilder()
                .setProductId(item.product().id())
                .setName(item.product().name())
                .setCategory(item.product().category())
                .setPrice(item.product().price())
                .setScore(item.score())
                .setRank(rank)
                .setIsAlternative(alternative)
                .setReason(item.reason())
                .build();
    }
}
