package com.glowmodest.partnerstore.payments;

import com.glowmodest.partnerstore.model.CustomerOrder;
import com.glowmodest.partnerstore.repository.CustomerOrderRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** All routes require ROLE_ADMIN. Validation is independent of payment. */
@RestController
@RequestMapping("/api/v1/partner-store/admin/orders")
public class AdminOrdersController {
    private final CustomerOrderRepository orders;
    public AdminOrdersController(CustomerOrderRepository orders) { this.orders = orders; }
    public record OrderView(String id, String userId, String customerName, String email,
                            String phone, String deliveryAddress, BigDecimal totalAmount,
                            String currency, String paymentStatus, Instant createdAt, Instant adminValidatedAt) {
        public static OrderView from(CustomerOrder order) {
            return new OrderView(order.getId(), order.getUserId(), order.getCustomerName(), order.getEmail(),
                    order.getPhone(), order.getDeliveryAddress(), order.getTotalAmount(), order.getCurrency(),
                    order.getPaymentStatus(), order.getCreatedAt(), order.getAdminValidatedAt());
        }
    }
    public record LineView(Long productId, String productName, String partnerSlug, Integer quantity,
                           BigDecimal unitPrice, BigDecimal discountAmount, String couponCode) {}
    public record OrderDetail(OrderView order, BigDecimal subtotal, BigDecimal discountAmount,
                              String basketCouponCode, List<LineView> items) {}
    @GetMapping
    @Transactional(readOnly = true)
    public List<OrderView> listOrders() {
        return orders.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .filter(o -> o.getArchivedAt() == null).map(OrderView::from).toList();
    }
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public OrderDetail details(@PathVariable String id) {
        CustomerOrder o = requireVisible(orders.findById(id).orElse(null));
        return new OrderDetail(OrderView.from(o), o.getSubtotal(), o.getDiscountAmount(), o.getBasketCouponCode(),
                o.getItems().stream().map(l -> new LineView(l.getProductId(), l.getProductName(), l.getPartnerSlug(),
                l.getQuantity(), l.getUnitPrice(), l.getDiscountAmount(), l.getCouponCode())).toList());
    }
    @PostMapping("/{id}/validate")
    @Transactional
    public OrderView validate(@PathVariable String id) {
        CustomerOrder o = requireVisible(orders.findByIdForAdminUpdate(id).orElse(null));
        if (!"PAID".equals(o.getPaymentStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Seule une commande payée peut être validée.");
        if (o.getAdminValidatedAt() == null) o.setAdminValidatedAt(Instant.now());
        return OrderView.from(o);
    }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void archive(@PathVariable String id) {
        CustomerOrder o = orders.findByIdForAdminUpdate(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable."));
        if (o.getArchivedAt() != null) return;
        // Preserve accounting, stock and redeemed coupon history. Prevent future confirmation of archived pending orders.
        if ("PAYMENT_PENDING".equals(o.getPaymentStatus())) o.setPaymentStatus("PAYMENT_FAILED");
        o.setArchivedAt(Instant.now());
    }
    private CustomerOrder requireVisible(CustomerOrder o) {
        if (o == null || o.getArchivedAt() != null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable.");
        return o;
    }
}
