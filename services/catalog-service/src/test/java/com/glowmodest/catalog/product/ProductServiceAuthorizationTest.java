package com.glowmodest.catalog.product;

import com.glowmodest.catalog.product.dto.ProductRequest;
import com.glowmodest.catalog.product.entity.Product;
import com.glowmodest.catalog.product.repository.ProductRepository;
import com.glowmodest.catalog.product.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ProductServiceAuthorizationTest {
    @Test
    void partnerCannotDeleteAnotherPartnersProduct() {
        ProductRepository repository = mock(ProductRepository.class);
        ProductService service = new ProductService(repository);
        Product product = new Product();
        product.setPartnerSlug("lune-modeste");
        when(repository.findById(10L)).thenReturn(Optional.of(product));

        assertThrows(AccessDeniedException.class, () -> service.delete(10L, "PARTNER", "atelier-nova"));
        verify(repository, never()).delete(any(Product.class));
    }

    @Test
    void partnerCannotCreateProductForAnotherPartner() {
        ProductRepository repository = mock(ProductRepository.class);
        ProductService service = new ProductService(repository);
        ProductRequest request = new ProductRequest("Hijab 01", "Demo", "HIJAB", "Lune Modeste",
                new BigDecimal("25.00"), "TND", "/images/demo.jpg", "atelier-nova");

        assertThrows(AccessDeniedException.class, () -> service.create(request, "PARTNER", "lune-modeste"));
        verify(repository, never()).save(any(Product.class));
    }
    @Test
    void adminMustAssignProductToOneOfTheConfiguredPartners() {
        ProductRepository repository = mock(ProductRepository.class);
        ProductService service = new ProductService(repository);
        ProductRequest request = new ProductRequest("Item", "Demo", "HIJAB", "Glow",
                new BigDecimal("25.00"), "TND", "/images/demo.jpg", "unknown-shop");

        assertThrows(ResponseStatusException.class, () -> service.create(request, "ADMIN", null));
        verify(repository, never()).save(any(Product.class));
    }

    @Test
    void adminCannotCreateUnassignedProduct() {
        ProductRepository repository = mock(ProductRepository.class);
        ProductService service = new ProductService(repository);
        ProductRequest request = new ProductRequest("Item", "Demo", "HIJAB", "Glow",
                new BigDecimal("25.00"), "TND", "/images/demo.jpg", " ");

        assertThrows(ResponseStatusException.class, () -> service.create(request, "ADMIN", null));
        verify(repository, never()).save(any(Product.class));
    }

    @Test
    void partnerWithoutStoreClaimCannotListEntireCatalog() {
        ProductRepository repository = mock(ProductRepository.class);
        ProductService service = new ProductService(repository);

        assertThrows(AccessDeniedException.class,
                () -> service.search(null, null, null, null, null, null,
                        "PARTNER", null, PageRequest.of(0, 20)));
        verifyNoInteractions(repository);
    }

}
