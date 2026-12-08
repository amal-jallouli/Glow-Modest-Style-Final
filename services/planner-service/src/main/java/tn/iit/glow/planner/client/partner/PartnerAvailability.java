package tn.iit.glow.planner.client.partner;

import java.time.Instant;
import tn.iit.glow.planner.api.PlanResponse.Availability;
import tn.iit.glow.planner.api.PlanTypes.AvailabilityStatus;

public record PartnerAvailability(Availability availability, String warning) {
    public static PartnerAvailability unknown() {
        return new PartnerAvailability(
                new Availability(AvailabilityStatus.UNKNOWN, null, Instant.now()),
                "Partner Store availability could not be checked");
    }
}
