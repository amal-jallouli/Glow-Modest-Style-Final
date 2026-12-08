package com.glowmodest.partnerstore.soap;
import jakarta.xml.bind.annotation.*;
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name="CheckAvailabilityResponse",namespace="http://glowmodest.com/partner-store")
@XmlType(name="",propOrder={"productId","available","availableQuantity","storeName","message"})
public class CheckAvailabilityResponse {
  private String productId; private boolean available; private int availableQuantity; private String storeName; private String message;
  public String getProductId(){return productId;} public void setProductId(String v){productId=v;}
  public boolean isAvailable(){return available;} public void setAvailable(boolean v){available=v;}
  public int getAvailableQuantity(){return availableQuantity;} public void setAvailableQuantity(int v){availableQuantity=v;}
  public String getStoreName(){return storeName;} public void setStoreName(String v){storeName=v;}
  public String getMessage(){return message;} public void setMessage(String v){message=v;}
}
