package tn.iit.glow.planner.client.benefits;

import java.util.List;

public record UserBenefitsResponse(
        String userId,
        int totalPoints,
        List<String> badges,
        List<String> privileges,
        String profileStatus,
        int partnerDiscountPercent,
        String partnerCouponCode) {
}
