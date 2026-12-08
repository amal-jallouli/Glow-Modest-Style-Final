package com.glowmodest.partnerstore.soap;
import jakarta.xml.bind.annotation.*;
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name="GetProductStockRequest",namespace="http://glowmodest.com/partner-store")
@XmlType(name="",propOrder={"productId"})
public class GetProductStockRequest {
  private String productId;
  public String getProductId() { return productId; }
  public void setProductId(String value) { this.productId=value; }
}
