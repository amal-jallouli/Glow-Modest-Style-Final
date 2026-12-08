package tn.iit.glow.planner.api;

public final class PlanTypes {
    private PlanTypes() {}

    public enum Occasion {
        DAILY, WORK, UNIVERSITY, WEDDING, EID, PARTY, CASUAL, TRAVEL
    }

    /**
     * Categories du catalogue utilisees pour composer un look.
     * CLOTHING reste accepte pour les produits non detailles (traite comme une piece complete).
     */
    public enum ProductCategory {
        HIJAB, CLOTHING, MAKEUP, SKINCARE,
        TOP, BOTTOM, DRESS, BAG, ACCESSORY
    }

    public enum RoutineType {
        SKINCARE, MAKEUP
    }

    public enum AvailabilityStatus {
        AVAILABLE, OUT_OF_STOCK, UNKNOWN
    }

    public enum PlanStatus {
        COMPLETE, PARTIAL
    }
}
