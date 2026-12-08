package com.glowmodest.partnerstore.benefits;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import com.glowmodest.partnerstore.catalog.CatalogProductClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PartnerDiscountService {
    private static final String REQUIRED_PRIVILEGE = "PARTNER_DISCOUNT";
    private static final String COUPON_CODE = "GLOW-SMART10";
    private static final int DISCOUNT_PERCENT = 10;
    private static final BigDecimal MINIMUM_SUBTOTAL = new BigDecimal("50.00");
    private static final BigDecimal MAXIMUM_DISCOUNT = new BigDecimal("30.00");

    private final ChallengeBenefitsClient benefitsClient;
    private final CatalogProductClient catalogClient;

    @Autowired
    public PartnerDiscountService(ChallengeBenefitsClient benefitsClient, CatalogProductClient catalogClient) {
        this.benefitsClient = benefitsClient;
        this.catalogClient = catalogClient;
    }

    /** Test/backward-compatible constructor for the legacy, basket-wide coupon flow. */
    public PartnerDiscountService(ChallengeBenefitsClient benefitsClient) {
        this(benefitsClient, null);
    }

    public DiscountOffer getOffer(String userId) {
        requireUserId(userId);
        UserBenefitsResponse benefits = benefitsClient.getBenefits(userId);
        var best = basketCoupons(benefits).stream()
                .max(java.util.Comparator.comparingInt(UserBenefitsResponse.BasketCoupon::discountPercent)).orElse(null);
        if (best != null) return new DiscountOffer(true,best.discountPercent(),best.couponCode(),BigDecimal.ZERO,null,
                "Tu as terminé un challenge : utilise ton code personnel dans le formulaire de paiement.");
        boolean eligible = hasPrivilege(benefits);
        return new DiscountOffer(
                eligible,
                eligible ? DISCOUNT_PERCENT : 0,
                eligible ? benefits.partnerCouponCode() : null,
                MINIMUM_SUBTOTAL,
                MAXIMUM_DISCOUNT,
                eligible
                        ? "Tous les défis actifs terminés : remise de 10 % sur le panier."
                        : "Termine tous les défis actifs pour obtenir un code promo panier.");
    }

    public DiscountQuote quote(DiscountQuoteRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La demande de remise est obligatoire.");
        }
        requireUserId(request.userId());
        if (request.subtotal() == null || request.subtotal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le montant du panier doit être supérieur à zéro.");
        }
        var benefits = benefitsClient.getBenefits(request.userId());
        var earned = basketCoupons(benefits).stream()
                .filter(c -> c.couponCode() != null && request.couponCode() != null && c.couponCode().equalsIgnoreCase(request.couponCode().trim()))
                .findFirst().orElse(null);
        if (earned != null) {
            int percent = earned.discountPercent();
            if (percent != 10 && percent != 20 && percent != 30) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Réduction non valide.");
            BigDecimal subtotal = request.subtotal().setScale(2,RoundingMode.HALF_UP);
            BigDecimal discount = subtotal.multiply(BigDecimal.valueOf(percent)).divide(BigDecimal.valueOf(100),2,RoundingMode.HALF_UP);
            return new DiscountQuote(true,request.userId(),earned.couponCode(),percent,subtotal,discount,subtotal.subtract(discount),null,"Code challenge vérifié.");
        }
        if (!basketCoupons(benefits).isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Code promo invalide.");
        DiscountOffer offer = getOffer(request.userId());
        if (!offer.eligible()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Code promo invalide.");
        }
        if (request.couponCode() == null || !offer.couponCode().equalsIgnoreCase(request.couponCode().trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Code promo invalide.");
        }
        BigDecimal subtotal = request.subtotal().setScale(2, RoundingMode.HALF_UP);
        if (subtotal.compareTo(MINIMUM_SUBTOTAL) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le panier doit atteindre 50 DT pour utiliser ce code.");
        }
        BigDecimal calculated = subtotal.multiply(BigDecimal.valueOf(DISCOUNT_PERCENT))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal discount = calculated.min(MAXIMUM_DISCOUNT);
        BigDecimal total = subtotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);
        return new DiscountQuote(true, request.userId(), offer.couponCode(), DISCOUNT_PERCENT,
                subtotal, discount, total, MAXIMUM_DISCOUNT,
                "Remise vérifiée côté serveur. Le montant final estimé est calculé avec ton avantage Glow.");
    }

    /** Validate and calculate a challenge coupon against one canonical catalog product. */
    public ProductDiscountQuote quoteProductCoupon(ProductDiscountQuoteRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La demande de coupon produit est obligatoire.");
        }
        requireUserId(request.userId());
        if (request.productId() == null || request.productId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Produit obligatoire pour appliquer ce coupon.");
        }
        int quantity = request.quantity() == null ? 1 : request.quantity();
        if (quantity < 1 || quantity > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La quantité doit être comprise entre 1 et 50.");
        }
        if (request.couponCode() == null || request.couponCode().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Saisis le code promo obtenu dans Glow Challenges.");
        }

        UserBenefitsResponse benefits = benefitsClient.getBenefits(request.userId());
        List<PromoCouponInfo> coupons = benefits.promoCoupons() == null ? List.of() : benefits.promoCoupons();
        PromoCouponInfo coupon = coupons.stream()
                .filter(item -> item.couponCode() != null
                        && item.couponCode().equalsIgnoreCase(request.couponCode().trim())
                        && item.productId() == request.productId())
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Ce code promo n'est pas valide pour ce produit ou ce compte."));

        if (catalogClient == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "La vérification du catalogue n'est pas disponible.");
        }
        var product = catalogClient.getProduct(String.valueOf(request.productId()));
        if (!Objects.equals(coupon.partnerSlug(), product.partnerSlug())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La boutique propriétaire du produit a changé ; ce coupon ne peut plus être appliqué.");
        }
        if (product.price() == null || product.price().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Le prix du produit est indisponible.");
        }

        BigDecimal unitPrice = product.price().setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
        // Le tampon couvre une seule unité du produit, même si la sélection en contient plusieurs.
        int discountedQuantity = 1;
        BigDecimal discount = unitPrice.multiply(BigDecimal.valueOf(discountedQuantity))
                .multiply(BigDecimal.valueOf(coupon.discountPercent()))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal finalAmount = subtotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);
        return new ProductDiscountQuote(true, request.userId(), coupon.couponCode(), product.id(),
                product.name(), product.partnerSlug(), coupon.discountPercent(), quantity, discountedQuantity, unitPrice,
                subtotal, discount, finalAmount,
                "Coupon vérifié par Glow Challenges et appliqué à ce produit partenaire.");
    }

    private List<UserBenefitsResponse.BasketCoupon> basketCoupons(UserBenefitsResponse benefits) {
        return benefits.basketCoupons() == null ? List.of() : benefits.basketCoupons();
    }

    private boolean hasPrivilege(UserBenefitsResponse benefits) {
        List<String> privileges = benefits.privileges() == null ? List.of() : benefits.privileges();
        return privileges.contains(REQUIRED_PRIVILEGE)
                && benefits.partnerCouponCode() != null && !benefits.partnerCouponCode().isBlank()
                && benefits.partnerDiscountPercent() == DISCOUNT_PERCENT;
    }

    private void requireUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Identifiant utilisateur obligatoire.");
        }
    }

    public record DiscountOffer(
            boolean eligible,
            int discountPercent,
            String couponCode,
            BigDecimal minimumSubtotal,
            BigDecimal maximumDiscount,
            String message) {}

    public record DiscountQuoteRequest(String userId, BigDecimal subtotal, String couponCode) {}

    public record DiscountQuote(
            boolean valid,
            String userId,
            String couponCode,
            int discountPercent,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal finalAmount,
            BigDecimal maximumDiscount,
            String message) {}

    public record ProductDiscountQuoteRequest(String userId, Long productId, Integer quantity, String couponCode) {}

    public record ProductDiscountQuote(
            boolean valid, String userId, String couponCode, Long productId, String productName,
            String partnerSlug, int discountPercent, int quantity, int discountedQuantity, BigDecimal unitPrice,
            BigDecimal subtotal, BigDecimal discountAmount, BigDecimal finalAmount, String message) {}
}
