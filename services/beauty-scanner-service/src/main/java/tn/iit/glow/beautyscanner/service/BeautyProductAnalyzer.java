package tn.iit.glow.beautyscanner.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import tn.iit.glow.beautyscanner.client.OpenBeautyFactsClient;
import tn.iit.glow.beautyscanner.client.OpenBeautyFactsClient.BeautyProduct;
import tn.iit.glow.beautyscanner.client.OpenBeautyFactsClient.OpenBeautyFactsUnavailableException;

import tn.iit.glow.beautyscanner.grpc.AnalyzeProductRequest;
import tn.iit.glow.beautyscanner.grpc.IngredientAnalysis;
import tn.iit.glow.beautyscanner.grpc.ProductAnalysisResponse;

/** Analyse pédagogique par règles locales, sans avis toxicologique. */
@Service
public class BeautyProductAnalyzer {

    private static final String DISCLAIMER =
            "Score heuristique de démonstration, non médical et non réglementaire. "
            + "Il ne certifie pas qu'un produit est sûr ou dangereux. "
            + "La concentration, la formule, l'usage et les sensibilités individuelles comptent.";

    private static final Map<String, DemoProduct> DEMO_BARCODES = Map.of(
            "3700000000017",
            new DemoProduct("Glow Demo Hydrating Serum",
                    List.of("Aqua", "Glycerin", "Niacinamide", "Panthenol", "Phenoxyethanol")),

            "3700000000024",
            new DemoProduct("Glow Demo Exfoliating Serum",
                    List.of("Aqua", "Glycerin", "Salicylic Acid", "Panthenol", "Parfum"))
    );

    private final OpenBeautyFactsClient openBeautyFactsClient;

    @Autowired
    public BeautyProductAnalyzer(OpenBeautyFactsClient openBeautyFactsClient) {
        this.openBeautyFactsClient = openBeautyFactsClient;
    }

    // Constructeur sans dépendance pour conserver la compatibilité de tests unitaires éventuels.
    public BeautyProductAnalyzer() {
        this.openBeautyFactsClient = null;
    }

    public ProductAnalysisResponse analyze(AnalyzeProductRequest request) {

        List<String> ingredients =
                normalizeIngredients(request.getIngredientsList());

        String barcode = request.getBarcode().trim();
        String name = request.getProductName().trim();

        String brand = "";
        String category = "";
        String imageUrl = "";
        String source = "USER_PROVIDED_INGREDIENTS";

        if (ingredients.isEmpty() && !barcode.isBlank()) {

            if (!barcode.matches("\\d{8,14}")) {
                throw new IllegalArgumentException(
                        "Le code-barres doit contenir entre 8 et 14 chiffres.");
            }

            ResolvedProduct product = resolveProduct(barcode);

            ingredients = product.ingredients();

            if (name.isBlank()) {
                name = product.name();
            }

            brand = product.brand();
            category = product.category();
            imageUrl = product.imageUrl();
            source = product.source();
        }

        if (ingredients.isEmpty()) {
            throw new IllegalArgumentException(
                    "Fournis un code-barres ou au moins un ingrédient.");
        }

        if (name.isBlank()) {
            name = "Produit sans nom";
        }

        List<IngredientAnalysis> results = new ArrayList<>();
        double total = 0;

        for (String ingredient : ingredients) {
            IngredientAnalysis result =
                    analyzeIngredient(ingredient, request.getSkinType());

            results.add(result);
            total += result.getScreeningScore();
        }

        double average =
                Math.round((total / results.size()) * 10.0) / 10.0;

        long reviewCount = results.stream()
                .filter(r -> r.getAssessment().equals("REVIEW"))
                .count();

        String overall = reviewCount == 0
                ? "NO_RULE_FLAG_DETECTED"
                : "SOME_INGREDIENTS_NEED_REVIEW";

        return ProductAnalysisResponse.newBuilder()
                .setBarcode(barcode)
                .setProductName(name)
                .setSource(source)
                .setBrand(brand)
                .setCategory(category)
                .setImageUrl(imageUrl)
                .setAverageScreeningScore(average)
                .setOverallAssessment(overall)
                .addAllIngredients(results)
                .setDisclaimer(DISCLAIMER)
                .build();
    }

