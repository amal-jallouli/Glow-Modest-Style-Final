package tn.iit.glow.planner.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.test.util.ReflectionTestUtils;
import tn.iit.glow.planner.api.GeneratePlanRequest;
import tn.iit.glow.planner.api.PlanResponse.Availability;
import tn.iit.glow.planner.api.PlanTypes.AvailabilityStatus;
import tn.iit.glow.planner.api.PlanTypes.Occasion;
import tn.iit.glow.planner.api.PlanTypes.PlanStatus;
import tn.iit.glow.planner.client.CatalogClient;
import tn.iit.glow.planner.client.CatalogProduct;
import tn.iit.glow.planner.client.ProfileClient;
import tn.iit.glow.planner.client.ProfileResponse;
import tn.iit.glow.planner.client.RecommendationClient;
import tn.iit.glow.planner.client.UpstreamExceptions;
import tn.iit.glow.planner.client.benefits.UserBenefitsClient;
import tn.iit.glow.planner.client.benefits.UserBenefitsResponse;
import tn.iit.glow.planner.client.partner.PartnerAvailability;
import tn.iit.glow.planner.client.partner.PartnerStoreClient;
import tn.iit.glow.planner.persistence.GeneratedPlan;
import tn.iit.glow.planner.persistence.GeneratedPlanRepository;
import tn.iit.glow.recommendation.grpc.Recommendation;

class PlannerServiceTest {
    private final ProfileClient profileClient = org.mockito.Mockito.mock(ProfileClient.class);
    private final CatalogClient catalogClient = org.mockito.Mockito.mock(CatalogClient.class);
    private final RecommendationClient recommendationClient = org.mockito.Mockito.mock(RecommendationClient.class);
    private final PartnerStoreClient partnerStoreClient = org.mockito.Mockito.mock(PartnerStoreClient.class);
    private final GeneratedPlanRepository planRepository = org.mockito.Mockito.mock(GeneratedPlanRepository.class);
    private final PlannerService plannerService = new PlannerService(
            profileClient, catalogClient, recommendationClient, partnerStoreClient,
            planRepository, new ObjectMapper().findAndRegisterModules(), 3);

    @Test
    void rejectsExclusiveBeigeThemeWhenBadgeIsNotEarned() {
        when(profileClient.getProfile(1L))
                .thenReturn(new ProfileResponse(1L, "Test user", "elegant", "beige", BigDecimal.valueOf(200)));
        UserBenefitsClient benefitsClient = org.mockito.Mockito.mock(UserBenefitsClient.class);
        when(benefitsClient.getBenefits("profile-1")).thenReturn(new UserBenefitsResponse(
                "profile-1", 80, List.of("Creative Stylist"), List.of("CREATIVE_STUDIO"),
                "Membre Glow", 0, null));
        PlannerService securedPlanner = new PlannerService(
                profileClient, catalogClient, recommendationClient, partnerStoreClient,
                planRepository, new ObjectMapper().findAndRegisterModules(), benefitsClient, 3);

        assertThrows(ResponseStatusException.class, () -> securedPlanner.generate(new GeneratePlanRequest(
                1L, Occasion.WEDDING, BigDecimal.valueOf(100), null, null, null, false, null,
                "BEIGE_SIGNATURE")));
        org.mockito.Mockito.verifyNoInteractions(catalogClient);
    }

    @Test
    void generateUsesRankedCatalogProductsAndPersistsResponse() {
        when(profileClient.getProfile(1L))
                .thenReturn(new ProfileResponse(1L, "Test user", "elegant", "beige", BigDecimal.valueOf(200)));
        CatalogProduct hijab = product(10L, "Hijab", "HIJAB", "20.00");
        CatalogProduct clothing = product(11L, "Abaya", "CLOTHING", "50.00");
        when(catalogClient.findCandidates(null, BigDecimal.valueOf(100)))
                .thenReturn(List.of(hijab, clothing));
        when(recommendationClient.rank("elegant", List.of("beige"), Occasion.WEDDING, BigDecimal.valueOf(100)))
                .thenReturn(List.of(
                        recommendation("11", "Abaya", "clothing", 1, 0.9),
                        recommendation("10", "Hijab", "hijab", 2, 0.8)));
        when(partnerStoreClient.checkAvailability(11L))
                .thenReturn(available());
        when(partnerStoreClient.checkAvailability(10L))
                .thenReturn(available());
        when(planRepository.save(any(GeneratedPlan.class))).thenAnswer(invocation -> {
            GeneratedPlan plan = invocation.getArgument(0);
            ReflectionTestUtils.setField(plan, "id", 42L);
            return plan;
        });

        var response = plannerService.generate(new GeneratePlanRequest(
                1L, Occasion.WEDDING, BigDecimal.valueOf(100),
                null, null, null, false, null));

        assertEquals(42L, response.id());
        assertEquals(PlanStatus.COMPLETE, response.status());
        assertEquals(List.of(11L, 10L), response.looks().get(0).items().stream()
                .map(item -> item.productId()).toList());
        assertEquals(new BigDecimal("70.00"), response.looks().get(0).totalPrice());
        verify(planRepository, org.mockito.Mockito.times(2)).save(any(GeneratedPlan.class));
    }

