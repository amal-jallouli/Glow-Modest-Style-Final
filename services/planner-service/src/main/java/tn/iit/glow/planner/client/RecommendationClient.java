package tn.iit.glow.planner.client;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.iit.glow.planner.api.PlanTypes.Occasion;
import tn.iit.glow.recommendation.grpc.Criteria;
import tn.iit.glow.recommendation.grpc.RankRequest;
import tn.iit.glow.recommendation.grpc.RankResponse;
import tn.iit.glow.recommendation.grpc.RecommendationServiceGrpc;
import tn.iit.glow.planner.client.UpstreamExceptions.Timeout;
import tn.iit.glow.planner.client.UpstreamExceptions.Unavailable;

@Component
public class RecommendationClient {
    private final io.github.resilience4j.retry.Retry retry = io.github.resilience4j.retry.Retry.of("recommendationService",
        io.github.resilience4j.retry.RetryConfig.custom().maxAttempts(3)
            .intervalFunction(io.github.resilience4j.core.IntervalFunction.ofExponentialBackoff(300L,2.0))
            .retryOnException(e -> e instanceof StatusRuntimeException ex &&
                (ex.getStatus().getCode()==Status.Code.UNAVAILABLE || ex.getStatus().getCode()==Status.Code.DEADLINE_EXCEEDED))
            .build());
    public RecommendationClient() {
        retry.getEventPublisher().onRetry(event -> org.slf4j.LoggerFactory.getLogger(getClass()).warn("RECOMMENDATION_RETRY attempt={}",event.getNumberOfRetryAttempts()));
    }
    @GrpcClient("recommendation")
    private RecommendationServiceGrpc.RecommendationServiceBlockingStub stub;

    @Value("${planner.clients.recommendation.deadline:3s}")
    private Duration deadline;

    /** Nombre de produits classes demandes : tout le catalogue, pour pouvoir composer une tenue complete. */
    @Value("${planner.clients.recommendation.limit:100}")
    private int limit = 100;

    public List<tn.iit.glow.recommendation.grpc.Recommendation> rank(
            String style, List<String> colors, Occasion occasion, BigDecimal budget) {
        Criteria criteria = Criteria.newBuilder()
                .setStyle(style == null ? "" : style)
                .addAllColors(colors)
                .setOccasion(occasion.name())
                .setMaxBudget(0.0)
                .build();
        try {
            RankResponse response = retry.executeSupplier(() -> stub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS)
                    .rankProducts(RankRequest.newBuilder().setCriteria(criteria).setLimit(limit).build()));
            return response.getRecommendationsList();
        } catch (StatusRuntimeException exception) {
            Status.Code code = exception.getStatus().getCode();
            if (code == Status.Code.DEADLINE_EXCEEDED) {
                throw new Timeout("Recommendation", exception);
            }
            throw new Unavailable("Recommendation", exception);
        }
    }
}
