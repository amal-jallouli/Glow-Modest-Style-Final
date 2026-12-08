package com.glowmodest.partnerstore.soap;
import jakarta.xml.bind.annotation.*;
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name="GetProductStockResponse",namespace="http://glowmodest.com/partner-store")
@XmlType(name="",propOrder={"productId","availableQuantity","storeName","inStock"})
public class GetProductStockResponse {
  private String productId;
  public String getProductId() { return productId; }
  public void setProductId(String value) { this.productId=value; }
  private int availableQuantity;
  public int getAvailableQuantity() { return availableQuantity; }
  public void setAvailableQuantity(int value) { this.availableQuantity=value; }
  private String storeName;
  public String getStoreName() { return storeName; }
  public void setStoreName(String value) { this.storeName=value; }
  private boolean inStock;
  public boolean isInStock() { return inStock; }
  public void setInStock(boolean value) { this.inStock=value; }
}
