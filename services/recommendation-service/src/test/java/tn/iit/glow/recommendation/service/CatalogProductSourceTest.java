package tn.iit.glow.recommendation.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class CatalogProductSourceTest {
    @Test
    void loadsProductIdsAndAllCatalogPages() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://catalog-service:8082");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CatalogProductSource source = new CatalogProductSource(builder.build());
        server.expect(requestTo("http://catalog-service:8082/api/v1/products?page=0&size=100"))
                .andRespond(withSuccess(
                        "{\"content\":[{\"id\":11,\"name\":\"Sweat long oversize beige\",\"description\":\"Molleton doux\",\"category\":\"TOP\",\"price\":59.0}],\"totalPages\":2}",
                        MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://catalog-service:8082/api/v1/products?page=1&size=100"))
                .andRespond(withSuccess(
                        "{\"content\":[{\"id\":12,\"name\":\"Robe longue rose poudré\",\"description\":\"Ligne élégante\",\"category\":\"DRESS\",\"price\":89.0}],\"totalPages\":2}",
                        MediaType.APPLICATION_JSON));

        var products = source.findAll();

        assertEquals(2, products.size());
        assertEquals("11", products.get(0).id());
        assertEquals("12", products.get(1).id());
        assertEquals("Casual confortable", products.get(0).style());
        assertEquals(true, products.get(0).colors().contains("Neutres"));
        assertEquals(true, products.get(0).tags().contains("UNIVERSITY"));
        assertEquals("Soft & féminin", products.get(1).style());
        assertEquals(true, products.get(1).colors().contains("Pastels"));
        assertEquals(true, products.get(1).tags().contains("WEDDING"));
        server.verify();
    }
}
