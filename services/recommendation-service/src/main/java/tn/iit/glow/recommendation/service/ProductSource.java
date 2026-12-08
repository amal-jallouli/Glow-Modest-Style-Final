package tn.iit.glow.recommendation.service;

import java.util.List;
import tn.iit.glow.recommendation.model.Product;

/**
 * Source des produits candidats.
 * Etape 2 : donnees de test en memoire.
 * Etape 5 : remplacer par un client REST vers le Catalog Service (catalog.url) + cache memoire.
 */
public interface ProductSource {
    List<Product> findAll();
}
