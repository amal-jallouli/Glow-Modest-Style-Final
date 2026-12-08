package com.glowmodest.partnerstore.benefits;

/** Coupon information issued and persisted by Glow Challenges. */
public record PromoCouponInfo(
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
