package tn.iit.glow.assistant.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tn.iit.glow.assistant.gemini.GeminiClient;
import tn.iit.glow.assistant.gemini.GeminiClient.Turn;
import tn.iit.glow.assistant.grpc.ChatRequest;
import tn.iit.glow.assistant.grpc.ChatResponse;
import tn.iit.glow.assistant.grpc.ChatTurn;

/**
 * Moteur de l'assistant Glow : génère les réponses avec Gemini, en lui fournissant le profil
 * de l'utilisatrice, l'historique de la conversation et un extrait du catalogue réel.
 * Si GEMINI_API_KEY n'est pas configurée ou si Gemini ne répond pas, un moteur à règles
 * local prend le relais et la réponse est marquée RULE_BASED_FALLBACK.
 */
@Service
public class AssistantEngine {

    public static final String ENGINE_GEMINI = "GEMINI";
    public static final String ENGINE_FALLBACK = "RULE_BASED_FALLBACK";
    private static final int MAX_HISTORY_TURNS = 12;
    private static final int MAX_TEXT_LENGTH = 2000;
    private static final Logger log = LoggerFactory.getLogger(AssistantEngine.class);

    /** Résultat d'une réponse streamée. */
    public record StreamResult(String conversationId, String engine, String notice) { }

    private final GeminiClient gemini;
    private final CatalogContext catalog;

