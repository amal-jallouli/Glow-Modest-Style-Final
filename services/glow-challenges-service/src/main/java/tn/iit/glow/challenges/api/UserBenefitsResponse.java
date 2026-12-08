package tn.iit.glow.challenges.api;

import java.util.List;

/** Server-computed entitlements derived from persisted challenge badges and coupons. */
public record UserBenefitsResponse(
        String userId,
        int totalPoints,
        List<String> badges,
        List<String> privileges,
        String profileStatus,
        int partnerDiscountPercent,
        String partnerCouponCode,
        List<PromoCouponResponse> promoCoupons,
        List<BasketCoupon> basketCoupons) {
    public record BasketCoupon(String challengeId, String challengeTitle, String couponCode, int discountPercent) {}
    public UserBenefitsResponse(String userId, int totalPoints, List<String> badges, List<String> privileges,
            String profileStatus, int partnerDiscountPercent, String partnerCouponCode, List<PromoCouponResponse> promoCoupons) {
        this(userId,totalPoints,badges,privileges,profileStatus,partnerDiscountPercent,partnerCouponCode,promoCoupons,List.of());
    }
}
