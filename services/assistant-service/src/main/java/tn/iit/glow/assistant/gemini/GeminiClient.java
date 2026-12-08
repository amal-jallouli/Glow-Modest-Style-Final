package tn.iit.glow.assistant.gemini;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Client minimal de l'API Gemini (Google Generative Language API, REST v1beta).
 * Utilise uniquement le JDK (java.net.http) et Jackson : aucune dépendance supplémentaire.
 * La clé API est transmise dans l'en-tête x-goog-api-key, jamais dans l'URL ni dans les logs.
 */
public class GeminiClient {

    /** Un message de la conversation, au format attendu par Gemini (role = "user" ou "model"). */
    public record Turn(String role, String text) { }

    public static class GeminiException extends RuntimeException {
        private final int status;
        public GeminiException(String message, int status) { super(message); this.status = status; }
        public GeminiException(String message, Throwable cause) { super(message, cause); this.status = 0; }
        public int status() { return status; }
    }

    private final HttpClient http;
    private final ObjectMapper mapper;
    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final Duration timeout;
    private final double temperature;
    private final int maxOutputTokens;

    public GeminiClient(ObjectMapper mapper, String baseUrl, String apiKey, String model,
                        Duration timeout, double temperature, int maxOutputTokens) {
        this.mapper = mapper;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        this.timeout = timeout;
        this.temperature = temperature;
        this.maxOutputTokens = maxOutputTokens;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public boolean isConfigured() { return !apiKey.isEmpty(); }

    public String model() { return model; }

    /** Appel non streamé : retourne le texte complet généré. */
    public String generate(String systemInstruction, List<Turn> contents) {
        HttpRequest request = request("generateContent", systemInstruction, contents);
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() / 100 != 2) {
                throw new GeminiException(errorMessage(response.body(), response.statusCode()), response.statusCode());
            }
            String text = extractText(mapper.readTree(response.body()));
            if (text.isBlank()) throw new GeminiException("Réponse vide du modèle Gemini.", 502);
            return text;
        } catch (IOException ex) {
            throw new GeminiException("Gemini injoignable : " + ex.getMessage(), ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new GeminiException("Appel Gemini interrompu.", ex);
        }
    }

