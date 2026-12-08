package com.glowmodest.partnerstore.payments;

import com.glowmodest.partnerstore.benefits.PartnerDiscountService;
import com.glowmodest.partnerstore.catalog.CatalogProductClient;
import com.glowmodest.partnerstore.model.CustomerOrder;
import com.glowmodest.partnerstore.model.CustomerOrderLine;
import com.glowmodest.partnerstore.model.StockItem;
import com.glowmodest.partnerstore.repository.CustomerOrderRepository;
import com.glowmodest.partnerstore.repository.StockItemRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class VirtualPaymentService {
    private final CustomerOrderRepository orders;
    private final StockItemRepository stock;
    private final CatalogProductClient catalog;
    private final PartnerDiscountService discounts;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;
    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager entityManager;

    public VirtualPaymentService(CustomerOrderRepository orders, StockItemRepository stock,
                                 CatalogProductClient catalog, PartnerDiscountService discounts, org.springframework.jdbc.core.JdbcTemplate jdbc) {
        this.orders = orders;
        this.stock = stock;
        this.catalog = catalog;
        this.discounts = discounts;
        this.jdbc = jdbc;
    }

    @Transactional
    public PaymentInitResponse initiate(CheckoutRequest request) {
        validate(request);

        BigDecimal subtotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal discountAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        List<PreparedLine> prepared = new ArrayList<>();
        Set<Long> seen = new HashSet<>();

        for (CheckoutLine line : request.items()) {
            if (!seen.add(line.productId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Un même produit ne peut apparaître qu'une seule fois dans le panier.");
            }
            String productId = String.valueOf(line.productId());
            var product = catalog.getProduct(productId);
            StockItem stockItem = stock.findByProductId(productId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                            "Le stock de « " + product.name() + " » n'est pas configuré par sa boutique."));
            if (!Objects.equals(stockItem.getPartnerSlug(), product.partnerSlug())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Le stock configuré ne correspond plus à la boutique propriétaire de « " + product.name() + " ». ");
            }
            if (stockItem.getQuantity() == null || stockItem.getQuantity() < line.quantity()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Stock insuffisant pour « " + product.name() + " ». Quantité disponible : "
                                + (stockItem.getQuantity() == null ? 0 : stockItem.getQuantity()) + ".");
            }
            if (product.price() == null || product.price().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Le prix de « " + product.name() + " » est invalide.");
            }

            BigDecimal unitPrice = product.price().setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineSubtotal = unitPrice.multiply(BigDecimal.valueOf(line.quantity())).setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineDiscount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            String couponCode = normalizeCoupon(line.couponCode());
            if (couponCode != null) {
                PartnerDiscountService.ProductDiscountQuote quote = discounts.quoteProductCoupon(
                        new PartnerDiscountService.ProductDiscountQuoteRequest(
                                request.userId(), line.productId(), line.quantity(), couponCode));
                lineDiscount = quote.discountAmount().setScale(2, RoundingMode.HALF_UP);
            }
            subtotal = subtotal.add(lineSubtotal);
            discountAmount = discountAmount.add(lineDiscount);
            prepared.add(new PreparedLine(product.id(), product.name(), product.partnerSlug(), line.quantity(),
                    unitPrice, lineDiscount, couponCode));
        }

        String basketCoupon = normalizeCoupon(request.promoCode());
        if (basketCoupon != null) {
            if (prepared.stream().anyMatch(line -> line.couponCode() != null)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Les codes promo ne sont pas cumulables.");
            var quote = discounts.quote(new PartnerDiscountService.DiscountQuoteRequest(request.userId(), subtotal, basketCoupon));
            basketCoupon = quote.couponCode();
            Integer used = jdbc.queryForObject("SELECT count(*) FROM redeemed_basket_coupons WHERE coupon_code=? AND user_id=?", Integer.class, basketCoupon, request.userId());
            if (used != null && used > 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce code promo a déjà été utilisé.");
            discountAmount = quote.discountAmount();
        }
        BigDecimal total = subtotal.subtract(discountAmount).setScale(2, RoundingMode.HALF_UP);
        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le total à payer doit être supérieur à zéro.");
        }
        long amountMillimes;
        try {
            amountMillimes = total.multiply(BigDecimal.valueOf(1000)).setScale(0, RoundingMode.HALF_UP).longValueExact();
        } catch (ArithmeticException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le montant de la commande est trop élevé.");
        }

        String orderId = UUID.randomUUID().toString();
        CustomerOrder order = new CustomerOrder(orderId, request.userId(), request.fullName().trim(),
                request.email().trim().toLowerCase(Locale.ROOT), request.phone().trim(),
                request.deliveryAddress().trim(), subtotal, discountAmount, total, amountMillimes);
        for (PreparedLine line : prepared) {
            order.addItem(new CustomerOrderLine(line.productId(), line.productName(), line.partnerSlug(),
                    line.quantity(), line.unitPrice(), line.discountAmount(), line.couponCode()));
        }
        order.setBasketCouponCode(basketCoupon);
        order.setPaymentRef("VIRTUAL-" + orderId);
        entityManager.persist(order);
        entityManager.flush();
        return new PaymentInitResponse(orderId, "virtual-payment", total, "TND",
                "Commande préparée. Confirme le paiement de test.");
    }

    @Transactional
    public PaymentStatusResponse simulatePayment(String orderId, String userId) {
        requireUserId(userId);
        CustomerOrder order = orders.findByIdAndUserIdForUpdate(orderId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable pour ce compte."));
        if (!"PAYMENT_PENDING".equals(order.getPaymentStatus())) {
            return statusResponse(order);
        }
        // Paiement fictif : aucune API bancaire et aucun débit réel.
        markPaidAndUpdateStock(order);
        orders.save(order);
        return statusResponse(order);
    }

    @Transactional
    public PaymentStatusResponse checkStatus(String orderId, String userId) {
        requireUserId(userId);
        CustomerOrder order = orders.findByIdAndUserIdForUpdate(orderId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable pour ce compte."));
        return statusResponse(order);
    }

    private void markPaidAndUpdateStock(CustomerOrder order) {
        List<StockItem> lockedItems = new ArrayList<>();
        boolean allAvailable = true;
        for (CustomerOrderLine line : order.getItems()) {
            StockItem item = stock.findByProductIdForUpdate(String.valueOf(line.getProductId())).orElse(null);
            if (item == null || !Objects.equals(item.getPartnerSlug(), line.getPartnerSlug()) || item.getQuantity() == null || item.getQuantity() < line.getQuantity()) {
                allAvailable = false;
                break;
            }
            lockedItems.add(item);
        }
        if (!allAvailable) {
            // Refuse the test payment if the stock or ownership has changed.
            order.setPaymentStatus("PAYMENT_FAILED");
            return;
        }
        if (order.getBasketCouponCode() != null) {
            try {
                discounts.quote(new PartnerDiscountService.DiscountQuoteRequest(order.getUserId(), order.getSubtotal(), order.getBasketCouponCode()));
            } catch (ResponseStatusException ex) {
                if (ex.getStatusCode().value() == 400 || ex.getStatusCode().value() == 403 || ex.getStatusCode().value() == 409) {
                    order.setPaymentStatus("PAYMENT_FAILED");
                    return;
                }
                throw ex;
            }
            int inserted = jdbc.update("INSERT INTO redeemed_basket_coupons(coupon_code,user_id,order_id) VALUES (?,?,?) ON CONFLICT (coupon_code) DO NOTHING", order.getBasketCouponCode(), order.getUserId(), order.getId());
            if (inserted == 0) { order.setPaymentStatus("PAYMENT_FAILED"); return; }
        }
        for (int index = 0; index < order.getItems().size(); index++) {
            StockItem item = lockedItems.get(index);
            item.setQuantity(item.getQuantity() - order.getItems().get(index).getQuantity());
            stock.save(item);
        }
        order.setPaymentStatus("PAID");
    }

    private void validate(CheckoutRequest request) {
        if (request == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informations de paiement manquantes.");
        requireUserId(request.userId());
        if (blankOrTooLong(request.fullName(), 140) || blankOrTooLong(request.email(), 180)
                || !request.email().trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || blankOrTooLong(request.phone(), 30) || !request.phone().trim().matches("[+0-9() .-]{8,30}")
                || blankOrTooLong(request.deliveryAddress(), 600)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Renseigne un nom, un e-mail, un téléphone et une adresse de livraison valides.");
        }
        if (request.promoCode() != null && request.promoCode().length() > 40) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Code promo trop long.");
        if (request.items() == null || request.items().isEmpty() || request.items().size() > 25) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le panier doit contenir entre 1 et 25 produits.");
        }
        for (CheckoutLine line : request.items()) {
            if (line == null || line.productId() == null || line.productId() <= 0
                    || line.quantity() == null || line.quantity() < 1 || line.quantity() > 50
                    || (line.couponCode() != null && line.couponCode().length() > 40)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Une ligne du panier contient une quantité ou un produit invalide.");
            }
        }
    }

    private boolean blankOrTooLong(String value, int max) {
        return value == null || value.isBlank() || value.trim().length() > max;
    }

    private void requireUserId(String userId) {
        if (userId == null || !userId.matches("profile-[0-9]+")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Connecte-toi avec un compte client pour payer.");
        }
    }

    private String normalizeCoupon(String code) {
        return code == null || code.isBlank() ? null : code.trim();
    }

    private PaymentStatusResponse statusResponse(CustomerOrder order) {
        String message = switch (order.getPaymentStatus()) {
            case "PAID" -> "Paiement confirmé. Ta commande est enregistrée et le stock a été mis à jour.";
            case "PAID_STOCK_REVIEW" -> "Paiement confirmé, mais une boutique doit vérifier la disponibilité d'un article avant l'expédition.";
            case "PAYMENT_FAILED" -> "Le paiement n'a pas été confirmé. Tu peux réessayer depuis ton panier.";
            case "PAYMENT_INIT_FAILED" -> "La session de paiement n'a pas pu être créée. Réessaie.";
            default -> "Paiement en attente de confirmation.";
        };
        return new PaymentStatusResponse(order.getId(), order.getPaymentStatus(), order.getTotalAmount(), order.getCurrency(), message);
    }

    private record PreparedLine(Long productId, String productName, String partnerSlug, Integer quantity,
                                BigDecimal unitPrice, BigDecimal discountAmount, String couponCode) {}
    private record VirtualInitResult(String payUrl, String paymentRef) {}

    public record CheckoutRequest(String userId, String fullName, String email, String phone,
                                  String deliveryAddress, List<CheckoutLine> items, String promoCode) {}
    public record CheckoutLine(Long productId, Integer quantity, String couponCode) {}
    public record PaymentInitResponse(String orderId, String payUrl, BigDecimal totalAmount,
                                      String currency, String message) {}
    public record PaymentStatusResponse(String orderId, String status, BigDecimal totalAmount,
                                        String currency, String message) {}
}
