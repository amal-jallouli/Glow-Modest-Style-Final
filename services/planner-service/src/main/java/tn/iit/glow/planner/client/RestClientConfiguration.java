package tn.iit.glow.planner.client;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfiguration {
    @Bean
    @Qualifier("profileRestClient")
    RestClient profileRestClient(
            RestClient.Builder builder,
            @Value("${planner.clients.profile.base-url}") String baseUrl,
            @Value("${planner.clients.profile.connect-timeout:2s}") Duration connectTimeout,
            @Value("${planner.clients.profile.read-timeout:3s}") Duration readTimeout) {
        return create(builder, baseUrl, connectTimeout, readTimeout);
    }

    @Bean
    @Qualifier("catalogRestClient")
    RestClient catalogRestClient(
            RestClient.Builder builder,
            @Value("${planner.clients.catalog.base-url}") String baseUrl,
            @Value("${planner.clients.catalog.connect-timeout:2s}") Duration connectTimeout,
            @Value("${planner.clients.catalog.read-timeout:3s}") Duration readTimeout) {
        return create(builder, baseUrl, connectTimeout, readTimeout);
    }

    @Bean
    @Qualifier("benefitsRestClient")
    RestClient benefitsRestClient(
            RestClient.Builder builder,
            @Value("${planner.clients.challenges.base-url}") String baseUrl,
            @Value("${planner.clients.challenges.connect-timeout:2s}") Duration connectTimeout,
            @Value("${planner.clients.challenges.read-timeout:3s}") Duration readTimeout) {
        return create(builder, baseUrl, connectTimeout, readTimeout);
    }

    private RestClient create(
            RestClient.Builder builder, String baseUrl, Duration connectTimeout, Duration readTimeout) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeout);
        requestFactory.setReadTimeout(readTimeout);
        return builder.clone().baseUrl(baseUrl).requestFactory(requestFactory).build();
    }
}
