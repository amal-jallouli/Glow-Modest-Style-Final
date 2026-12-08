package com.glowmodest.partnerstore.service;

import com.glowmodest.partnerstore.catalog.CatalogProductClient;
import com.glowmodest.partnerstore.exception.InvalidStockRequestException;
import com.glowmodest.partnerstore.exception.ProductNotFoundException;
import com.glowmodest.partnerstore.model.StockItem;
import com.glowmodest.partnerstore.repository.StockItemRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class StockService {
    private final StockItemRepository repository;
    private final CatalogProductClient catalog;

    public StockService(StockItemRepository repository, CatalogProductClient catalog) {
        this.repository = repository;
        this.catalog = catalog;
    }

    @Transactional(readOnly = true)
    public List<StockItem> list(String role, String partnerSlug) {
        if ("ADMIN".equals(role)) return repository.findAllByOrderByProductIdAsc();
        if ("PARTNER".equals(role) && partnerSlug != null && !partnerSlug.isBlank()) {
            return repository.findAllByPartnerSlugOrderByProductIdAsc(partnerSlug);
        }
        throw new AccessDeniedException("Accès professionnel requis.");
    }

    public StockItem save(String productId, int quantity, String requestedPartnerSlug,
                          String role, String actorPartnerSlug) {
        if (productId == null || productId.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "productId must not be empty");
        if (quantity < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "quantity must be zero or greater");

        if (!"ADMIN".equals(role) && !"PARTNER".equals(role)) {
            throw new AccessDeniedException("Accès professionnel requis.");
        }

        // Le catalogue est la source de vérité : le stock ne peut pas être rattaché
        // à une boutique différente de celle du produit.
        String catalogOwner = catalog.getProduct(productId.trim()).partnerSlug();
        if (catalogOwner == null || catalogOwner.isBlank()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce produit n'est affecté à aucune boutique dans le catalogue.");
        }
        String owner = catalogOwner.trim().toLowerCase(Locale.ROOT);

        if ("PARTNER".equals(role)) {
            if (actorPartnerSlug == null || actorPartnerSlug.isBlank()) {
                throw new AccessDeniedException("Le compte partenaire n'est associé à aucune boutique.");
            }
            if (!owner.equals(actorPartnerSlug)) {
                throw new AccessDeniedException("Un partenaire ne peut gérer que le stock de ses propres produits.");
            }
            if (requestedPartnerSlug != null && !requestedPartnerSlug.isBlank()
                    && !requestedPartnerSlug.equals(actorPartnerSlug)) {
                throw new AccessDeniedException("Un partenaire ne peut gérer que le stock de sa boutique.");
            }
        } else if (requestedPartnerSlug == null || requestedPartnerSlug.isBlank()
                || !owner.equals(requestedPartnerSlug.trim().toLowerCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le partenaire du stock doit correspondre au partenaire affecté au produit dans le catalogue.");
        }

        StockItem item = repository.findByProductId(productId.trim()).orElse(null);
        if (item == null) {
            item = new StockItem(productId.trim(), quantity, storeName(owner), owner);
        } else {
            // Le propriétaire courant est relu du catalogue. Cela répare aussi les anciennes
            // lignes de stock après un transfert de produit décidé par l'administrateur.
            item.setQuantity(quantity);
            item.setPartnerSlug(owner);
            item.setStoreName(storeName(owner));
        }
        return repository.save(item);
    }

    @Transactional(readOnly = true)
    public StockItem findStock(String productId, int requestedQuantity) {
        if (productId == null || productId.isBlank()) throw new InvalidStockRequestException("productId must not be empty");
        if (requestedQuantity <= 0) throw new InvalidStockRequestException("requestedQuantity must be greater than zero");
        return repository.findByProductId(productId).orElseThrow(() -> new ProductNotFoundException(productId));
    }

    private String storeName(String slug) {
        return switch (slug) {
            case "lune-modeste" -> "Lune Modeste";
            case "atelier-nova" -> "Atelier Nova";
            case "maison-eclat" -> "Maison Éclat";
            default -> slug;
        };
    }
}
