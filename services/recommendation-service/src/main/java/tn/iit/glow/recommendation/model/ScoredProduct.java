package tn.iit.glow.recommendation.model;

/** Produit avec son score et la raison du classement. */
public record ScoredProduct(Product product, double score, String reason) {
}
