package com.example.Projet.controller;

import com.example.Projet.dto.ApiDtos;
import com.example.Projet.config.ClientIdentity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import io.grpc.stub.ClientCallStreamObserver;
import io.grpc.stub.ClientResponseObserver;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import tn.iit.glow.assistant.grpc.ChatChunk;
import tn.iit.glow.assistant.grpc.ChatRequest;
import tn.iit.glow.assistant.grpc.ChatResponse;
import tn.iit.glow.assistant.grpc.ChatTurn;
import tn.iit.glow.assistant.grpc.GlowAssistantServiceGrpc;

/** Assistant Glow : REST/SSE côté frontend, gRPC vers assistant-service (moteur Gemini). */
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name="bearerAuth")
@RestController
@RequestMapping("/api/v1/assistant")
public class AssistantController {
    private static final int MAX_HISTORY = 20;

    private final GlowAssistantServiceGrpc.GlowAssistantServiceBlockingStub blockingStub;
    private final GlowAssistantServiceGrpc.GlowAssistantServiceStub asyncStub;

    public AssistantController(
            GlowAssistantServiceGrpc.GlowAssistantServiceBlockingStub blockingStub,
            GlowAssistantServiceGrpc.GlowAssistantServiceStub asyncStub) {
        this.blockingStub = blockingStub;
        this.asyncStub = asyncStub;
    }

    @PostMapping(value = "/chat", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ApiDtos.AssistantChatResponse> chat(@RequestBody ApiDtos.AssistantChatRequest body, @AuthenticationPrincipal Jwt jwt) {
        ClientIdentity.require(jwt, body.userId());
        ChatRequest request = toGrpcRequest(body);
        return Mono.fromCallable(() -> toResponse(
                        blockingStub.withDeadlineAfter(75, TimeUnit.SECONDS).chat(request)))
                .subscribeOn(Schedulers.boundedElastic());
    }

    /**
     * Réponse streamée en Server-Sent Events. Si le navigateur interrompt la requête
     * (bouton « Arrêter »), l'appel gRPC est annulé et la génération Gemini s'arrête.
     */
    @PostMapping(value = "/chat/stream", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ApiDtos.ChatChunkResponse> streamChat(@RequestBody ApiDtos.AssistantChatRequest body, @AuthenticationPrincipal Jwt jwt) {
        ClientIdentity.require(jwt, body.userId());
        ChatRequest request = toGrpcRequest(body);
        return Flux.create(sink -> asyncStub.withDeadlineAfter(90, TimeUnit.SECONDS)
                .streamChat(request, new ClientResponseObserver<ChatRequest, ChatChunk>() {
                    @Override public void beforeStart(ClientCallStreamObserver<ChatRequest> call) {
                        sink.onCancel(() -> call.cancel("Client déconnecté", null));
                    }
                    @Override public void onNext(ChatChunk chunk) {
                        sink.next(new ApiDtos.ChatChunkResponse(
                                chunk.getConversationId(), chunk.getSequence(), chunk.getText(), chunk.getLast(),
                                chunk.getEngine(), chunk.getNotice()));
                    }
                    @Override public void onError(Throwable error) { sink.error(error); }
                    @Override public void onCompleted() { sink.complete(); }
                }));
    }

    private static ChatRequest toGrpcRequest(ApiDtos.AssistantChatRequest body) {
        ChatRequest.Builder builder = ChatRequest.newBuilder()
                .setUserId(value(body.userId()))
                .setMessage(value(body.message()))
                .setLanguage(body.language() == null || body.language().isBlank() ? "fr" : body.language())
                .setStylePreference(value(body.stylePreference()))
                .setBudget(body.budget())
                .setFavoriteColors(value(body.favoriteColors()))
                .setOccasion(value(body.occasion()))
                .setUserName(value(body.userName()))
                .setConversationId(value(body.conversationId()));
        if (body.categories() != null) {
            body.categories().stream().filter(c -> c != null && !c.isBlank()).forEach(builder::addCategories);
        }
        List<ApiDtos.ChatTurnDto> history = body.history() == null ? List.of() : body.history();
        history.stream()
                .skip(Math.max(0, history.size() - MAX_HISTORY))
                .filter(turn -> turn != null && turn.text() != null && !turn.text().isBlank())
                .forEach(turn -> builder.addHistory(ChatTurn.newBuilder()
                        .setRole(value(turn.role()))
                        .setText(turn.text())
                        .build()));
        return builder.build();
    }

    private static ApiDtos.AssistantChatResponse toResponse(ChatResponse response) {
        return new ApiDtos.AssistantChatResponse(response.getConversationId(), response.getAnswer(),
                response.getDetectedIntent(), response.getSuggestionsList(), response.getEngine());
    }

    private static String value(String value) { return value == null ? "" : value; }
}