    public AssistantEngine(
            ObjectMapper mapper,
            CatalogContext catalog,
            @Value("${glow.assistant.gemini.api-key:}") String apiKey,
            @Value("${glow.assistant.gemini.model:gemini-flash-latest}") String model,
            @Value("${glow.assistant.gemini.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl,
            @Value("${glow.assistant.gemini.timeout-seconds:60}") int timeoutSeconds,
            @Value("${glow.assistant.gemini.temperature:0.7}") double temperature,
            @Value("${glow.assistant.gemini.max-output-tokens:2048}") int maxOutputTokens) {
        this.catalog = catalog;
        this.gemini = new GeminiClient(mapper, baseUrl, apiKey, model, Duration.ofSeconds(timeoutSeconds),
                temperature, maxOutputTokens);
        if (gemini.isConfigured()) {
            log.info("Assistant Glow : Gemini activé (modèle {}).", model);
        } else {
            log.warn("Assistant Glow : GEMINI_API_KEY absente, le moteur à règles local sera utilisé.");
        }
    }

    /** Réponse complète (RPC unaire). */
    public ChatResponse answer(ChatRequest request) {
        String message = validate(request);
        String conversationId = conversationId(request);
        String intent = detectIntent(message);
        String answer;
        String engine;
        if (gemini.isConfigured()) {
            try {
                answer = gemini.generate(systemInstruction(request), contents(request, message));
                engine = ENGINE_GEMINI;
            } catch (GeminiClient.GeminiException ex) {
                log.warn("Gemini indisponible, repli local : {}", ex.getMessage());
                answer = ruleBasedAnswer(intent);
                engine = ENGINE_FALLBACK;
            }
        } else {
            answer = ruleBasedAnswer(intent);
            engine = ENGINE_FALLBACK;
        }
        return ChatResponse.newBuilder()
                .setConversationId(conversationId)
                .setAnswer(answer)
                .setDetectedIntent(intent)
                .addAllSuggestions(suggestions(intent))
                .setEngine(engine)
                .build();
    }

    /** Réponse streamée : chaque fragment produit par Gemini est transmis immédiatement. */
    public StreamResult stream(ChatRequest request, Consumer<String> onText, BooleanSupplier cancelled) {
        String message = validate(request);
        String conversationId = conversationId(request);
        String intent = detectIntent(message);
        if (gemini.isConfigured()) {
            boolean[] started = {false};
            try {
                gemini.stream(systemInstruction(request), contents(request, message), text -> {
                    started[0] = true;
                    onText.accept(text);
                }, cancelled);
                return new StreamResult(conversationId, ENGINE_GEMINI, "");
            } catch (GeminiClient.GeminiException ex) {
                log.warn("Gemini indisponible pendant le streaming : {}", ex.getMessage());
                if (started[0]) {
                    // Une partie de la réponse a déjà été envoyée : on signale l'interruption sans inventer la suite.
                    return new StreamResult(conversationId, ENGINE_GEMINI,
                            "La réponse de Gemini a été interrompue. Tu peux renvoyer ta question.");
                }
                streamWords(ruleBasedAnswer(intent), onText);
                return new StreamResult(conversationId, ENGINE_FALLBACK,
                        "Gemini est momentanément indisponible : réponse générée par le moteur local.");
            }
        }
        streamWords(ruleBasedAnswer(intent), onText);
        return new StreamResult(conversationId, ENGINE_FALLBACK,
                "Gemini n'est pas configuré (GEMINI_API_KEY) : réponse générée par le moteur local.");
    }

    // ------------------------------------------------------------------ prompt

    String systemInstruction(ChatRequest request) {
        String language = request.getLanguage().isBlank() ? "fr" : request.getLanguage();
        StringBuilder prompt = new StringBuilder();
        prompt.append("""
                Tu es « Glow », l'assistante mode et beauté de l'application Glow & Modest Style.
                La plateforme s'adresse à des jeunes femmes qui portent le hijab et cherchent des looks modestes,
                des routines skincare et makeup adaptées et des produits disponibles.

                Règles :
                - Réponds dans la langue de l'utilisatrice (langue préférée : %s), avec un ton chaleureux et bienveillant, en la tutoyant.
                - Sois concrète et concise : 2 à 4 paragraphes courts au maximum, sans titres Markdown ni gras. Tu peux utiliser des puces « • ».
                - Les tenues proposées sont toujours modestes (couvrantes, amples, compatibles avec le hijab).
                - Les prix sont en dinars tunisiens (DT). Respecte le budget indiqué et n'invente jamais un prix.
                - Pour la peau, donne des conseils généraux ; ce n'est pas un avis médical. En cas d'irritation, oriente vers un professionnel.
                - Si un produit du catalogue ci-dessous est pertinent, recommande-le (3 au maximum) et ajoute, à la toute fin de ta réponse,
                  un marqueur par produit au format exact [[product:ID]] (par exemple [[product:4]]). N'utilise jamais un ID absent du catalogue.
                - Si aucun produit du catalogue ne convient, dis-le simplement, sans marqueur.
                - Reste dans ton domaine (mode modeste, beauté, bien-être, organisation de garde-robe). Décline poliment le reste.
                """.formatted(language));

        prompt.append("\nProfil de l'utilisatrice :\n");
        if (!request.getUserName().isBlank()) prompt.append("- Prénom : ").append(request.getUserName()).append('\n');
        if (!request.getStylePreference().isBlank()) prompt.append("- Style préféré : ").append(request.getStylePreference()).append('\n');
        if (!request.getFavoriteColors().isBlank()) prompt.append("- Palette de couleurs : ").append(request.getFavoriteColors()).append('\n');
        if (!request.getOccasion().isBlank()) prompt.append("- Occasion : ").append(request.getOccasion()).append('\n');
        if (request.getBudget() > 0) prompt.append("- Budget maximum : ").append(Math.round(request.getBudget())).append(" DT\n");
        if (request.getCategoriesCount() > 0) prompt.append("- Univers préférés : ").append(String.join(", ", request.getCategoriesList())).append('\n');

        List<CatalogContext.CatalogProduct> products = catalog.products();
        if (!products.isEmpty()) {
            prompt.append("\nCatalogue disponible (ID | nom | catégorie | prix | description) :\n");
            for (CatalogContext.CatalogProduct product : products) {
                prompt.append("- ").append(product.id()).append(" | ").append(product.name()).append(" | ")
                        .append(product.category()).append(" | ").append(formatPrice(product.price())).append(" DT | ")
                        .append(product.description()).append('\n');
            }
        } else {
            prompt.append("\nLe catalogue n'est pas disponible pour le moment : ne cite aucun produit précis et n'ajoute aucun marqueur.\n");
        }
        return prompt.toString();
    }

    List<Turn> contents(ChatRequest request, String message) {
        List<ChatTurn> history = request.getHistoryList();
        int from = Math.max(0, history.size() - MAX_HISTORY_TURNS);
        List<Turn> turns = new ArrayList<>();
        for (ChatTurn turn : history.subList(from, history.size())) {
            String text = truncate(turn.getText());
            if (text.isBlank()) continue;
            String role = "assistant".equalsIgnoreCase(turn.getRole()) || "model".equalsIgnoreCase(turn.getRole())
                    ? "model" : "user";
            if (turns.isEmpty() && role.equals("model")) continue; // Gemini attend un premier message utilisateur
            turns.add(new Turn(role, text));
        }
        turns.add(new Turn("user", message));
        return turns;
    }

    // ------------------------------------------------------------------ repli local

    private String validate(ChatRequest request) {
        String message = request.getMessage().trim();
        if (message.isEmpty()) throw new IllegalArgumentException("Le message ne peut pas être vide.");
        return truncate(message);
    }

    private static String conversationId(ChatRequest request) {
        return request.getConversationId().isBlank() ? UUID.randomUUID().toString() : request.getConversationId();
    }

    private static String truncate(String text) {
        String value = text == null ? "" : text.trim();
        return value.length() > MAX_TEXT_LENGTH ? value.substring(0, MAX_TEXT_LENGTH) : value;
    }

    private static String formatPrice(double price) {
        return price == Math.rint(price) ? String.valueOf((long) price) : String.format(Locale.ROOT, "%.2f", price);
    }

    private static void streamWords(String answer, Consumer<String> onText) {
        String[] words = answer.split("(?<=\\s)");
        StringBuilder chunk = new StringBuilder();
        for (String word : words) {
            chunk.append(word);
            if (chunk.length() >= 40) {
                onText.accept(chunk.toString());
                chunk.setLength(0);
            }
        }
        if (chunk.length() > 0) onText.accept(chunk.toString());
    }

    String detectIntent(String message) {
        String normalized = message.toLowerCase(Locale.ROOT);
        if (containsAny(normalized, "hijab", "voile", "foulard")) return "HIJAB_STYLING";
        if (containsAny(normalized, "budget", "prix", "cher", "économ")) return "BUDGET_STYLING";
        if (containsAny(normalized, "peau", "skincare", "routine", "ingredient", "ingrédient", "sérum", "serum")) return "BEAUTY_ROUTINE";
        if (containsAny(normalized, "makeup", "maquillage", "gloss", "blush", "mascara")) return "MAKEUP";
        if (containsAny(normalized, "tenue", "look", "outfit", "style", "occasion", "abaya", "robe")) return "OUTFIT_STYLING";
        return "GENERAL_GLOW_HELP";
    }

    private static List<String> suggestions(String intent) {
        return switch (intent) {
            case "HIJAB_STYLING" -> List.of("Proposer trois couleurs de hijab", "Créer un look pour une occasion", "Adapter le look à mon budget");
            case "BUDGET_STYLING" -> List.of("Créer un look petit budget", "Trouver des alternatives", "Réutiliser ma garde-robe");
            case "BEAUTY_ROUTINE" -> List.of("Construire une routine simple", "Comprendre un ingrédient", "Vérifier la compatibilité des produits");
            case "MAKEUP" -> List.of("Un maquillage naturel", "Un look soft glam", "Les essentiels du teint");
            case "OUTFIT_STYLING" -> List.of("Look casual", "Look élégant", "Look pour une occasion spéciale");
            default -> List.of("Créer une tenue", "Conseil hijab", "Routine beauté", "Conseil budget");
        };
    }

    private static String ruleBasedAnswer(String intent) {
        return switch (intent) {
            case "HIJAB_STYLING" -> "Pour composer un look harmonieux, choisis d'abord la couleur principale de ta tenue, puis un hijab dans une teinte complémentaire. "
                    + "Pour un rendu élégant et modeste, garde une silhouette équilibrée et limite les imprimés à une seule pièce.";
            case "BUDGET_STYLING" -> "On peut construire une tenue cohérente en partant des pièces que tu possèdes déjà. "
                    + "Définis un budget maximum, privilégie une pièce polyvalente et complète-la avec des accessoires simples.";
            case "BEAUTY_ROUTINE" -> "Pour une routine beauté, commence par identifier ton type de peau et tes objectifs. "
                    + "Introduis les nouveaux produits un par un et vérifie la liste INCI. En cas d'irritation persistante, demande conseil à un professionnel.";
            case "MAKEUP" -> "Pour un maquillage naturel, unifie le teint par petites touches, ajoute un blush doux et termine avec un gloss nude. "
                    + "Garde une seule pièce forte : les yeux ou les lèvres.";
            case "OUTFIT_STYLING" -> "Pour créer une tenue modeste, pars de l'occasion et d'une pièce centrale, puis ajoute deux ou trois éléments qui partagent une palette de couleurs. "
                    + "Je peux ensuite adapter la proposition à tes préférences et à ton budget.";
            default -> "Bienvenue dans Glow & Modest Style ! Je peux t'aider à composer des tenues modestes, harmoniser les couleurs, "
                    + "organiser une routine beauté et respecter ton budget. Dis-moi ce que tu souhaites préparer.";
        };
    }

    private static boolean containsAny(String source, String... values) {
        for (String value : values) {
            if (source.contains(value)) return true;
        }
        return false;
    }
}
