package com.glowmodest.partnerstore.benefits;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import com.glowmodest.partnerstore.catalog.CatalogProductClient;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class PartnerDiscountServiceTest {
    private final ChallengeBenefitsClient benefitsClient = mock(ChallengeBenefitsClient.class);
    private final CatalogProductClient catalogClient = mock(CatalogProductClient.class);
    private final PartnerDiscountService service = new PartnerDiscountService(benefitsClient, catalogClient);

    @Test
    void appliesTenPercentForVerifiedSmartShopperAndCapsDiscount() {
        when(benefitsClient.getBenefits("profile-1")).thenReturn(new UserBenefitsResponse(
                "profile-1", 120, List.of("Smart Shopper"), List.of("PARTNER_DISCOUNT"),
                "Membre Glow", 10, "GLOW-SMART10", List.of()));

        var quote = service.quote(new PartnerDiscountService.DiscountQuoteRequest(
                "profile-1", new BigDecimal("500.00"), "GLOW-SMART10"));

        assertEquals(new BigDecimal("30.00"), quote.discountAmount());
        assertEquals(new BigDecimal("470.00"), quote.finalAmount());
        assertEquals(10, quote.discountPercent());
        assertEquals(true, quote.valid());
    }

    @Test
    void rejectsDiscountWhenSmartShopperBadgeIsMissing() {
        when(benefitsClient.getBenefits("profile-2")).thenReturn(new UserBenefitsResponse(
                "profile-2", 100, List.of("Beige Icon"), List.of("BEIGE_SIGNATURE_THEME"),
                "Membre Glow", 0, null, List.of()));

        var failure = assertThrows(ResponseStatusException.class, () -> service.quote(
                new PartnerDiscountService.DiscountQuoteRequest(
                        "profile-2", new BigDecimal("100.00"), "GLOW-SMART10")));
        assertEquals(400, failure.getStatusCode().value());
        assertEquals("Code promo invalide.", failure.getReason());
    }

    @Test
    void appliesChallengeCouponOnlyToItsPartnerProduct() {
        var coupon = new PromoCouponInfo(1L, "beige-week-2026-W49", "GLOW-LUNE20-AB12CD",
                4L, "Pantalon fluide taupe", "lune-modeste", 20, "2026-12-04T10:00:00Z", "2027-01-03T10:00:00Z");
        when(benefitsClient.getBenefits("profile-3")).thenReturn(new UserBenefitsResponse(
                "profile-3", 100, List.of("Beige Icon"), List.of(), "Membre Glow", 0, null, List.of(coupon)));
        when(catalogClient.getProduct("4")).thenReturn(new CatalogProductClient.CatalogProduct(
                4L, "Pantalon fluide taupe", new BigDecimal("55.00"), "lune-modeste"));

        var quote = service.quoteProductCoupon(new PartnerDiscountService.ProductDiscountQuoteRequest(
                "profile-3", 4L, 1, "GLOW-LUNE20-AB12CD"));

        assertEquals(new BigDecimal("11.00"), quote.discountAmount());
        assertEquals(new BigDecimal("44.00"), quote.finalAmount());
        assertEquals(20, quote.discountPercent());
        assertEquals("lune-modeste", quote.partnerSlug());
    }

    @Test
    void challengeCouponDiscountsOnlyOneUnitWhenCartQuantityIsGreaterThanOne() {
        var coupon = new PromoCouponInfo(2L, "beige-week-2026-W49", "GLOW-LUNE20-AB12CD",
                4L, "Pantalon fluide taupe", "lune-modeste", 20, "2026-12-04T10:00:00Z", "2027-01-03T10:00:00Z");
        when(benefitsClient.getBenefits("profile-5")).thenReturn(new UserBenefitsResponse(
                "profile-5", 100, List.of("Beige Icon"), List.of(), "Membre Glow", 0, null, List.of(coupon)));
        when(catalogClient.getProduct("4")).thenReturn(new CatalogProductClient.CatalogProduct(
                4L, "Pantalon fluide taupe", new BigDecimal("55.00"), "lune-modeste"));

        var quote = service.quoteProductCoupon(new PartnerDiscountService.ProductDiscountQuoteRequest(
                "profile-5", 4L, 3, "GLOW-LUNE20-AB12CD"));

        assertEquals(new BigDecimal("165.00"), quote.subtotal());
        assertEquals(1, quote.discountedQuantity());
        assertEquals(new BigDecimal("11.00"), quote.discountAmount());
        assertEquals(new BigDecimal("154.00"), quote.finalAmount());
    }

    @Test
    void rejectsChallengeCouponForAnotherProduct() {
        var coupon = new PromoCouponInfo(1L, "beige-week-2026-W49", "GLOW-LUNE20-AB12CD",
                4L, "Pantalon fluide taupe", "lune-modeste", 20, "2026-12-04T10:00:00Z", "2027-01-03T10:00:00Z");
        when(benefitsClient.getBenefits("profile-4")).thenReturn(new UserBenefitsResponse(
                "profile-4", 100, List.of("Beige Icon"), List.of(), "Membre Glow", 0, null, List.of(coupon)));

        assertThrows(ResponseStatusException.class, () -> service.quoteProductCoupon(
                new PartnerDiscountService.ProductDiscountQuoteRequest(
                        "profile-4", 1L, 1, "GLOW-LUNE20-AB12CD")));
    }

    @Test
    void enforcesMinimumBasketAmount() {
        when(benefitsClient.getBenefits("profile-1")).thenReturn(new UserBenefitsResponse(
                "profile-1", 120, List.of("Smart Shopper"), List.of("PARTNER_DISCOUNT"),
                "Membre Glow", 10, "GLOW-SMART10", List.of()));

        assertThrows(ResponseStatusException.class, () -> service.quote(
                new PartnerDiscountService.DiscountQuoteRequest(
                        "profile-1", new BigDecimal("49.99"), "GLOW-SMART10")));
    }
    @Test
    void appliesEachEarnedChallengeCouponSeparately() {
        var earned = List.of(
            new UserBenefitsResponse.BasketCoupon("beige-week-1", "Beige Week", "GLOW-10-ONE", 10),
            new UserBenefitsResponse.BasketCoupon("one-hijab-three-looks-1", "One Hijab, Three Looks", "GLOW-20-TWO", 20),
            new UserBenefitsResponse.BasketCoupon("budget-look-1", "Budget Challenge", "GLOW-30-THREE", 30));
        when(benefitsClient.getBenefits("profile-1")).thenReturn(new UserBenefitsResponse(
            "profile-1", 300, List.of(), List.of("PARTNER_DISCOUNT"), "Muse Glow", 30,
            "GLOW-30-THREE", List.of(), earned));
        for (var coupon : earned) {
            var quote = service.quote(new PartnerDiscountService.DiscountQuoteRequest(
                "profile-1", new BigDecimal("68.00"), coupon.couponCode()));
            assertEquals(new BigDecimal("68.00").multiply(BigDecimal.valueOf(coupon.discountPercent())).movePointLeft(2).setScale(2), quote.discountAmount());
        }
        assertThrows(ResponseStatusException.class, () -> service.quote(
            new PartnerDiscountService.DiscountQuoteRequest("profile-1",new BigDecimal("68.00"),"OTHER")));
    }
}
