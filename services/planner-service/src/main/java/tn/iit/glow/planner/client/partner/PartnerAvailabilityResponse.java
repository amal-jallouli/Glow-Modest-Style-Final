package tn.iit.glow.planner.client.partner;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "CheckAvailabilityResponse", namespace = PartnerStoreNamespaces.NAMESPACE)
@XmlType(name = "", propOrder = {"productId", "available", "availableQuantity", "storeName", "message"})
public class PartnerAvailabilityResponse {
    private String productId;
    private boolean available;
    private int availableQuantity;
    private String storeName;
    private String message;

    public PartnerAvailabilityResponse() {}

    public String getProductId() {
        return productId;
    }

    public boolean isAvailable() {
        return available;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }
}
