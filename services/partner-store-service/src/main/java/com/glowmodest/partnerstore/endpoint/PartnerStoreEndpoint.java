package com.glowmodest.partnerstore.endpoint;
import com.glowmodest.partnerstore.model.StockItem;
import com.glowmodest.partnerstore.service.StockService;
import com.glowmodest.partnerstore.soap.*;
import org.springframework.ws.server.endpoint.annotation.*;
@Endpoint
public class PartnerStoreEndpoint {
  private static final String NS="http://glowmodest.com/partner-store";
  private final StockService stockService;
  public PartnerStoreEndpoint(StockService stockService){this.stockService=stockService;}
  @PayloadRoot(namespace=NS,localPart="CheckAvailabilityRequest")
  @ResponsePayload
  public CheckAvailabilityResponse checkAvailability(@RequestPayload CheckAvailabilityRequest request){
    StockItem item=stockService.findStock(request.getProductId(),request.getRequestedQuantity());
    boolean ok=item.getQuantity()>=request.getRequestedQuantity();
    CheckAvailabilityResponse response=new CheckAvailabilityResponse();
    response.setProductId(item.getProductId()); response.setAvailable(ok);
    response.setAvailableQuantity(item.getQuantity()); response.setStoreName(item.getStoreName());
    response.setMessage(ok?"Requested quantity is available":"Insufficient stock");
    return response;
  }
  @PayloadRoot(namespace=NS,localPart="GetProductStockRequest")
  @ResponsePayload
  public GetProductStockResponse getProductStock(@RequestPayload GetProductStockRequest request){
    StockItem item=stockService.findStock(request.getProductId(),1);
    GetProductStockResponse response=new GetProductStockResponse();
    response.setProductId(item.getProductId()); response.setAvailableQuantity(item.getQuantity());
    response.setStoreName(item.getStoreName()); response.setInStock(item.getQuantity()>0);
    return response;
  }
}
