package com.glowmodest.catalog.product;

import com.glowmodest.catalog.product.controller.ProductController;
import com.glowmodest.catalog.product.dto.ProductRequest;
import com.glowmodest.catalog.product.dto.ProductResponse;
import com.glowmodest.catalog.product.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProductControllerTest {
    @Test
    void searchReturnsProductsPage() {
        ProductService service = mock(ProductService.class);
        ProductController controller = new ProductController(service);
        ProductResponse product = new ProductResponse(1L, "Hijab", "Cotton hijab", "Hijab", "Brand A",
                new BigDecimal("25.00"), "TND", null, null, Instant.now());
        when(service.search(null, null, null, null, null, null, null, null, PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of(product)));
        assertEquals(1, controller.search(null, null, null, null, null, null,
                PageRequest.of(0, 20), null).getTotalElements());
    }
}
