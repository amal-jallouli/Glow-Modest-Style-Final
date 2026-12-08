package com.glowmodest.catalog.look.service;

import com.glowmodest.catalog.common.dto.AssociatedProductResponse;
import com.glowmodest.catalog.common.exception.ResourceNotFoundException;
import com.glowmodest.catalog.look.dto.LookRequest;
import com.glowmodest.catalog.look.dto.LookResponse;
import com.glowmodest.catalog.look.entity.Look;
import com.glowmodest.catalog.look.repository.LookRepository;
import com.glowmodest.catalog.product.entity.Product;
import com.glowmodest.catalog.product.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class LookService {

    private final LookRepository lookRepository;
    private final ProductRepository productRepository;

    public LookService(LookRepository lookRepository, ProductRepository productRepository) {
        this.lookRepository = lookRepository;
        this.productRepository = productRepository;
    }

    public LookResponse create(LookRequest request) {
        Look look = new Look();
        apply(look, request);
        return toResponse(lookRepository.save(look));
    }

    @Transactional(readOnly = true)
    public LookResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<LookResponse> search(String q, String occasion, Pageable pageable) {
        return lookRepository.search(blankToNull(q), blankToNull(occasion), pageable)
                .map(this::toResponse);
    }

    public LookResponse update(Long id, LookRequest request) {
        Look look = findEntity(id);
        apply(look, request);
        return toResponse(lookRepository.save(look));
    }

    public void delete(Long id) {
        lookRepository.delete(findEntity(id));
    }

    private Look findEntity(Long id) {
        return lookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Look " + id + " not found"));
    }

    private void apply(Look look, LookRequest request) {
        look.setTitle(request.title().trim());
        look.setDescription(request.description());
        look.setOccasion(blankToNull(request.occasion()));
        look.setImageUrl(blankToNull(request.imageUrl()));
        look.setProducts(resolveProducts(request.productIds()));
    }

    private Set<Product> resolveProducts(Set<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return new LinkedHashSet<>();
        }
        List<Product> found = productRepository.findAllById(productIds);
        if (found.size() != productIds.size()) {
            Set<Long> foundIds = found.stream().map(Product::getId).collect(Collectors.toSet());
            Set<Long> missingIds = new LinkedHashSet<>(productIds);
            missingIds.removeAll(foundIds);
            throw new ResourceNotFoundException("Products not found: " + missingIds);
        }
        return new LinkedHashSet<>(found);
    }

    private LookResponse toResponse(Look look) {
        List<AssociatedProductResponse> products = look.getProducts().stream()
                .map(AssociatedProductResponse::from)
                .toList();
        return new LookResponse(
                look.getId(), look.getTitle(), look.getDescription(), look.getOccasion(),
                look.getImageUrl(), products, look.getCreatedAt()
        );
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
