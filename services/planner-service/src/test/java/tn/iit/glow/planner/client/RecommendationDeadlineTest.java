package tn.iit.glow.planner.client;

import io.grpc.*;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tn.iit.glow.planner.api.PlanTypes.Occasion;
import tn.iit.glow.recommendation.grpc.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class RecommendationDeadlineTest {

    @Test
    void deadlineExceededAfterRetries() throws Exception {

        Server server = ServerBuilder.forPort(0)
            .addService(
                new RecommendationServiceGrpc.RecommendationServiceImplBase() {
                    @Override
                    public void rankProducts(
                        RankRequest request,
                        StreamObserver<RankResponse> response) {
                        // Aucune reponse : simulation d'un service lent.
                    }
                }
            ).build().start();

        ManagedChannel channel = ManagedChannelBuilder
            .forAddress("127.0.0.1", server.getPort())
            .usePlaintext()
            .build();

        try {
            RecommendationClient client = new RecommendationClient();

            ReflectionTestUtils.setField(
                client, "stub",
                RecommendationServiceGrpc.newBlockingStub(channel)
            );

            ReflectionTestUtils.setField(
                client, "deadline", Duration.ofSeconds(1)
            );

            UpstreamExceptions.Timeout error = assertThrows(
                UpstreamExceptions.Timeout.class,
                () -> client.rank(
                    "casual",
                    List.of(),
                    Occasion.DAILY,
                    BigDecimal.TEN
                )
            );

            assertEquals(
                Status.Code.DEADLINE_EXCEEDED,
                Status.fromThrowable(error.getCause()).getCode()
            );

        } finally {
            channel.shutdownNow().awaitTermination(
                5, TimeUnit.SECONDS
            );
            server.shutdownNow().awaitTermination(
                5, TimeUnit.SECONDS
            );
        }
    }
}
