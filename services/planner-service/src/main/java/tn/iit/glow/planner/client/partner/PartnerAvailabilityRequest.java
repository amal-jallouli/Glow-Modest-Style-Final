package tn.iit.glow.planner.client.partner;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "CheckAvailabilityRequest", namespace = PartnerStoreNamespaces.NAMESPACE)
@XmlType(name = "", propOrder = {"productId", "requestedQuantity"})
public class PartnerAvailabilityRequest {
    private String productId;
    private int requestedQuantity;

    public PartnerAvailabilityRequest() {}

    public PartnerAvailabilityRequest(String productId, int requestedQuantity) {
        this.productId = productId;
        this.requestedQuantity = requestedQuantity;
    }

    public String getProductId() {
        return productId;
    }

    public int getRequestedQuantity() {
        return requestedQuantity;
    }
}
