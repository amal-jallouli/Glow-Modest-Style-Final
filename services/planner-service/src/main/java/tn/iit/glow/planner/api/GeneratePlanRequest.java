package tn.iit.glow.planner.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import tn.iit.glow.planner.api.PlanTypes.Occasion;
import tn.iit.glow.planner.api.PlanTypes.ProductCategory;
import tn.iit.glow.planner.api.PlanTypes.RoutineType;

public record GeneratePlanRequest(
        @NotNull @Positive Long profileId,
        @NotNull Occasion occasion,
        @NotNull @DecimalMin(value = "150", inclusive = true) @DecimalMax("10000") BigDecimal budget,
        @Size(max = 50) String style,
        @Size(max = 10) List<@Size(max = 30) String> preferredColors,
        List<ProductCategory> categories,
        Boolean includeRoutine,
        List<RoutineType> routineTypes,
        @Size(max = 40) String exclusiveMode) {

    /** Keeps existing Java callers source-compatible; exclusive features are opt-in. */
    public GeneratePlanRequest(
            Long profileId, Occasion occasion, BigDecimal budget, String style,
            List<String> preferredColors, List<ProductCategory> categories,
            Boolean includeRoutine, List<RoutineType> routineTypes) {
        this(profileId, occasion, budget, style, preferredColors, categories,
                includeRoutine, routineTypes, null);
    }
}
