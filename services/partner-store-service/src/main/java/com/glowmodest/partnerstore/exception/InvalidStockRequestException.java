package com.glowmodest.partnerstore.exception;
import org.springframework.ws.soap.server.endpoint.annotation.SoapFault;
import org.springframework.ws.soap.server.endpoint.annotation.FaultCode;
@SoapFault(faultCode=FaultCode.CLIENT,faultStringOrReason="Invalid stock request")
public class InvalidStockRequestException extends RuntimeException {
  public InvalidStockRequestException(String message){super(message);}
}
