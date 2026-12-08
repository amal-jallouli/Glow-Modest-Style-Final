package tn.iit.glow.recommendation.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import tn.iit.glow.recommendation.model.Product;
import tn.iit.glow.recommendation.model.ScoredProduct;

/**
 * Regles de scoring (a documenter dans le README / rapport) :
 *  - style identique            : +40
 *  - chaque couleur preferee    : +15 (maximum 30)
 *  - occasion dans les tags     : +25
 *  - prix dans le budget        : +20
 *  - prix hors budget           : exclu des recommandations principales
 */
@Service
public class ScoringService {

    public static final int STYLE_POINTS = 40;
    public static final int COLOR_POINTS = 15;
    public static final int COLOR_MAX = 30;
    public static final int OCCASION_POINTS = 25;
    public static final int BUDGET_POINTS = 20;

    /** Tous les produits scores, tries du meilleur au moins bon. */
    public List<ScoredProduct> scoreAll(List<Product> products, String style,
                                        List<String> colors, String occasion, double maxBudget) {
        List<ScoredProduct> result = new ArrayList<>();
        for (Product p : products) {
            double score = 0;
            List<String> reasons = new ArrayList<>();

            if (!isBlank(style) && style.equalsIgnoreCase(p.style())) {
                score += STYLE_POINTS;
                reasons.add("style correspondant");
            }
            int colorScore = 0;
            for (String c : colors) {
                if (p.colors().stream().anyMatch(pc -> pc.equalsIgnoreCase(c))) {
                    colorScore += COLOR_POINTS;
                }
            }
            colorScore = Math.min(colorScore, COLOR_MAX);
            if (colorScore > 0) {
                score += colorScore;
                reasons.add("couleur preferee");
            }
            if (!isBlank(occasion) && p.tags().stream().anyMatch(t -> t.equalsIgnoreCase(occasion))) {
                score += OCCASION_POINTS;
                reasons.add("adapte a l'occasion");
            }
            if (maxBudget <= 0 || p.price() <= maxBudget) {
                score += BUDGET_POINTS;
                reasons.add("dans le budget");
            } else {
                reasons.add("hors budget");
            }
            result.add(new ScoredProduct(p, score, String.join(", ", reasons)));
        }
        result.sort(Comparator.comparingDouble(ScoredProduct::score).reversed()
                .thenComparing(sp -> sp.product().name().toLowerCase(Locale.ROOT)));
        return result;
    }

    public boolean inBudget(Product p, double maxBudget) {
        return maxBudget <= 0 || p.price() <= maxBudget;
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
