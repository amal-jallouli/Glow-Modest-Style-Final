package com.glowmodest.partnerstore.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "customer_order_lines")
public class CustomerOrderLine {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "product_name", nullable = false, length = 140)
    private String productName;

    @Column(name = "partner_slug", nullable = false, length = 80)
    private String partnerSlug;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountAmount;

    @Column(name = "coupon_code", length = 40)
    private String couponCode;

    protected CustomerOrderLine() {}

    public CustomerOrderLine(Long productId, String productName, String partnerSlug, Integer quantity,
                             BigDecimal unitPrice, BigDecimal discountAmount, String couponCode) {
        this.productId = productId;
        this.productName = productName;
        this.partnerSlug = partnerSlug;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.discountAmount = discountAmount;
        this.couponCode = couponCode;
    }

    void setOrder(CustomerOrder order) { this.order = order; }
    public String getProductName() { return productName; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public String getCouponCode() { return couponCode; }
    public Long getProductId() { return productId; }
    public String getPartnerSlug() { return partnerSlug; }
    public Integer getQuantity() { return quantity; }
}
