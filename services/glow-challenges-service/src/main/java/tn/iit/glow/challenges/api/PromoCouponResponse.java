package tn.iit.glow.challenges.api;

/** One server-issued product-specific coupon earned by completing a Glow Challenge. */
public record PromoCouponResponse(
        long couponId,
        String challengeId,
        String couponCode,
        long productId,
        String productName,
        String partnerSlug,
        int discountPercent,
        String createdAt,
        String expiresAt) {
}
