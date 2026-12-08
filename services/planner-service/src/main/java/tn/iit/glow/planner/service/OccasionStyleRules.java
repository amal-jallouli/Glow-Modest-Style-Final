package tn.iit.glow.planner.service;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import tn.iit.glow.planner.api.PlanTypes.Occasion;
import tn.iit.glow.planner.client.CatalogProduct;

/**
 * Regles de style par occasion : chaque occasion favorise des matieres, des coupes et des pieces
 * (mots-cles recherches dans le nom et la description des produits du catalogue), et en penalise
 * d'autres (par exemple une pochette de soiree pour le campus).
 * Le score d'affinite ne retire jamais un produit : il ne fait que modifier l'ordre de preference.
 */
final class OccasionStyleRules {

    private record Rule(List<String> preferred, List<String> avoided) { }

    private static final List<String> EVENING = List.of(
            "soiree", "brode", "pochette", "dore", "emeraude", "paillette", "sequin");
    private static final List<String> CASUAL_WEAR = List.of(
            "jean", "sweat", "tote", "toile", "jersey");

    private static final Map<Occasion, Rule> RULES = Map.of(
            Occasion.UNIVERSITY, new Rule(
                    List.of("jersey", "sweat", "jean", "tote", "toile", "oversize", "cardigan", "gris", "fluide"),
                    EVENING),
            Occasion.DAILY, new Rule(
                    List.of("jersey", "sweat", "jean", "tote", "toile", "oversize", "cardigan", "fluide"),
                    EVENING),
            Occasion.WORK, new Rule(
                    List.of("mousseline", "blazer", "tailleur", "cabas", "chemise", "marine", "cuir", "noir"),
                    List.of("soiree", "brode", "pochette", "dore", "emeraude", "paillette", "sweat", "jean", "tote")),
            Occasion.CASUAL, new Rule(
                    List.of("modal", "tunique", "lin", "plisse", "bandouliere", "rose", "sauge", "cardigan", "lilas"),
                    List.of("soiree", "brode", "pochette", "emeraude", "paillette", "blazer", "tailleur")),
            Occasion.TRAVEL, new Rule(
                    List.of("jersey", "lin", "tunique", "tote", "fluide", "oversize"),
                    EVENING),
            Occasion.WEDDING, new Rule(
                    List.of("satin", "soiree", "brode", "pochette", "dore", "emeraude", "robe longue", "abaya"),
                    CASUAL_WEAR),
            Occasion.EID, new Rule(
                    List.of("satin", "brode", "abaya", "robe longue", "pochette", "dore", "mousseline"),
                    CASUAL_WEAR),
            Occasion.PARTY, new Rule(
                    List.of("satin", "soiree", "pochette", "dore", "emeraude", "robe", "bandouliere"),
                    CASUAL_WEAR));

    private OccasionStyleRules() { }

    /** +2 par mot-cle favorise trouve, -3 par mot-cle a eviter. */
    static int affinity(Occasion occasion, CatalogProduct product) {
        Rule rule = occasion == null ? null : RULES.get(occasion);
        if (rule == null || product == null) {
            return 0;
        }
        String text = normalize(product.name() + " " + (product.description() == null ? "" : product.description()));
        int score = 0;
        for (String keyword : rule.preferred()) {
            if (text.contains(keyword)) {
                score += 2;
            }
        }
        for (String keyword : rule.avoided()) {
            if (text.contains(keyword)) {
                score -= 3;
            }
        }
        return score;
    }

    static String normalize(String value) {
        String stripped = Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return stripped.toLowerCase(Locale.ROOT);
    }
}
