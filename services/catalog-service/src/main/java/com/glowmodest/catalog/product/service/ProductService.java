
package com.glowmodest.catalog.product.service;

import com.glowmodest.catalog.common.exception.ResourceNotFoundException;
import com.glowmodest.catalog.product.dto.ProductRequest;
import com.glowmodest.catalog.product.dto.ProductResponse;
import com.glowmodest.catalog.product.entity.Product;
import com.glowmodest.catalog.product.repository.ProductRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;

@Service
@Transactional
public class ProductService {
    private static final Set<String> CONFIGURED_PARTNERS = Set.of(
            "lune-modeste", "atelier-nova", "maison-eclat");

    private final ProductRepository repository;
    private final com.glowmodest.catalog.media.PartnerDirectory directory;

    @org.springframework.beans.factory.annotation.Autowired
    public ProductService(ProductRepository repository, com.glowmodest.catalog.media.PartnerDirectory directory) {
        this.repository = repository; this.directory = directory;
    }

    public ProductService(ProductRepository repository) {
        this.repository = repository; this.directory = null;
    }

    public ProductResponse create(ProductRequest request, String role, String actorPartnerSlug) {
        if (!"ADMIN".equals(role) && !"PARTNER".equals(role)) throw new AccessDeniedException("Accès professionnel requis.");
        Product product = new Product();
        apply(product, request);
        if ("PARTNER".equals(role)) {
            if (actorPartnerSlug == null || actorPartnerSlug.isBlank()) {
                throw new AccessDeniedException("Le compte partenaire n'est associé à aucune boutique.");
            }
            if (request.partnerSlug() != null && !request.partnerSlug().isBlank()
                    && !request.partnerSlug().equals(actorPartnerSlug)) {
                throw new AccessDeniedException("Un partenaire ne peut créer des produits que dans sa boutique.");
            }
            product.setPartnerSlug(actorPartnerSlug);
        } else {
            product.setPartnerSlug(requirePartnerSlug(request.partnerSlug()));
        }
        return toResponse(repository.save(product));
    }

    @Transactional(readOnly = true)
    public ProductResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> search(
            String q,
            String category,
            String brand,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String requestedPartnerSlug,
            String role,
            String actorPartnerSlug,
            Pageable pageable
    ) {
        if ("PARTNER".equals(role) && (actorPartnerSlug == null || actorPartnerSlug.isBlank())) {
            throw new AccessDeniedException("Le compte partenaire n'est associé à aucune boutique.");
        }
        return repository.search(
                blankToNull(q),
                blankToNull(category),
                blankToNull(brand),
                minPrice,
                maxPrice,
                "PARTNER".equals(role) ? actorPartnerSlug : blankToNull(requestedPartnerSlug),
                pageable
        ).map(this::toResponse);
    }

    public ProductResponse update(Long id, ProductRequest request, String role, String actorPartnerSlug) {
        Product product = findEntity(id);
        assertMayManage(product, role, actorPartnerSlug);
        String previousPartnerSlug = product.getPartnerSlug();
        apply(product, request);
        if ("PARTNER".equals(role)) {
            if (request.partnerSlug() != null && !request.partnerSlug().isBlank()
                    && !request.partnerSlug().equals(actorPartnerSlug)) {
                throw new AccessDeniedException("Un partenaire ne peut pas transférer un produit vers une autre boutique.");
            }
            product.setPartnerSlug(previousPartnerSlug);
        } else {
            product.setPartnerSlug(requirePartnerSlug(request.partnerSlug()));
        }
        return toResponse(repository.save(product));
    }

    public void delete(Long id, String role, String actorPartnerSlug) {
        Product product = findEntity(id);
        assertMayManage(product, role, actorPartnerSlug);
        repository.delete(product);
    }

    private void assertMayManage(Product product, String role, String actorPartnerSlug) {
        if ("ADMIN".equals(role)) return;
        if ("PARTNER".equals(role) && actorPartnerSlug != null && actorPartnerSlug.equals(product.getPartnerSlug())) return;
        throw new AccessDeniedException("Vous ne pouvez gérer que les produits de votre boutique.");
    }

    @Transactional(readOnly = true)
    public Product requireEntity(Long id) {
        return findEntity(id);
    }

    private Product findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product " + id + " not found")
                );
    }

    private void apply(Product product, ProductRequest request) {
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setCategory(request.category().trim());
        product.setBrand(request.brand());
        product.setPrice(request.price());

        product.setCurrency(
                request.currency() == null || request.currency().isBlank()
                        ? "TND"
                        : request.currency().toUpperCase()
        );

        product.setImageUrl(request.imageUrl());
    }

    private ProductResponse toResponse(Product p) {
        return new ProductResponse(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getCategory(),
                p.getBrand(),
                p.getPrice(),
                p.getCurrency(),
                p.getImageUrl(),
                p.getPartnerSlug(),
                p.getCreatedAt()
        );
    }

    private String requirePartnerSlug(String value) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chaque produit doit être affecté à un partenaire.");
        }
        String slug = value.trim().toLowerCase(java.util.Locale.ROOT);
        if (!(directory != null ? directory.isActive(slug) : CONFIGURED_PARTNERS.contains(slug))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Partenaire inconnu ou inactif.");
        }
        return slug;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
