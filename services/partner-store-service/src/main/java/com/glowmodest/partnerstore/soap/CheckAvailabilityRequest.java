package com.glowmodest.partnerstore.soap;
import jakarta.xml.bind.annotation.*;
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name="CheckAvailabilityRequest",namespace="http://glowmodest.com/partner-store")
@XmlType(name="",propOrder={"productId","requestedQuantity"})
public class CheckAvailabilityRequest {
  private String productId; private int requestedQuantity;
  public String getProductId(){return productId;} public void setProductId(String v){productId=v;}
  public int getRequestedQuantity(){return requestedQuantity;} public void setRequestedQuantity(int v){requestedQuantity=v;}
}
