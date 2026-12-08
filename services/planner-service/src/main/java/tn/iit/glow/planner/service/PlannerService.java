package tn.iit.glow.planner.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tn.iit.glow.planner.api.GeneratePlanRequest;
import tn.iit.glow.planner.api.PlanResponse;
import tn.iit.glow.planner.api.PlanResponse.Availability;
import tn.iit.glow.planner.api.PlanResponse.Look;
import tn.iit.glow.planner.api.PlanResponse.LookItem;
import tn.iit.glow.planner.api.PlanResponse.Routine;
import tn.iit.glow.planner.api.PlanResponse.RoutineStep;
import tn.iit.glow.planner.api.PlanTypes.AvailabilityStatus;
import tn.iit.glow.planner.api.PlanTypes.Occasion;
import tn.iit.glow.planner.api.PlanTypes.PlanStatus;
import tn.iit.glow.planner.api.PlanTypes.ProductCategory;
import tn.iit.glow.planner.api.PlanTypes.RoutineType;
import tn.iit.glow.planner.client.CatalogClient;
import tn.iit.glow.planner.client.CatalogProduct;
import tn.iit.glow.planner.client.benefits.UserBenefitsClient;
import tn.iit.glow.planner.client.benefits.UserBenefitsResponse;
import tn.iit.glow.planner.client.ProfileClient;
import tn.iit.glow.planner.client.ProfileResponse;
import tn.iit.glow.planner.client.RecommendationClient;
import tn.iit.glow.planner.client.UpstreamExceptions.NoCandidateProducts;
import tn.iit.glow.planner.client.UpstreamExceptions.Timeout;
import tn.iit.glow.planner.client.UpstreamExceptions.Unavailable;
import tn.iit.glow.planner.client.partner.PartnerAvailability;
import tn.iit.glow.planner.client.partner.PartnerStoreClient;
import tn.iit.glow.planner.persistence.GeneratedPlan;
import tn.iit.glow.planner.persistence.GeneratedPlanRepository;
import tn.iit.glow.planner.persistence.PlanNotFoundException;
import tn.iit.glow.recommendation.grpc.Recommendation;

@Service
public class PlannerService {
    private final ProfileClient profileClient;
    private final CatalogClient catalogClient;
    private final RecommendationClient recommendationClient;
    private final PartnerStoreClient partnerStoreClient;
    private final GeneratedPlanRepository planRepository;
    private final ObjectMapper objectMapper;
    private final UserBenefitsClient userBenefitsClient;
    private final int maxLookItems;
    /** Dernière tenue par profil : permet de favoriser d'autres pièces au prochain clic. */
    private final Map<Long, Set<Long>> lastGeneratedProductIds = new ConcurrentHashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public PlannerService(
            ProfileClient profileClient,
            CatalogClient catalogClient,
            RecommendationClient recommendationClient,
            PartnerStoreClient partnerStoreClient,
            GeneratedPlanRepository planRepository,
            ObjectMapper objectMapper,
            UserBenefitsClient userBenefitsClient,
            @Value("${planner.generation.max-look-items:5}") int maxLookItems) {
        this.profileClient = profileClient;
        this.catalogClient = catalogClient;
        this.recommendationClient = recommendationClient;
        this.partnerStoreClient = partnerStoreClient;
        this.planRepository = planRepository;
        this.objectMapper = objectMapper;
        this.userBenefitsClient = userBenefitsClient;
        this.maxLookItems = maxLookItems;
    }

    /** Compatibility constructor used by existing unit tests and isolated Planner consumers. */
    public PlannerService(
            ProfileClient profileClient,
            CatalogClient catalogClient,
            RecommendationClient recommendationClient,
            PartnerStoreClient partnerStoreClient,
            GeneratedPlanRepository planRepository,
            ObjectMapper objectMapper,
            int maxLookItems) {
        this(profileClient, catalogClient, recommendationClient, partnerStoreClient,
                planRepository, objectMapper, null, maxLookItems);
    }

