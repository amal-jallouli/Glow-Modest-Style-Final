package tn.iit.glow.beautyscanner.grpc;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;

import tn.iit.glow.beautyscanner.client.OpenBeautyFactsClient;
import tn.iit.glow.beautyscanner.service.BeautyProductAnalyzer;

@GrpcService
public class BeautyScannerGrpcService
        extends BeautyScannerServiceGrpc.BeautyScannerServiceImplBase {

    private final BeautyProductAnalyzer analyzer;

    public BeautyScannerGrpcService(BeautyProductAnalyzer analyzer) {
        this.analyzer = analyzer;
    }

    @Override
    public void analyzeProduct(
            AnalyzeProductRequest request,
            StreamObserver<ProductAnalysisResponse> observer) {

        try {
            observer.onNext(analyzer.analyze(request));
            observer.onCompleted();

        } catch (IllegalArgumentException ex) {
            observer.onError(
                    Status.INVALID_ARGUMENT
                            .withDescription(ex.getMessage())
                            .asRuntimeException());

        } catch (BeautyProductAnalyzer.ProductNotFoundException ex) {
            observer.onError(
                    Status.NOT_FOUND
                            .withDescription(ex.getMessage())
                            .asRuntimeException());

        } catch (OpenBeautyFactsClient.OpenBeautyFactsUnavailableException ex) {
            observer.onError(
                    Status.UNAVAILABLE
                            .withDescription(ex.getMessage())
                            .asRuntimeException());

        } catch (Exception ex) {
            observer.onError(
                    Status.INTERNAL
                            .withDescription("Erreur pendant l'analyse cosmétique.")
                            .asRuntimeException());
        }
    }

    @Override
    public void streamIngredientAnalysis(
            AnalyzeProductRequest request,
            StreamObserver<IngredientAnalysis> observer) {

        try {
            ProductAnalysisResponse result = analyzer.analyze(request);

            for (IngredientAnalysis ingredient : result.getIngredientsList()) {
                observer.onNext(ingredient);
            }

            observer.onCompleted();

        } catch (IllegalArgumentException ex) {
            observer.onError(
                    Status.INVALID_ARGUMENT
                            .withDescription(ex.getMessage())
                            .asRuntimeException());

        } catch (BeautyProductAnalyzer.ProductNotFoundException ex) {
            observer.onError(
                    Status.NOT_FOUND
                            .withDescription(ex.getMessage())
                            .asRuntimeException());

        } catch (OpenBeautyFactsClient.OpenBeautyFactsUnavailableException ex) {
            observer.onError(
                    Status.UNAVAILABLE
                            .withDescription(ex.getMessage())
                            .asRuntimeException());

        } catch (Exception ex) {
            observer.onError(
                    Status.INTERNAL
                            .withDescription("Erreur pendant le streaming des ingrédients.")
                            .asRuntimeException());
        }
    }
}
