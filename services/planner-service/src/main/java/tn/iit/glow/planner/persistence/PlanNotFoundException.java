package tn.iit.glow.planner.persistence;

public class PlanNotFoundException extends RuntimeException {
    public PlanNotFoundException(Long id) {
        super("Plan " + id + " was not found");
    }
}
