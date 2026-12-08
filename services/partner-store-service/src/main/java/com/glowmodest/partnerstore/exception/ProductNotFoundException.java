package com.glowmodest.partnerstore.exception;
import org.springframework.ws.soap.server.endpoint.annotation.SoapFault;
import org.springframework.ws.soap.server.endpoint.annotation.FaultCode;
@SoapFault(faultCode=FaultCode.CLIENT,faultStringOrReason="Product not found")
public class ProductNotFoundException extends RuntimeException {
  public ProductNotFoundException(String id){super("No stock record found for productId: "+id);}
}
