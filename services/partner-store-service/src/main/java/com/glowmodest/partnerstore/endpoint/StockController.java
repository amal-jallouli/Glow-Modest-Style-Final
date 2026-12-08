package com.glowmodest.partnerstore.endpoint;

import com.glowmodest.partnerstore.model.StockItem;
import com.glowmodest.partnerstore.service.StockService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/stock")
public class StockController {
    private final StockService service;

    public StockController(StockService service) { this.service = service; }

    @GetMapping
    public List<StockView> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(role(jwt), partnerSlug(jwt)).stream().map(StockView::from).toList();
    }

    @PutMapping("/{productId}")
    public StockView save(@PathVariable String productId, @Valid @RequestBody StockUpdateRequest request,
                          @AuthenticationPrincipal Jwt jwt) {
        return StockView.from(service.save(productId, request.quantity(), request.partnerSlug(),
                role(jwt), partnerSlug(jwt)));
    }

    private String role(Jwt jwt) { return jwt == null ? null : jwt.getClaimAsString("role"); }
    private String partnerSlug(Jwt jwt) { return jwt == null ? null : jwt.getClaimAsString("partnerSlug"); }

    public record StockUpdateRequest(@NotNull @Min(0) Integer quantity, @Size(max = 80) String partnerSlug) {}
    public record StockView(String productId, Integer quantity, String storeName, String partnerSlug, Instant updatedAt) {
        static StockView from(StockItem item) {
            return new StockView(item.getProductId(), item.getQuantity(), item.getStoreName(), item.getPartnerSlug(), item.getUpdatedAt());
        }
    }
}
