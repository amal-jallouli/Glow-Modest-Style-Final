package com.glowmodest.partnerstore.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "stock_items")
public class StockItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false, unique = true, length = 100)
    private String productId;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false, length = 120)
    private String storeName;

    @Column(name = "partner_slug", length = 80)
    private String partnerSlug;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected StockItem() {}

    public StockItem(String productId, Integer quantity, String storeName, String partnerSlug) {
        this.productId = productId;
        this.quantity = quantity;
        this.storeName = storeName;
        this.partnerSlug = partnerSlug;
    }

    @PrePersist @PreUpdate
    void touch() { updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getProductId() { return productId; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public String getStoreName() { return storeName; }
    public void setStoreName(String storeName) { this.storeName = storeName; }
    public String getPartnerSlug() { return partnerSlug; }
    public void setPartnerSlug(String partnerSlug) { this.partnerSlug = partnerSlug; }
    public Instant getUpdatedAt() { return updatedAt; }
}
