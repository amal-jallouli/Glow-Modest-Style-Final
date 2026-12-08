package tn.iit.glow.planner.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import tn.iit.glow.planner.api.PlanTypes.AvailabilityStatus;
import tn.iit.glow.planner.api.PlanTypes.Occasion;
import tn.iit.glow.planner.api.PlanTypes.PlanStatus;
import tn.iit.glow.planner.api.PlanTypes.ProductCategory;
import tn.iit.glow.planner.api.PlanTypes.RoutineType;

public record PlanResponse(
        Long id,
        Long profileId,
        Occasion occasion,
        BigDecimal budget,
        PlanStatus status,
        Instant createdAt,
        List<Look> looks,
        List<Routine> routines,
        List<String> warnings) {

    public record Availability(AvailabilityStatus status, Integer quantity, Instant checkedAt) {}

    public record LookItem(
            Long productId,
            String name,
            ProductCategory category,
            String brand,
            BigDecimal price,
            String imageUrl,
            int rank,
            Double score,
            boolean alternative,
            Long replacesProductId,
            Availability availability) {}

    public record Look(
            Long id,
            String title,
            String description,
            BigDecimal totalPrice,
            boolean withinBudget,
            List<LookItem> items) {}

    public record RoutineStep(int order, String action, Long productId, String productName) {}

    public record Routine(Long id, RoutineType type, String title, List<RoutineStep> steps) {}

    public PlanResponse withId(Long planId) {
        List<Look> identifiedLooks = looks.stream()
                .map(look -> new Look(planId, look.title(), look.description(), look.totalPrice(),
                        look.withinBudget(), look.items()))
                .toList();
        return new PlanResponse(planId, profileId, occasion, budget, status, createdAt,
                identifiedLooks, routines, warnings);
    }
}
