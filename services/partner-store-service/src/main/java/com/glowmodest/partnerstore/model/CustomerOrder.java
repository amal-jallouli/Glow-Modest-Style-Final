package com.glowmodest.partnerstore.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "customer_orders", indexes = {
        @Index(name = "idx_customer_orders_user", columnList = "user_id"),
        @Index(name = "idx_customer_orders_payment_ref", columnList = "payment_ref")
})
public class CustomerOrder {
    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "user_id", nullable = false, length = 80)
    private String userId;

    @Column(name = "customer_name", nullable = false, length = 140)
    private String customerName;

    @Column(nullable = false, length = 180)
    private String email;

    @Column(nullable = false, length = 30)
    private String phone;

    @Column(name = "delivery_address", nullable = false, length = 600)
    private String deliveryAddress;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountAmount;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false, length = 3)
    private String currency = "TND";

    @Column(name = "payment_status", nullable = false, length = 32)
    private String paymentStatus = "PAYMENT_PENDING";

    @Column(name = "basket_coupon_code", length = 40)
    private String basketCouponCode;

    @Column(name = "payment_ref", length = 100)
    private String paymentRef;

    @Column(name = "payment_amount_millimes", nullable = false)
    private long paymentAmountMillimes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "admin_validated_at")
    private Instant adminValidatedAt;
    @Column(name = "archived_at")
    private Instant archivedAt;

    public Instant getAdminValidatedAt() { return adminValidatedAt; }
    public void setAdminValidatedAt(Instant value) { adminValidatedAt = value; }
    public Instant getArchivedAt() { return archivedAt; }
    public void setArchivedAt(Instant value) { archivedAt = value; }

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CustomerOrderLine> items = new ArrayList<>();

    protected CustomerOrder() {}

    public CustomerOrder(String id, String userId, String customerName, String email, String phone,
                         String deliveryAddress, BigDecimal subtotal, BigDecimal discountAmount,
                         BigDecimal totalAmount, long paymentAmountMillimes) {
        this.id = id;
        this.userId = userId;
        this.customerName = customerName;
        this.email = email;
        this.phone = phone;
        this.deliveryAddress = deliveryAddress;
        this.subtotal = subtotal;
        this.discountAmount = discountAmount;
        this.totalAmount = totalAmount;
        this.paymentAmountMillimes = paymentAmountMillimes;
    }

    public void addItem(CustomerOrderLine item) {
        items.add(item);
        item.setOrder(this);
    }

    @PrePersist
    void beforeInsert() { createdAt = updatedAt = Instant.now(); }

    @PreUpdate
    void beforeUpdate() { updatedAt = Instant.now(); }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getCustomerName() { return customerName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getCurrency() { return currency; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getBasketCouponCode() { return basketCouponCode; }
    public void setBasketCouponCode(String code) { this.basketCouponCode = code; }
    public String getPaymentRef() { return paymentRef; }
    public void setPaymentRef(String paymentRef) { this.paymentRef = paymentRef; }
    public long getPaymentAmountMillimes() { return paymentAmountMillimes; }
    public Instant getCreatedAt() { return createdAt; }
    public List<CustomerOrderLine> getItems() { return items; }
}
