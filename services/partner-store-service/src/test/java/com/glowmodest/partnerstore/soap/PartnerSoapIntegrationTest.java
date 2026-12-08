package com.glowmodest.partnerstore.soap;
import com.glowmodest.partnerstore.endpoint.PartnerStoreEndpoint;
import com.glowmodest.partnerstore.exception.ProductNotFoundException;
import com.glowmodest.partnerstore.model.StockItem;
import com.glowmodest.partnerstore.service.StockService;
import org.junit.jupiter.api.*;
import org.springframework.context.annotation.*;
import org.springframework.ws.config.annotation.EnableWs;
import org.springframework.ws.test.server.MockWebServiceClient;
import org.springframework.xml.transform.StringSource;
import static org.mockito.Mockito.*;
import static org.springframework.ws.test.server.RequestCreators.withPayload;
import static org.springframework.ws.test.server.ResponseMatchers.*;
class PartnerSoapIntegrationTest {
  @Configuration @EnableWs static class Config {
    @Bean StockService stockService(){ return mock(StockService.class); }
    @Bean PartnerStoreEndpoint endpoint(StockService stock){ return new PartnerStoreEndpoint(stock); }
    @Bean org.springframework.ws.soap.server.endpoint.SoapFaultAnnotationExceptionResolver faults(){
      return new org.springframework.ws.soap.server.endpoint.SoapFaultAnnotationExceptionResolver();
    }
  }
  private static final String NS="http://glowmodest.com/partner-store";
  @Test void operationsAndFault() {
    try(var ctx=new AnnotationConfigApplicationContext(Config.class)) {
      StockService stock=ctx.getBean(StockService.class);
      when(stock.findStock("1",2)).thenReturn(new StockItem("1",7,"Lune Modeste","lune-modeste"));
      when(stock.findStock("1",1)).thenReturn(new StockItem("1",7,"Lune Modeste","lune-modeste"));
      when(stock.findStock("999",1)).thenThrow(new ProductNotFoundException("999"));
      var client=MockWebServiceClient.createClient(ctx);
      client.sendRequest(withPayload(xml("CheckAvailabilityRequest","<productId>1</productId><requestedQuantity>2</requestedQuantity>")))
        .andExpect(noFault()).andExpect(payload(xml("CheckAvailabilityResponse","<productId>1</productId><available>true</available><availableQuantity>7</availableQuantity><storeName>Lune Modeste</storeName><message>Requested quantity is available</message>")));
      client.sendRequest(withPayload(xml("GetProductStockRequest","<productId>1</productId>")))
        .andExpect(noFault()).andExpect(payload(xml("GetProductStockResponse","<productId>1</productId><availableQuantity>7</availableQuantity><storeName>Lune Modeste</storeName><inStock>true</inStock>")));
      client.sendRequest(withPayload(xml("GetProductStockRequest","<productId>999</productId>"))).andExpect(clientOrSenderFault());
    }
  }
  private static StringSource xml(String tag,String content){return new StringSource("<"+tag+" xmlns=\""+NS+"\">"+content+"</"+tag+">");}
}