    /**
     * Appel streamé (Server-Sent Events) : chaque fragment de texte est transmis à onText
     * dès qu'il est produit par le modèle. cancelled permet d'arrêter la lecture si le client se déconnecte.
     * Retourne le texte complet.
     */
    public String stream(String systemInstruction, List<Turn> contents,
                         Consumer<String> onText,
                         BooleanSupplier cancelled) {

        HttpRequest request = request(
            "streamGenerateContent", systemInstruction, contents
        );

        StringBuilder full = new StringBuilder();
        AtomicBoolean expired = new AtomicBoolean(false);
        long started = System.nanoTime();

        ScheduledExecutorService timer =
            Executors.newSingleThreadScheduledExecutor(task -> {
                Thread thread = new Thread(task, "gemini-stream-timeout");
                thread.setDaemon(true);
                return thread;
            });

        try {
            HttpResponse<InputStream> response =
                http.send(request, HttpResponse.BodyHandlers.ofInputStream());

            try (InputStream body = response.body()) {

                long remaining = Math.max(
                    0L,
                    timeout.toNanos() - (System.nanoTime() - started)
                );

                var timeoutTask = timer.schedule(() -> {
                    expired.set(true);
                    try {
                        body.close();
                    } catch (IOException ignored) {
                    }
                }, remaining, TimeUnit.NANOSECONDS);

                try {
                    if (response.statusCode() / 100 != 2) {
                        String errorBody = new String(
                            body.readAllBytes(), StandardCharsets.UTF_8
                        );

                        if (expired.get()) {
                            throw new GeminiException(
                                "Delai Gemini depasse.", 504
                            );
                        }

                        throw new GeminiException(
                            errorMessage(errorBody, response.statusCode()),
                            response.statusCode()
                        );
                    }

                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(
                                body, StandardCharsets.UTF_8))) {

                        String line;

                        while ((line = reader.readLine()) != null) {

                            if (expired.get()) break;

                            if (cancelled != null &&
                                cancelled.getAsBoolean()) break;

                            if (!line.startsWith("data:")) continue;

                            String payload = line.substring(5).trim();

                            if (payload.isEmpty()) continue;
                            if (payload.equals("[DONE]")) break;

                            JsonNode node = mapper.readTree(payload);

                            if (node.has("error")) {
                                throw new GeminiException(
                                    node.path("error").path("message")
                                        .asText("Erreur Gemini"),
                                    502
                                );
                            }

                            String text = extractText(node);

                            if (!text.isEmpty()) {
                                full.append(text);
                                onText.accept(text);
                            }
                        }
                    }

                    if (expired.get()) {
                        throw new GeminiException(
                            "Delai du streaming Gemini depasse.", 504
                        );
                    }

                    if (full.length() == 0 &&
                        (cancelled == null ||
                         !cancelled.getAsBoolean())) {
                        throw new GeminiException(
                            "Reponse vide du modele Gemini.", 502
                        );
                    }

                    return full.toString();

                } finally {
                    timeoutTask.cancel(false);
                }
            }

        } catch (IOException ex) {

            if (expired.get() ||
                ex instanceof java.net.http.HttpTimeoutException) {
                throw new GeminiException(
                    "Delai du streaming Gemini depasse.", 504
                );
            }

            throw new GeminiException(
                "Gemini injoignable : " + ex.getMessage(), ex
            );

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new GeminiException(
                "Appel Gemini interrompu.", ex
            );

        } finally {
            timer.shutdownNow();
        }
    }

    private HttpRequest request(String method, String systemInstruction, List<Turn> contents) {
        if (!isConfigured()) throw new GeminiException("GEMINI_API_KEY n'est pas configurée.", 503);
        String url = baseUrl + "/models/" + URLEncoder.encode(model, StandardCharsets.UTF_8) + ":" + method
                + ("streamGenerateContent".equals(method) ? "?alt=sse" : "");
        try {
            return HttpRequest.newBuilder(URI.create(url))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body(systemInstruction, contents), StandardCharsets.UTF_8))
                    .build();
        } catch (IOException ex) {
            throw new GeminiException("Requête Gemini invalide.", ex);
        }
    }

    String body(String systemInstruction, List<Turn> contents) throws IOException {
        ObjectNode root = mapper.createObjectNode();
        if (systemInstruction != null && !systemInstruction.isBlank()) {
            root.putObject("systemInstruction").putArray("parts").addObject().put("text", systemInstruction);
        }
        ArrayNode array = root.putArray("contents");
        for (Turn turn : contents) {
            ObjectNode content = array.addObject();
            content.put("role", "model".equals(turn.role()) ? "model" : "user");
            content.putArray("parts").addObject().put("text", turn.text());
        }
        ObjectNode config = root.putObject("generationConfig");
        config.put("temperature", temperature);
        config.put("maxOutputTokens", maxOutputTokens);
        return mapper.writeValueAsString(root);
    }

    /** Concatène les parties textuelles du premier candidat, en ignorant les éventuelles « pensées ». */
    static String extractText(JsonNode node) {
        StringBuilder text = new StringBuilder();
        JsonNode parts = node.path("candidates").path(0).path("content").path("parts");
        if (parts.isArray()) {
            for (JsonNode part : parts) {
                if (part.path("thought").asBoolean(false)) continue;
                text.append(part.path("text").asText(""));
            }
        }
        return text.toString();
    }

    private String errorMessage(String body, int status) {
        try {
            String message = mapper.readTree(body).path("error").path("message").asText("");
            if (!message.isBlank()) return "Gemini (" + status + ") : " + message;
        } catch (Exception ignored) {
            // corps non JSON : message générique ci-dessous
        }
        return "Gemini a répondu avec le statut HTTP " + status + ".";
    }
}
