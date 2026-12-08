package com.glowmodest.partnerstore.benefits;

import java.util.List;

public record UserBenefitsResponse(
        String userId,
        int totalPoints,
        List<String> badges,
        List<String> privileges,
        String profileStatus,
        int partnerDiscountPercent,
        String partnerCouponCode,
        List<PromoCouponInfo> promoCoupons,
        List<BasketCoupon> basketCoupons) {
    public record BasketCoupon(String challengeId, String challengeTitle, String couponCode, int discountPercent) {}
    public UserBenefitsResponse(String userId, int totalPoints, List<String> badges, List<String> privileges,
            String profileStatus, int partnerDiscountPercent, String partnerCouponCode, List<PromoCouponInfo> promoCoupons) {
        this(userId,totalPoints,badges,privileges,profileStatus,partnerDiscountPercent,partnerCouponCode,promoCoupons,List.of());
    }
}
