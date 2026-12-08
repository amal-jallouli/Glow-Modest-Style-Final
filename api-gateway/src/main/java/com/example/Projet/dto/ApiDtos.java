package com.example.Projet.dto;

import java.util.List;

/** DTOs REST échangés entre le frontend et l'API Gateway. */
public final class ApiDtos {
    private ApiDtos() { }

    /** Un tour de conversation déjà échangé : role = "user" ou "assistant". */
    public record ChatTurnDto(String role, String text) { }
    public record AssistantChatRequest(
            String userId, String message, String language,
            String stylePreference, double budget,
            List<ChatTurnDto> history, String favoriteColors, String occasion,
            List<String> categories, String userName, String conversationId) { }
    public record AssistantChatResponse(
            String conversationId, String answer, String detectedIntent,
            List<String> suggestions, String engine) { }
    public record ChatChunkResponse(
            String conversationId, int sequence, String text, boolean last,
            String engine, String notice) { }


    public record AnalyzeProductRequest(
            String barcode, String productName, List<String> ingredients,
            String skinType) { }
    public record IngredientAnalysisResponse(
            String ingredient, double screeningScore, String assessment,
            String explanation) { }
    public record ProductAnalysisResponse(
            String barcode, String productName, String source,
            double averageScreeningScore, String overallAssessment,
            List<IngredientAnalysisResponse> ingredients, String disclaimer) { }

    public record ChallengeResponse(
            String challengeId, String title, String description, String category,
            int target, int pointsReward, String startDate, String endDate,
            String badgeName, int currentProgress, boolean joined) { }
    public record JoinChallengeRequest(String userId) { }
    public record SubmitProgressRequest(
            String userId, int progressIncrement, String proofNote) { }
    public record ParticipationResponse(
            boolean success, String message, int currentProgress,
            boolean completed, int pointsAwarded, String badgeUnlocked) { }
    public record ChallengePhotoResponse(
            long photoId, String fileName, String contentType, long fileSize, String createdAt, String url) { }
    public record RewardsResponse(String userId, int totalPoints, List<String> badges) { }
    public record LeaderboardEntryResponse(
            int rank, String userId, int points, String displayName) { }

    public record ApiError(int status, String code, String message) { }
}