    @Transactional
    public PlanResponse generate(GeneratePlanRequest request) {
        ProfileResponse profile = profileClient.getProfile(request.profileId());
        List<String> colors = new ArrayList<>(resolveColors(request.preferredColors(), profile.favoriteColors()));
        String style = request.style() == null || request.style().isBlank()
                ? profile.stylePreference()
                : request.style().trim();
        List<String> warnings = new ArrayList<>();
        applyExclusiveMode(request, profile, colors, warnings);
        if (request.exclusiveMode() != null && !request.exclusiveMode().isBlank()) {
            style = switch (request.exclusiveMode().trim().toUpperCase(Locale.ROOT)) {
                case "BEIGE_SIGNATURE" -> "Signature beige · Élégance";
                case "CREATIVE_PASTEL" -> "Creative Stylist · Pastel layering";
                case "CREATIVE_CONTRAST" -> "Creative Stylist · Contrastes";
                case "CREATIVE_MIX" -> "Creative Stylist · Mix & Match";
                default -> style;
            };
        }

        List<CatalogProduct> products = catalogClient.findCandidates(request.categories(), request.budget());
        Map<Long, CatalogProduct> productsById = new HashMap<>();
        for (CatalogProduct product : products) {
            if (product.id() != null && product.price() != null && product.category() != null) {
                productsById.put(product.id(), product);
            }
        }
        if (productsById.isEmpty()) {
            throw new NoCandidateProducts();
        }

        PlanStatus status = PlanStatus.COMPLETE;
        List<Recommendation> recommendations;
        try {
            recommendations = recommendationClient.rank(style, colors, request.occasion(), request.budget());
        } catch (Unavailable | Timeout exception) {
            recommendations = List.of();
            warnings.add("Recommendation service unavailable; catalog ordering was used");
            status = PlanStatus.PARTIAL;
        }

        if (recommendations.isEmpty() && status == PlanStatus.COMPLETE) {
            warnings.add("Recommendation returned no products; catalog ordering was used");
            status = PlanStatus.PARTIAL;
        }

        List<Candidate> candidates = orderCandidates(productsById, recommendations);
        if (!candidates.isEmpty()) {
            candidates = completeWithCatalog(candidates, productsById.values());
        }
        if (candidates.isEmpty()) {
            candidates = catalogFallback(productsById.values());
            if (!recommendations.isEmpty()) {
                warnings.add("Recommendation results did not match catalog products; catalog ordering was used");
                status = PlanStatus.PARTIAL;
            }
        }

        Set<Long> previouslyUsed = lastGeneratedProductIds.getOrDefault(request.profileId(), Set.of());
        List<Candidate> selected = selectLookItems(
                candidates, request.budget(), request.occasion(), previouslyUsed);
        if (selected.isEmpty()) {
            throw new NoCandidateProducts();
        }
        lastGeneratedProductIds.put(request.profileId(), selected.stream()
                .map(candidate -> candidate.product().id())
                .collect(java.util.stream.Collectors.toUnmodifiableSet()));

        List<LookItem> items = new ArrayList<>();
        BigDecimal totalPrice = BigDecimal.ZERO;
        for (Candidate candidate : selected) {
            PartnerAvailability result = partnerStoreClient.checkAvailability(candidate.product().id());
            Availability availability = result.availability();
            if (availability.status() != AvailabilityStatus.AVAILABLE) {
                status = PlanStatus.PARTIAL;
            }
            if (result.warning() != null) {
                warnings.add(result.warning());
            }
            CatalogProduct product = candidate.product();
            items.add(new LookItem(
                    product.id(),
                    product.name(),
                    category(product.category()),
                    product.brand(),
                    product.price(),
                    product.imageUrl(),
                    candidate.rank(),
                    candidate.score(),
                    candidate.alternative(),
                    candidate.replacesProductId(),
                    availability));
            totalPrice = totalPrice.add(product.price());
        }

        List<Routine> routines = buildRoutines(request, items);
        Look look = new Look(
                null,
                buildTitle(request, style),
                "Personalized for " + profile.fullName(),
                totalPrice,
                totalPrice.compareTo(request.budget()) <= 0,
                items);
        PlanResponse draft = new PlanResponse(
                null,
                request.profileId(),
                request.occasion(),
                request.budget(),
                status,
                Instant.now(),
                List.of(look),
                routines,
                warnings.stream().distinct().toList());
        GeneratedPlan saved = planRepository.save(new GeneratedPlan("{}"));
        PlanResponse response = draft.withId(saved.getId());
        saved.setResponseJson(writeJson(response));
        planRepository.save(saved);
        return response;
    }

