package com.example.Projet.config;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tn.iit.glow.assistant.grpc.GlowAssistantServiceGrpc;
import tn.iit.glow.beautyscanner.grpc.BeautyScannerServiceGrpc;
import tn.iit.glow.challenges.grpc.GlowChallengesServiceGrpc;

@Configuration
public class GrpcClientConfig {

    private ManagedChannel channel(String host, int port) {
        return ManagedChannelBuilder.forAddress(host, port).usePlaintext()
                .maxInboundMessageSize(50 * 1024 * 1024).build();
    }

    @Bean(name = "assistantChannel", destroyMethod = "shutdownNow")
    ManagedChannel assistantChannel(
            @Value("${glow.grpc.assistant.host}") String host,
            @Value("${glow.grpc.assistant.port}") int port) {
        return channel(host, port);
    }

    @Bean
    GlowAssistantServiceGrpc.GlowAssistantServiceBlockingStub assistantBlockingStub(
            @Qualifier("assistantChannel") ManagedChannel channel) {
        return GlowAssistantServiceGrpc.newBlockingStub(channel);
    }

    @Bean
    GlowAssistantServiceGrpc.GlowAssistantServiceStub assistantAsyncStub(
            @Qualifier("assistantChannel") ManagedChannel channel) {
        return GlowAssistantServiceGrpc.newStub(channel);
    }

    @Bean(name = "beautyScannerChannel", destroyMethod = "shutdownNow")
    ManagedChannel beautyScannerChannel(
            @Value("${glow.grpc.beauty-scanner.host}") String host,
            @Value("${glow.grpc.beauty-scanner.port}") int port) {
        return channel(host, port);
    }

    @Bean
    BeautyScannerServiceGrpc.BeautyScannerServiceBlockingStub beautyScannerBlockingStub(
            @Qualifier("beautyScannerChannel") ManagedChannel channel) {
        return BeautyScannerServiceGrpc.newBlockingStub(channel);
    }

    @Bean
    BeautyScannerServiceGrpc.BeautyScannerServiceStub beautyScannerAsyncStub(
            @Qualifier("beautyScannerChannel") ManagedChannel channel) {
        return BeautyScannerServiceGrpc.newStub(channel);
    }

    @Bean(name = "glowChallengesChannel", destroyMethod = "shutdownNow")
    ManagedChannel glowChallengesChannel(
            @Value("${glow.grpc.glow-challenges.host}") String host,
            @Value("${glow.grpc.glow-challenges.port}") int port) {
        return channel(host, port);
    }

    @Bean
    GlowChallengesServiceGrpc.GlowChallengesServiceBlockingStub glowChallengesBlockingStub(
            @Qualifier("glowChallengesChannel") ManagedChannel channel) {
        return GlowChallengesServiceGrpc.newBlockingStub(channel);
    }

    @Bean
    GlowChallengesServiceGrpc.GlowChallengesServiceStub glowChallengesAsyncStub(
            @Qualifier("glowChallengesChannel") ManagedChannel channel) {
        return GlowChallengesServiceGrpc.newStub(channel);
    }
}