    private ResolvedProduct resolveProduct(String barcode) {

        if (openBeautyFactsClient != null) {
            try {
                Optional<BeautyProduct> result =
                        openBeautyFactsClient.findByBarcode(barcode);

                if (result.isPresent()) {
                    BeautyProduct product = result.get();

                    if (!product.ingredients().isEmpty()) {
                        return new ResolvedProduct(
                                product.productName(),
                                product.brand(),
                                product.category(),
                                product.imageUrl(),
                                product.ingredients(),
                                "OPEN_BEAUTY_FACTS"
                        );
                    }
                }

            } catch (OpenBeautyFactsUnavailableException ex) {

                // Si l'API est indisponible, on essaie le catalogue local.
                DemoProduct demo = DEMO_BARCODES.get(barcode);

                if (demo != null) {
                    return new ResolvedProduct(
                            demo.name(), "", "", "",
                            demo.ingredients(), "DEMO_BARCODE_CATALOG"
                    );
                }

                throw ex;
            }
        }

        // Conservation des deux produits historiques de démonstration.
        DemoProduct demo = DEMO_BARCODES.get(barcode);

        if (demo != null) {
            return new ResolvedProduct(
                    demo.name(), "", "", "",
                    demo.ingredients(), "DEMO_BARCODE_CATALOG"
            );
        }

        throw new ProductNotFoundException(
                "Produit introuvable dans Open Beauty Facts ou sans liste INCI. "
                + "Fournis la liste des ingrédients pour continuer l'analyse."
        );
    }

    private IngredientAnalysis analyzeIngredient(
            String ingredient,
            String skinType) {

        String key = ingredient.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");

        double score = 80;
        String assessment = "NOT_FLAGGED_BY_DEMO_RULES";

        String explanation =
                "Aucune règle locale spécifique ne correspond à cet ingrédient ; "
                + "cela ne constitue pas une validation de sécurité.";

        if (key.contains("methylisothiazolinone")
                || key.contains("methylchloroisothiazolinone")) {

            score = 30;
            assessment = "REVIEW";
            explanation =
                    "Conservateur connu pour son potentiel sensibilisant ; "
                    + "vérifier le contexte réglementaire et la formule.";

        } else if (key.equals("parfum")
                || key.equals("fragrance")
                || key.contains("essentialoil")) {

            score = 55;
            assessment = "REVIEW";
            explanation =
                    "Parfum ou huile essentielle : peut être mal toléré "
                    + "par certaines peaux sensibles.";

        } else if (key.equals("alcoholdenat")) {

            score = 60;
            assessment = "REVIEW";
            explanation =
                    "Peut contribuer à la sécheresse ou à l'irritation "
                    + "selon la concentration et la formule.";

        } else if (key.contains("glycerin")
                || key.contains("panthenol")
                || key.contains("hyaluronicacid")
                || key.contains("niacinamide")
                || key.contains("aqua")
                || key.contains("water")) {

            score = 95;
            explanation =
                    "Ingrédient courant dans les formules cosmétiques ; "
                    + "la tolérance dépend toujours de la formule complète.";
        }

        if (skinType.toLowerCase(Locale.ROOT).contains("sensitive")
                && assessment.equals("REVIEW")) {

            explanation +=
                    " Le profil indiqué comme peau sensible justifie "
                    + "une vigilance supplémentaire.";
        }

        return IngredientAnalysis.newBuilder()
                .setIngredient(ingredient)
                .setScreeningScore(score)
                .setAssessment(assessment)
                .setExplanation(explanation)
                .build();
    }

    private List<String> normalizeIngredients(List<String> input) {

        List<String> result = new ArrayList<>();

        for (String value : input) {
            if (value == null) {
                continue;
            }

            for (String part : value.split(",")) {
                String ingredient = part.trim();

                if (!ingredient.isEmpty()) {
                    result.add(ingredient);
                }
            }
        }

        return result;
    }

    private record DemoProduct(String name, List<String> ingredients) { }

    private record ResolvedProduct(
            String name,
            String brand,
            String category,
            String imageUrl,
            List<String> ingredients,
            String source
    ) { }

    public static class ProductNotFoundException extends RuntimeException {
        public ProductNotFoundException(String message) {
            super(message);
        }
    }
}