    private void applyExclusiveMode(
            GeneratePlanRequest request, ProfileResponse profile, List<String> colors, List<String> warnings) {
        String requestedMode = request.exclusiveMode();
        if (requestedMode == null || requestedMode.isBlank()) return;
        if (userBenefitsClient == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "La vérification des badges n'est pas configurée.");
        }
        String mode = requestedMode.trim().toUpperCase(Locale.ROOT);
        UserBenefitsResponse benefits = userBenefitsClient.getBenefits("profile-" + profile.id());
        List<String> privileges = benefits.privileges() == null ? List.of() : benefits.privileges();
        switch (mode) {
            case "BEIGE_SIGNATURE" -> {
                if (!privileges.contains("BEIGE_SIGNATURE_THEME")) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                            "Le thème Signature beige est réservé au badge Icône beige.");
                }
                colors.clear();
                colors.addAll(List.of("Beige", "Neutres"));
                warnings.add("Avantage activé : thème exclusif Signature beige.");
            }
            case "CREATIVE_PASTEL", "CREATIVE_CONTRAST", "CREATIVE_MIX" -> {
                if (!privileges.contains("CREATIVE_STUDIO")) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                            "Le Studio créatif est réservé au badge Styliste créative.");
                }
                colors.clear();
                switch (mode) {
                    case "CREATIVE_PASTEL" -> {
                        colors.add("Pastels");
                        warnings.add("Avantage activé : modèle exclusif Pastel layering.");
                    }
                    case "CREATIVE_CONTRAST" -> {
                        colors.add("Contrastes");
                        warnings.add("Avantage activé : modèle exclusif Contrastes.");
                    }
                    default -> {
                        colors.addAll(List.of("Neutres", "Pastels", "Contrastes"));
                        warnings.add("Avantage activé : modèle exclusif Mix & Match.");
                    }
                }
            }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Mode exclusif inconnu : " + requestedMode);
        }
    }

    @Transactional(readOnly = true)
    public PlanResponse getById(Long id) {
        GeneratedPlan stored = planRepository.findById(id).orElseThrow(() -> new PlanNotFoundException(id));
        try {
            return objectMapper.readValue(stored.getResponseJson(), PlanResponse.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Stored plan " + id + " contains invalid JSON", exception);
        }
    }

    private List<Candidate> orderCandidates(
            Map<Long, CatalogProduct> productsById, List<Recommendation> recommendations) {
        List<Candidate> candidates = new ArrayList<>();
        Set<Long> included = new HashSet<>();
        for (Recommendation recommendation : recommendations) {
            long productId;
            try {
                productId = Long.parseLong(recommendation.getProductId());
            } catch (NumberFormatException exception) {
                continue;
            }
            CatalogProduct product = productsById.get(productId);
            if (product == null || !included.add(productId)) {
                continue;
            }
            candidates.add(new Candidate(
                    product,
                    recommendation.getRank() > 0 ? recommendation.getRank() : candidates.size() + 1,
                    recommendation.getScore(),
                    recommendation.getIsAlternative(),
                    null));
        }
        return candidates;
    }

    /**
     * Le Recommendation Service peut ne classer qu'une partie du catalogue : les produits restants
     * sont ajoutes apres les produits recommandes, pour que chaque piece de la tenue puisse etre trouvee.
     */
    private List<Candidate> completeWithCatalog(List<Candidate> ranked, Iterable<CatalogProduct> products) {
        Set<Long> included = new HashSet<>();
        ranked.forEach(candidate -> included.add(candidate.product().id()));
        List<Candidate> completed = new ArrayList<>(ranked);
        int rank = ranked.stream().mapToInt(Candidate::rank).max().orElse(0);
        for (Candidate candidate : catalogFallback(products)) {
            if (included.add(candidate.product().id())) {
                completed.add(new Candidate(candidate.product(), ++rank, null, false, null));
            }
        }
        return completed;
    }

    private List<Candidate> catalogFallback(Iterable<CatalogProduct> products) {
        List<CatalogProduct> sorted = new ArrayList<>();
        products.forEach(sorted::add);
        sorted.sort(Comparator.comparing(CatalogProduct::price).thenComparing(CatalogProduct::name));
        List<Candidate> candidates = new ArrayList<>();
        for (CatalogProduct product : sorted) {
            candidates.add(new Candidate(product, candidates.size() + 1, null, false, null));
        }
        return candidates;
    }

    /**
     * Compose une tenue complete et coherente :
     * hijab + haut + bas, ou hijab + piece complete (robe / abaya), puis un sac,
     * et enfin une touche beaute si le budget le permet (une piece par categorie).
     * Les produits sont parcourus selon l'affinite avec l'occasion puis le classement
     * du Recommendation Service ; le budget des pieces obligatoires restantes est reserve.
     */

    private List<Candidate> selectLookItems(
            List<Candidate> candidates, BigDecimal budget, Occasion occasion, Set<Long> previouslyUsed) {

        List<Candidate> ordered = candidates.stream()
                .filter(candidate -> slotOf(candidate) != null)
                .sorted(Comparator.comparing(Candidate::alternative)
                        .thenComparing(candidate -> previouslyUsed.contains(candidate.product().id()))
                        .thenComparing(Comparator.comparingInt((Candidate candidate) ->
                                OccasionStyleRules.affinity(occasion, candidate.product())).reversed())
                        .thenComparingInt(Candidate::rank))
                .toList();

        List<Candidate> best = List.of();

        // Comparer toutes les tenues complètes : hijab + haut + bas,
        // ou hijab + robe/abaya.
        for (List<String> requiredSlots : List.of(SEPARATES_OUTFIT, ONE_PIECE_OUTFIT)) {
            List<Candidate> candidate = findBestCompleteLook(
                    ordered, requiredSlots, budget, previouslyUsed);

            if (isBetterSelection(candidate, best, budget, previouslyUsed)) {
                best = candidate;
            }
        }

        if (!best.isEmpty()) {
            return best;
        }

        // Repli historique si aucune tenue complète n'est possible.
        Candidate firstGarment = ordered.stream()
                .filter(candidate -> GARMENT_SLOTS.contains(slotOf(candidate)))
                .findFirst()
                .orElse(null);

        boolean onePieceFirst = firstGarment != null && ONE_PIECE.equals(slotOf(firstGarment));

        List<List<String>> outfits = onePieceFirst
                ? List.of(ONE_PIECE_OUTFIT, SEPARATES_OUTFIT)
                : List.of(SEPARATES_OUTFIT, ONE_PIECE_OUTFIT);

        List<Candidate> partialBest = List.of();
        int bestRequired = -1;

        for (List<String> requiredSlots : outfits) {
            List<Candidate> look = composeLook(ordered, budget, requiredSlots);
            int filledRequired = (int) look.stream()
                    .filter(item -> requiredSlots.contains(slotOf(item)))
                    .count();

            if (filledRequired > bestRequired) {
                partialBest = look;
                bestRequired = filledRequired;
            }
        }

        return partialBest;
    }

    private List<Candidate> findBestCompleteLook(
            List<Candidate> ordered,
            List<String> requiredSlots,
            BigDecimal budget,
            Set<Long> previouslyUsed) {

        if (requiredSlots.size() > maxLookItems) {
            return List.of();
        }

        List<List<Candidate>> choices = new ArrayList<>();

        for (String slot : requiredSlots) {
            List<Candidate> slotCandidates = ordered.stream()
                    .filter(candidate -> slot.equals(slotOf(candidate)))
                    .toList();

            if (slotCandidates.isEmpty()) {
                return List.of();
            }

            choices.add(slotCandidates);
        }

        return searchCompleteCombinations(
                ordered, choices, 0, new ArrayList<>(), List.of(), budget, previouslyUsed);
    }

    private List<Candidate> searchCompleteCombinations(
            List<Candidate> ordered,
            List<List<Candidate>> choices,
            int index,
            List<Candidate> selected,
            List<Candidate> bestSoFar,
            BigDecimal budget,
            Set<Long> previouslyUsed) {

        if (index == choices.size()) {
            List<Candidate> completed = addBestOptionalItems(ordered, selected, budget);

            return isBetterSelection(completed, bestSoFar, budget, previouslyUsed)
                    ? List.copyOf(completed)
                    : bestSoFar;
        }

        List<Candidate> best = bestSoFar;

        for (Candidate candidate : choices.get(index)) {
            selected.add(candidate);

            best = searchCompleteCombinations(
                    ordered, choices, index + 1, selected, best, budget, previouslyUsed);

            selected.remove(selected.size() - 1);
        }

        return best;
    }

    private List<Candidate> addBestOptionalItems(
            List<Candidate> ordered, List<Candidate> requiredItems, BigDecimal budget) {

        List<Candidate> selected = new ArrayList<>(requiredItems);
        Set<String> filled = new HashSet<>();

        for (Candidate candidate : selected) {
            filled.add(slotOf(candidate));
        }

        BigDecimal total = lookTotal(selected);

        // Ajouter un complément uniquement s'il rapproche le total du budget.
        for (String slot : OPTIONAL_SLOTS) {
            if (selected.size() >= maxLookItems || filled.contains(slot)) {
                break;
            }

            Candidate bestAddition = null;
            BigDecimal bestGap = total.subtract(budget).abs();

            for (Candidate candidate : ordered) {
                if (!slot.equals(slotOf(candidate))) {
                    continue;
                }

                BigDecimal proposedTotal = total.add(candidate.product().price());
                BigDecimal proposedGap = proposedTotal.subtract(budget).abs();

                if (proposedGap.compareTo(bestGap) < 0) {
                    bestAddition = candidate;
                    bestGap = proposedGap;
                }
            }

            if (bestAddition != null) {
                selected.add(bestAddition);
                filled.add(slot);
                total = total.add(bestAddition.product().price());
            }
        }

        // Conserver l'ordre de priorité des recommandations dans la réponse API.
        selected.sort(Comparator.comparingInt(candidate -> ordered.indexOf(candidate)));
        return selected;
    }

    private BigDecimal lookTotal(List<Candidate> look) {
        return look.stream()
                .map(candidate -> candidate.product().price())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean isBetterSelection(
            List<Candidate> candidate,
            List<Candidate> current,
            BigDecimal budget,
            Set<Long> previouslyUsed) {

        if (candidate.isEmpty()) return false;
        if (current.isEmpty()) return true;

        BigDecimal candidateTotal = lookTotal(candidate);
        BigDecimal currentTotal = lookTotal(current);

        int gapComparison = candidateTotal.subtract(budget).abs()
                .compareTo(currentTotal.subtract(budget).abs());

        if (gapComparison != 0) {
            return gapComparison < 0;
        }

        // En cas d'égalité, préférer le prix inférieur au budget.
        boolean candidateOver = candidateTotal.compareTo(budget) > 0;
        boolean currentOver = currentTotal.compareTo(budget) > 0;

        if (candidateOver != currentOver) {
            return !candidateOver;
        }

        long candidateReused = candidate.stream()
                .filter(item -> previouslyUsed.contains(item.product().id()))
                .count();

        long currentReused = current.stream()
                .filter(item -> previouslyUsed.contains(item.product().id()))
                .count();

        if (candidateReused != currentReused) {
            return candidateReused < currentReused;
        }

        long candidateRank = candidate.stream().mapToLong(Candidate::rank).sum();
        long currentRank = current.stream().mapToLong(Candidate::rank).sum();

        return candidateRank < currentRank;
    }

    private List<Candidate> composeLook(List<Candidate> ordered, BigDecimal budget, List<String> requiredSlots) {
        List<Candidate> selected = new ArrayList<>();
        Set<String> filled = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;

        // 1) Pieces obligatoires, en gardant de quoi payer les pieces obligatoires encore manquantes.
        for (Candidate candidate : ordered) {
            if (selected.size() >= maxLookItems) {
                break;
            }
            String slot = slotOf(candidate);
            if (!requiredSlots.contains(slot) || filled.contains(slot)) {
                continue;
            }
            BigDecimal reserve = cheapestMissing(ordered, requiredSlots, filled, slot);
            if (total.add(candidate.product().price()).add(reserve).compareTo(budget) > 0) {
                continue;
            }
            selected.add(candidate);
            filled.add(slot);
            total = total.add(candidate.product().price());
        }

        // 2) Complements : le sac, puis une piece beaute ou un accessoire si le budget le permet.
        for (String slot : OPTIONAL_SLOTS) {
            if (selected.size() >= maxLookItems) {
                break;
            }
            for (Candidate candidate : ordered) {
                if (!slot.equals(slotOf(candidate)) || filled.contains(slot)
                        || total.add(candidate.product().price()).compareTo(budget) > 0) {
                    continue;
                }
                selected.add(candidate);
                filled.add(slot);
                total = total.add(candidate.product().price());
                break;
            }
        }
        return selected;
    }

    /** Prix minimal necessaire pour completer les autres pieces obligatoires encore vides. */
    private BigDecimal cheapestMissing(
            List<Candidate> ordered, List<String> requiredSlots, Set<String> filled, String currentSlot) {
        BigDecimal reserve = BigDecimal.ZERO;
        for (String slot : requiredSlots) {
            if (slot.equals(currentSlot) || filled.contains(slot)) {
                continue;
            }
            reserve = reserve.add(ordered.stream()
                    .filter(candidate -> slot.equals(slotOf(candidate)))
                    .map(candidate -> candidate.product().price())
                    .min(Comparator.naturalOrder())
                    .orElse(BigDecimal.ZERO));
        }
        return reserve;
    }

    /** Emplacement d'une piece dans la tenue ; null si la categorie est inconnue. */
    private String slotOf(Candidate candidate) {
        ProductCategory category = category(candidate.product().category());
        if (category == null) {
            return null;
        }
        return switch (category) {
            case HIJAB -> "HIJAB";
            case TOP -> "TOP";
            case BOTTOM -> "BOTTOM";
            case DRESS, CLOTHING -> ONE_PIECE;
            case BAG -> "BAG";
            case MAKEUP -> "MAKEUP";
            case SKINCARE -> "SKINCARE";
            case ACCESSORY -> "ACCESSORY";
        };
    }

    private static final String ONE_PIECE = "ONE_PIECE";
    private static final Set<String> GARMENT_SLOTS = Set.of("TOP", "BOTTOM", ONE_PIECE);
    private static final List<String> SEPARATES_OUTFIT = List.of("HIJAB", "TOP", "BOTTOM");
    private static final List<String> ONE_PIECE_OUTFIT = List.of("HIJAB", ONE_PIECE);
    private static final List<String> OPTIONAL_SLOTS = List.of("BAG", "MAKEUP", "SKINCARE", "ACCESSORY");

    private List<Routine> buildRoutines(GeneratePlanRequest request, List<LookItem> items) {
        if (Boolean.FALSE.equals(request.includeRoutine())) {
            return List.of();
        }
        List<RoutineType> types = request.routineTypes() == null || request.routineTypes().isEmpty()
                ? List.of(RoutineType.SKINCARE, RoutineType.MAKEUP)
                : request.routineTypes().stream().distinct().toList();
        List<Routine> routines = new ArrayList<>();
        for (RoutineType type : types) {
            ProductCategory category = type == RoutineType.MAKEUP
                    ? ProductCategory.MAKEUP
                    : ProductCategory.SKINCARE;
            LookItem product = items.stream().filter(item -> item.category() == category).findFirst().orElse(null);
            String productName = product == null ? null : product.name();
            Long productId = product == null ? null : product.productId();
            List<String> actions = type == RoutineType.MAKEUP
                    ? List.of("Prepare the skin", "Apply makeup", "Finish the look")
                    : List.of("Cleanse the skin", "Apply treatment", "Moisturize", "Apply sun protection");
            List<RoutineStep> steps = new ArrayList<>();
            for (int index = 0; index < actions.size(); index++) {
                steps.add(new RoutineStep(index + 1, actions.get(index), productId, productName));
            }
            routines.add(new Routine((long) routines.size() + 1, type,
                    type == RoutineType.MAKEUP ? "Makeup routine" : "Skincare routine", steps));
        }
        return routines;
    }

    private List<String> resolveColors(List<String> overrides, String profileColors) {
        if (overrides != null) {
            return overrides.stream().filter(color -> color != null && !color.isBlank())
                    .map(String::trim).toList();
        }
        if (profileColors == null || profileColors.isBlank()) {
            return List.of();
        }
        return List.of(profileColors.split("\\s*[,;]\\s*")).stream()
                .filter(color -> !color.isBlank()).toList();
    }

    private ProductCategory category(String value) {
        if (value == null) {
            return null;
        }
        try {
            return ProductCategory.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private String buildTitle(GeneratePlanRequest request, String style) {
        String occasion = request.occasion().name().toLowerCase(Locale.ROOT);
        return style == null || style.isBlank()
                ? "Look for " + occasion
                : "Look " + occasion + " " + style.trim();
    }

    private String writeJson(PlanResponse response) {
        try {
            return objectMapper.writeValueAsString(response);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Generated plan could not be serialized", exception);
        }
    }

    private record Candidate(
            CatalogProduct product, int rank, Double score, boolean alternative, Long replacesProductId) {}
}
