package tn.iit.glow.planner.client;

import java.math.BigDecimal;

public record ProfileResponse(
        Long id,
        String fullName,
        String stylePreference,
        String favoriteColors,
        BigDecimal budget) {
}
