package tn.iit.glow.planner.client.partner;

import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.ws.WebServiceException;
import org.springframework.ws.client.core.WebServiceTemplate;
import tn.iit.glow.planner.api.PlanResponse.Availability;
import tn.iit.glow.planner.api.PlanTypes.AvailabilityStatus;

@Component
public class PartnerStoreClient {
    private static final Logger log = LoggerFactory.getLogger(PartnerStoreClient.class);

    private final WebServiceTemplate webServiceTemplate;

    public PartnerStoreClient(WebServiceTemplate webServiceTemplate) {
        this.webServiceTemplate = webServiceTemplate;
    }

    public PartnerAvailability checkAvailability(Long productId) {
        try {
            Object result = webServiceTemplate.marshalSendAndReceive(
                    new PartnerAvailabilityRequest(productId.toString(), 1));
            if (!(result instanceof PartnerAvailabilityResponse response)) {
                log.warn("Partner Store returned an unexpected SOAP response for product {}", productId);
                return PartnerAvailability.unknown();
            }
            return new PartnerAvailability(
                    new Availability(
                            response.isAvailable() ? AvailabilityStatus.AVAILABLE : AvailabilityStatus.OUT_OF_STOCK,
                            response.getAvailableQuantity(),
                            Instant.now()),
                    response.isAvailable() ? null : "Product " + productId + " is out of stock");
        } catch (WebServiceException exception) {
            log.warn("Partner Store check failed for product {}: {}", productId, exception.getMessage());
            return PartnerAvailability.unknown();
        }
    }
}
