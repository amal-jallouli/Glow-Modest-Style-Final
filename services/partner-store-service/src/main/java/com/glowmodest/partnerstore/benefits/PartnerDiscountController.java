package com.glowmodest.partnerstore.benefits;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/partner-store/discounts")
public class PartnerDiscountController {
    private final PartnerDiscountService discountService;

    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    public PartnerDiscountController(PartnerDiscountService discountService, org.springframework.jdbc.core.JdbcTemplate jdbc) {
        this.discountService = discountService;
        this.jdbc = jdbc;
    }

    @GetMapping("/{userId}")
    public PartnerDiscountService.DiscountOffer getOffer(@PathVariable String userId, @AuthenticationPrincipal Jwt jwt) {
        requireOwner(jwt, userId);
        return discountService.getOffer(userId);
    }

    @PostMapping("/quote")
    public PartnerDiscountService.DiscountQuote quote(
            @RequestBody PartnerDiscountService.DiscountQuoteRequest request, @AuthenticationPrincipal Jwt jwt) {
        requireOwner(jwt, request.userId());
        var quote = discountService.quote(request);
        Integer used = jdbc.queryForObject("SELECT count(*) FROM redeemed_basket_coupons WHERE coupon_code=? AND user_id=?", Integer.class, quote.couponCode(), quote.userId());
        if (used != null && used > 0) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT, "Ce code promo a déjà été utilisé.");
        return quote;
    }

    @PostMapping("/product-quote")
    public PartnerDiscountService.ProductDiscountQuote quoteProductCoupon(
            @RequestBody PartnerDiscountService.ProductDiscountQuoteRequest request, @AuthenticationPrincipal Jwt jwt) {
        requireOwner(jwt, request.userId());
        return discountService.quoteProductCoupon(request);
    }
    private static void requireOwner(Jwt jwt, String userId) {
        if (jwt == null || !("profile-" + jwt.getClaims().get("uid")).equals(userId))
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN, "Accès à un autre compte interdit");
    }
}
