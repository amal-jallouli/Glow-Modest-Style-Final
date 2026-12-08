package tn.iit.glow.planner.client.partner;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.transport.http.HttpUrlConnectionMessageSender;

@Configuration
public class PartnerStoreConfiguration {
    @Bean
    Jaxb2Marshaller partnerStoreMarshaller() {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();
        marshaller.setClassesToBeBound(PartnerAvailabilityRequest.class, PartnerAvailabilityResponse.class);
        return marshaller;
    }

    @Bean
    WebServiceTemplate partnerStoreWebServiceTemplate(
            Jaxb2Marshaller partnerStoreMarshaller,
            @Value("${planner.clients.partner-store.url}") String partnerStoreUrl,
            @Value("${planner.clients.partner-store.connect-timeout:2s}") java.time.Duration connectTimeout,
            @Value("${planner.clients.partner-store.read-timeout:3s}") java.time.Duration readTimeout) {
        HttpUrlConnectionMessageSender messageSender = new HttpUrlConnectionMessageSender();
        messageSender.setConnectionTimeout(connectTimeout);
        messageSender.setReadTimeout(readTimeout);
        WebServiceTemplate template = new WebServiceTemplate(partnerStoreMarshaller);
        template.setDefaultUri(partnerStoreUrl);
        template.setMessageSender(messageSender);
        return template;
    }
}
