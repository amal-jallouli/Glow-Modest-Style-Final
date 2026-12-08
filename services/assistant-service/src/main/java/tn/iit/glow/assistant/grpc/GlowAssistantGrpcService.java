package tn.iit.glow.assistant.grpc;

import io.grpc.Status;
import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;
import java.util.concurrent.atomic.AtomicInteger;
import net.devh.boot.grpc.server.service.GrpcService;
import tn.iit.glow.assistant.service.AssistantEngine;

@GrpcService
public class GlowAssistantGrpcService extends GlowAssistantServiceGrpc.GlowAssistantServiceImplBase {

    private final AssistantEngine engine;

    public GlowAssistantGrpcService(AssistantEngine engine) {
        this.engine = engine;
    }

    @Override
    public void chat(ChatRequest request, StreamObserver<ChatResponse> observer) {
        try {
            observer.onNext(engine.answer(request));
            observer.onCompleted();
        } catch (IllegalArgumentException ex) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException());
        } catch (Exception ex) {
            observer.onError(Status.INTERNAL.withDescription("Erreur interne de l'assistant.").asRuntimeException());
        }
    }

    /**
     * Server-streaming : les fragments générés par Gemini sont relayés au fur et à mesure.
     * Le dernier message (last = true) ne contient pas de texte mais indique le moteur utilisé.
     */
    @Override
    public void streamChat(ChatRequest request, StreamObserver<ChatChunk> observer) {
        ServerCallStreamObserver<ChatChunk> call = observer instanceof ServerCallStreamObserver<ChatChunk> server ? server : null;
        AtomicInteger sequence = new AtomicInteger(1);
        String[] conversationId = {request.getConversationId()};
        try {
            AssistantEngine.StreamResult result = engine.stream(request, text -> {
                if (call != null && call.isCancelled()) return;
                observer.onNext(ChatChunk.newBuilder()
                        .setConversationId(conversationId[0])
                        .setSequence(sequence.getAndIncrement())
                        .setText(text)
                        .setLast(false)
                        .build());
            }, () -> call != null && call.isCancelled());
            if (call != null && call.isCancelled()) return;
            observer.onNext(ChatChunk.newBuilder()
                    .setConversationId(result.conversationId())
                    .setSequence(sequence.getAndIncrement())
                    .setText("")
                    .setLast(true)
                    .setEngine(result.engine())
                    .setNotice(result.notice())
                    .build());
            observer.onCompleted();
        } catch (IllegalArgumentException ex) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException());
        } catch (Exception ex) {
            if (call == null || !call.isCancelled()) {
                observer.onError(Status.INTERNAL.withDescription("Erreur pendant le streaming de la réponse.").asRuntimeException());
            }
        }
    }
}
