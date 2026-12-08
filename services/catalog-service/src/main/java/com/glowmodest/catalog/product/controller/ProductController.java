package com.glowmodest.catalog.product.controller;

import com.glowmodest.catalog.product.dto.ProductRequest;
import com.glowmodest.catalog.product.dto.ProductResponse;
import com.glowmodest.catalog.product.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {
    private final ProductService productService;

    public ProductController(ProductService productService) { this.productService = productService; }

    @PostMapping
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody ProductRequest request,
                                  @AuthenticationPrincipal Jwt jwt) {
        return productService.create(request, role(jwt), partnerSlug(jwt));
    }

    @GetMapping("/{id}")
    public ProductResponse getById(@PathVariable Long id) { return productService.getById(id); }

    @GetMapping
    public Page<ProductResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String partnerSlug,
            @PageableDefault(size = 10, sort = "name", direction = Sort.Direction.ASC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return productService.search(q, category, brand, minPrice, maxPrice,
                partnerSlug, role(jwt), partnerSlug(jwt), pageable);
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request,
                                   @AuthenticationPrincipal Jwt jwt) {
        return productService.update(id, request, role(jwt), partnerSlug(jwt));
    }

    @DeleteMapping("/{id}")
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        productService.delete(id, role(jwt), partnerSlug(jwt));
    }

    private String role(Jwt jwt) { return jwt == null ? null : jwt.getClaimAsString("role"); }
    private String partnerSlug(Jwt jwt) { return jwt == null ? null : jwt.getClaimAsString("partnerSlug"); }
}
