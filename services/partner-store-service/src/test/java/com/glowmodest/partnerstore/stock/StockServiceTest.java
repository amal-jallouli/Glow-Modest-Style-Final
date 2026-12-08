package com.glowmodest.partnerstore.stock;

import com.glowmodest.partnerstore.catalog.CatalogProductClient;
import com.glowmodest.partnerstore.model.StockItem;
import com.glowmodest.partnerstore.repository.StockItemRepository;
import com.glowmodest.partnerstore.service.StockService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class StockServiceTest {
    private final StockItemRepository repository = mock(StockItemRepository.class);
    private final CatalogProductClient catalog = mock(CatalogProductClient.class);
    private final StockService service = new StockService(repository, catalog);

    @Test
    void partnerCanUpdateStockOnlyForOwnCatalogProduct() {
        when(catalog.getProduct("41")).thenReturn(new CatalogProductClient.CatalogProduct(41L, "Produit test", new java.math.BigDecimal("10.00"), "lune-modeste"));
        StockItem existing = new StockItem("41", 4, "Lune Modeste", "lune-modeste");
        when(repository.findByProductId("41")).thenReturn(Optional.of(existing));
        when(repository.save(any(StockItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StockItem saved = service.save("41", 9, "lune-modeste", "PARTNER", "lune-modeste");

        assertEquals(9, saved.getQuantity());
        assertEquals("lune-modeste", saved.getPartnerSlug());
        verify(repository).save(existing);
    }

    @Test
    void partnerCannotUpdateAnotherPartnersProductEvenWhenStockRowDoesNotExist() {
        when(catalog.getProduct("12")).thenReturn(new CatalogProductClient.CatalogProduct(12L, "Produit test", new java.math.BigDecimal("10.00"), "maison-eclat"));

        assertThrows(AccessDeniedException.class,
                () -> service.save("12", 10, null, "PARTNER", "lune-modeste"));

        verify(repository, never()).save(any(StockItem.class));
    }

    @Test
    void adminCannotAssignStockToDifferentPartnerThanCatalogOwnership() {
        when(catalog.getProduct("12")).thenReturn(new CatalogProductClient.CatalogProduct(12L, "Produit test", new java.math.BigDecimal("10.00"), "maison-eclat"));

        assertThrows(ResponseStatusException.class,
                () -> service.save("12", 10, "lune-modeste", "ADMIN", null));

        verify(repository, never()).save(any(StockItem.class));
    }
}
