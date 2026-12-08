package com.example.Projet.controller;

import com.example.Projet.dto.ApiDtos;
import io.grpc.stub.StreamObserver;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import tn.iit.glow.beautyscanner.grpc.AnalyzeProductRequest;
import tn.iit.glow.beautyscanner.grpc.BeautyScannerServiceGrpc;
import tn.iit.glow.beautyscanner.grpc.IngredientAnalysis;
import tn.iit.glow.beautyscanner.grpc.ProductAnalysisResponse;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name="bearerAuth")
@RestController
@RequestMapping("/api/v1/beauty")
public class BeautyScannerController {
    private final BeautyScannerServiceGrpc.BeautyScannerServiceBlockingStub blockingStub;
    private final BeautyScannerServiceGrpc.BeautyScannerServiceStub asyncStub;

    public BeautyScannerController(
            BeautyScannerServiceGrpc.BeautyScannerServiceBlockingStub blockingStub,
            BeautyScannerServiceGrpc.BeautyScannerServiceStub asyncStub) {
        this.blockingStub = blockingStub;
        this.asyncStub = asyncStub;
    }

    @PostMapping(value = "/scan", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ApiDtos.ProductAnalysisResponse> analyze(@RequestBody ApiDtos.AnalyzeProductRequest body) {
        AnalyzeProductRequest request = toGrpcRequest(body);
        return Mono.fromCallable(() -> toResponse(
                        blockingStub.withDeadlineAfter(15, TimeUnit.SECONDS).analyzeProduct(request)))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @PostMapping(value = "/scan/stream", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ApiDtos.IngredientAnalysisResponse> streamAnalysis(
            @RequestBody ApiDtos.AnalyzeProductRequest body) {
        AnalyzeProductRequest request = toGrpcRequest(body);
        return Flux.create(sink -> asyncStub.withDeadlineAfter(30, TimeUnit.SECONDS)
                .streamIngredientAnalysis(request, new StreamObserver<>() {
                    @Override public void onNext(IngredientAnalysis item) {
                        sink.next(toResponse(item));
                    }
                    @Override public void onError(Throwable error) { sink.error(error); }
                    @Override public void onCompleted() { sink.complete(); }
                }));
    }

    private static AnalyzeProductRequest toGrpcRequest(ApiDtos.AnalyzeProductRequest body) {
        List<String> ingredients = body.ingredients() == null ? List.of() : body.ingredients();
        return AnalyzeProductRequest.newBuilder()
                .setBarcode(value(body.barcode()))
                .setProductName(value(body.productName()))
                .addAllIngredients(ingredients)
                .setSkinType(value(body.skinType()))
                .build();
    }

    private static ApiDtos.ProductAnalysisResponse toResponse(ProductAnalysisResponse response) {
        return new ApiDtos.ProductAnalysisResponse(response.getBarcode(), response.getProductName(),
                response.getSource(), response.getAverageScreeningScore(), response.getOverallAssessment(),
                response.getIngredientsList().stream().map(BeautyScannerController::toResponse).toList(),
                response.getDisclaimer());
    }

    private static ApiDtos.IngredientAnalysisResponse toResponse(IngredientAnalysis response) {
        return new ApiDtos.IngredientAnalysisResponse(response.getIngredient(), response.getScreeningScore(),
                response.getAssessment(), response.getExplanation());
    }

    private static String value(String value) { return value == null ? "" : value; }
}
