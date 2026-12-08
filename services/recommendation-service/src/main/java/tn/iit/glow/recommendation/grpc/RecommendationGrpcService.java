package tn.iit.glow.recommendation.grpc;

import io.grpc.Status;
import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;
import java.util.List;
import net.devh.boot.grpc.server.service.GrpcService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClientException;
import tn.iit.glow.recommendation.service.RecommendationEngine;

@GrpcService
public class RecommendationGrpcService extends RecommendationServiceGrpc.RecommendationServiceImplBase {

    private static final Logger log = LoggerFactory.getLogger(RecommendationGrpcService.class);

    private final RecommendationEngine engine;

    public RecommendationGrpcService(RecommendationEngine engine) {
        this.engine = engine;
    }

    /** RPC unaire. */
    @Override
    public void rankProducts(RankRequest request, StreamObserver<RankResponse> responseObserver) {
        List<Recommendation> result = prepare(request, responseObserver);
        if (result == null) {
            return;
        }
        log.info("RankProducts : {} recommandation(s)", result.size());
        responseObserver.onNext(RankResponse.newBuilder().addAllRecommendations(result).build());
        responseObserver.onCompleted();
    }

    /** RPC server-streaming : une recommandation a la fois, du meilleur au moins bon. */
    @Override
    public void streamRecommendations(RankRequest request, StreamObserver<Recommendation> responseObserver) {
        List<Recommendation> result = prepare(request, responseObserver);
        if (result == null) {
            return;
        }
        ServerCallStreamObserver<Recommendation> call = (ServerCallStreamObserver<Recommendation>) responseObserver;
        for (Recommendation r : result) {
            if (call.isCancelled()) {
                log.info("StreamRecommendations annule par le client");
                return;
            }
            call.onNext(r);
        }
        call.onCompleted();
    }

    /** Valide la requete et calcule le resultat. Renvoie null si une erreur gRPC a ete envoyee. */
    private List<Recommendation> prepare(RankRequest request, StreamObserver<?> observer) {
        if (!request.hasCriteria()) {
            observer.onError(Status.INVALID_ARGUMENT
                    .withDescription("criteria est obligatoire").asRuntimeException());
            return null;
        }
        if (request.getCriteria().getMaxBudget() < 0) {
            observer.onError(Status.INVALID_ARGUMENT
                    .withDescription("max_budget ne peut pas etre negatif").asRuntimeException());
            return null;
        }
        try {
            List<Recommendation> recommendations = engine.recommend(request.getCriteria(), request.getLimit());
            if (recommendations.isEmpty()) {
                observer.onError(Status.NOT_FOUND
                        .withDescription("aucun produit disponible a classer").asRuntimeException());
                return null;
            }
            return recommendations;
        } catch (RestClientException e) {
            log.warn("Catalog Service unavailable", e);
            observer.onError(Status.UNAVAILABLE
                    .withDescription("Catalog Service unavailable").asRuntimeException());
            return null;
        } catch (RuntimeException e) {
            log.error("Erreur interne", e);
            observer.onError(Status.INTERNAL
                    .withDescription("erreur interne du service").asRuntimeException());
            return null;
        }
    }
}
