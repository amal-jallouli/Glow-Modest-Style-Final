package com.glowmodest.catalog.routine.service;

import com.glowmodest.catalog.common.dto.AssociatedProductResponse;
import com.glowmodest.catalog.common.exception.ResourceNotFoundException;
import com.glowmodest.catalog.product.entity.Product;
import com.glowmodest.catalog.product.repository.ProductRepository;
import com.glowmodest.catalog.routine.dto.RoutineRequest;
import com.glowmodest.catalog.routine.dto.RoutineResponse;
import com.glowmodest.catalog.routine.entity.Routine;
import com.glowmodest.catalog.routine.repository.RoutineRepository;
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
public class RoutineService {

    private final RoutineRepository routineRepository;
    private final ProductRepository productRepository;

    public RoutineService(RoutineRepository routineRepository, ProductRepository productRepository) {
        this.routineRepository = routineRepository;
        this.productRepository = productRepository;
    }

    public RoutineResponse create(RoutineRequest request) {
        Routine routine = new Routine();
        apply(routine, request);
        return toResponse(routineRepository.save(routine));
    }

    @Transactional(readOnly = true)
    public RoutineResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<RoutineResponse> search(String q, String routineType, Pageable pageable) {
        return routineRepository.search(blankToNull(q), blankToNull(routineType), pageable)
                .map(this::toResponse);
    }

    public RoutineResponse update(Long id, RoutineRequest request) {
        Routine routine = findEntity(id);
        apply(routine, request);
        return toResponse(routineRepository.save(routine));
    }

    public void delete(Long id) {
        routineRepository.delete(findEntity(id));
    }

    private Routine findEntity(Long id) {
        return routineRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Routine " + id + " not found"));
    }

    private void apply(Routine routine, RoutineRequest request) {
        routine.setTitle(request.title().trim());
        routine.setDescription(request.description());
        routine.setRoutineType(blankToNull(request.routineType()));
        routine.setInstructions(blankToNull(request.instructions()));
        routine.setDurationMinutes(request.durationMinutes());
        routine.setProducts(resolveProducts(request.productIds()));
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

    private RoutineResponse toResponse(Routine routine) {
        List<AssociatedProductResponse> products = routine.getProducts().stream()
                .map(AssociatedProductResponse::from)
                .toList();
        return new RoutineResponse(
                routine.getId(), routine.getTitle(), routine.getDescription(), routine.getRoutineType(),
                routine.getInstructions(), routine.getDurationMinutes(), products, routine.getCreatedAt()
        );
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