    @Test
    void selectsCompleteLookClosestToBudgetEvenWhenItExceedsBudget() {
        when(profileClient.getProfile(1L))
                .thenReturn(new ProfileResponse(1L, "Test user", "elegant", "beige", BigDecimal.valueOf(200)));

        CatalogProduct hijab = product(20L, "Hijab", "HIJAB", "90.00");
        CatalogProduct top = product(21L, "Top", "TOP", "65.00");
        CatalogProduct bottom = product(22L, "Bottom", "BOTTOM", "65.00");

        when(catalogClient.findCandidates(null, BigDecimal.valueOf(200)))
                .thenReturn(List.of(hijab, top, bottom));

        when(recommendationClient.rank("elegant", List.of("beige"), Occasion.WEDDING, BigDecimal.valueOf(200)))
                .thenReturn(List.of(
                        recommendation("20", "Hijab", "HIJAB", 1, 0.9),
                        recommendation("21", "Top", "TOP", 2, 0.8),
                        recommendation("22", "Bottom", "BOTTOM", 3, 0.7)));

        when(partnerStoreClient.checkAvailability(20L)).thenReturn(available());
        when(partnerStoreClient.checkAvailability(21L)).thenReturn(available());
        when(partnerStoreClient.checkAvailability(22L)).thenReturn(available());

        when(planRepository.save(any(GeneratedPlan.class))).thenAnswer(invocation -> {
            GeneratedPlan plan = invocation.getArgument(0);
            ReflectionTestUtils.setField(plan, "id", 44L);
            return plan;
        });

        var response = plannerService.generate(new GeneratePlanRequest(
                1L, Occasion.WEDDING, BigDecimal.valueOf(200),
                null, null, null, false, null));

        assertEquals(new BigDecimal("220.00"), response.looks().get(0).totalPrice());
        org.junit.jupiter.api.Assertions.assertFalse(response.looks().get(0).withinBudget());
        assertEquals(List.of(20L, 21L, 22L), response.looks().get(0).items().stream()
                .map(item -> item.productId()).toList());
    }

    @Test
    void generateFallsBackToCatalogWhenRecommendationIsUnavailable() {
        when(profileClient.getProfile(1L))
                .thenReturn(new ProfileResponse(1L, "Test user", "elegant", "beige", BigDecimal.valueOf(200)));
        when(catalogClient.findCandidates(null, BigDecimal.valueOf(100)))
                .thenReturn(List.of(product(10L, "Hijab", "HIJAB", "20.00")));
        when(recommendationClient.rank("elegant", List.of("beige"), Occasion.WEDDING, BigDecimal.valueOf(100)))
                .thenThrow(new UpstreamExceptions.Unavailable("Recommendation", new RuntimeException("offline")));
        when(partnerStoreClient.checkAvailability(10L)).thenReturn(available());
        when(planRepository.save(any(GeneratedPlan.class))).thenAnswer(invocation -> {
            GeneratedPlan plan = invocation.getArgument(0);
            ReflectionTestUtils.setField(plan, "id", 43L);
            return plan;
        });

        var response = plannerService.generate(new GeneratePlanRequest(
                1L, Occasion.WEDDING, BigDecimal.valueOf(100),
                null, null, null, false, null));

        assertEquals(PlanStatus.PARTIAL, response.status());
        assertEquals("Hijab", response.looks().get(0).items().get(0).name());
        assertEquals(1, response.warnings().size());
    }

    private CatalogProduct product(Long id, String name, String category, String price) {
        return new CatalogProduct(id, name, null, category, null, new BigDecimal(price), "TND", null);
    }

    private Recommendation recommendation(String id, String name, String category, int rank, double score) {
        return Recommendation.newBuilder()
                .setProductId(id)
                .setName(name)
                .setCategory(category)
                .setPrice(20)
                .setRank(rank)
                .setScore(score)
                .build();
    }

    private PartnerAvailability available() {
        return new PartnerAvailability(
                new Availability(AvailabilityStatus.AVAILABLE, 5, Instant.now()), null);
    }
}
