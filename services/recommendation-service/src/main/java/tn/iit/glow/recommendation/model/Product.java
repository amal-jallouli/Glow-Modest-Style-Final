package tn.iit.glow.recommendation.model;

import java.util.List;

/** Produit candidat au classement (vient du Catalog, ou de donnees de test pour l'instant). */
public record Product(
        String id,
        String name,
        String category,
        double price,
        String style,
        List<String> colors,
        List<String> tags) {
}
