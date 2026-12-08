/**
 * Beauty Scanner : identification des produits (Open Beauty Facts + fiches Glow),
 * validation des codes EAN/UPC et présentation des analyses d'ingrédients.
 * L'analyse elle-même est réalisée par le Beauty Scanner Service (gRPC via le Gateway).
 */
import { images } from "../data";
import type { RemoteIngredientAnalysis } from "../api/beauty";
import type { OpenBeautyProduct } from "../api/openBeautyFacts";

export type BeautyProduct = {
  id: string;
  name: string;
  brand: string;
  category: string;
  barcode: string;
  image: string;
  /** Image locale affichée si l'image distante ne charge pas. */
  fallbackImage: string;
  inci: string[];
  source: string;
  sourceUrl?: string;
};
export type IngredientAnalysis = {
  name: string;
  score: number | null;
  level: "low" | "moderate" | "high" | "unknown";
  role: string;
  concern: string;
  confidence: string;
  sources: { name: string; url: string }[];
};

/** Fiches des soins et du maquillage Glow (codes internes EAN-13 préfixe 200, à usage interne). */
const glowSource = "Fiche produit Glow & Modest";
export const beautyProducts: BeautyProduct[] = [
  {
    id: "glow-serum",
    name: "Sérum hydratant",
    brand: "Glow & Modest",
    category: "Skincare",
    barcode: "2000000000022",
    image: "/images/products/serum-hydratant.jpg",
    fallbackImage: images.serum,
    inci: ["Aqua", "Glycerin", "Sodium Hyaluronate", "Niacinamide", "Panthenol", "Phenoxyethanol", "Parfum"],
    source: glowSource,
  },
  {
    id: "glow-cream",
    name: "Crème hydratante",
    brand: "Glow & Modest",
    category: "Skincare",
    barcode: "2000000000060",
    image: "/images/products/creme-hydratante.jpg",
    fallbackImage: images.cream,
    inci: ["Aqua", "Glycerin", "Caprylic/Capric Triglyceride", "Cetearyl Alcohol", "Panthenol", "Tocopherol"],
    source: glowSource,
  },
  {
    id: "glow-gloss",
    name: "Gloss rose nude",
    brand: "Glow & Modest",
    category: "Makeup",
    barcode: "2000000000039",
    image: "/images/products/gloss-rose-nude.jpg",
    fallbackImage: images.makeup,
    inci: [],
    source: glowSource,
  },
];
export const exampleBarcode = beautyProducts[0].barcode;

export function validateBarcode(value: string): { valid: boolean; message: string } {
  const code = value.replace(/\s/g, "");
  if (!/^(?:\d{8}|\d{12}|\d{13})$/.test(code))
    return { valid: false, message: "Saisis un code EAN/UPC de 8, 12 ou 13 chiffres." };
  const digits = [...code].map(Number);
  const check = digits.pop()!;
  const sum = digits
    .reverse()
    .reduce((total, digit, index) => total + digit * (index % 2 === 0 ? 3 : 1), 0);
  const valid = (10 - (sum % 10)) % 10 === check;
  return {
    valid,
    message: valid ? "Format et clé de contrôle valides." : "La clé de contrôle du code ne correspond pas.",
  };
}
export function findBeautyProduct(code: string): BeautyProduct | undefined {
  return beautyProducts.find((product) => product.barcode === code.replace(/\s/g, ""));
}
export function searchBeautyProducts(query: string): BeautyProduct[] {
  const term = query.trim().toLowerCase();
  if (!term) return beautyProducts;
  return beautyProducts.filter((product) =>
    `${product.name} ${product.brand} ${product.category}`.toLowerCase().includes(term),
  );
}
export function parseInci(text: string): string[] {
  return [
    ...new Set(
      text
        .replace(/\([^)]*\)/g, (group) => group.replace(/,/g, " ")) // virgules internes aux parenthèses
        .replace(/[_*]/g, "")
        .split(/[,;\n•]+/)
        .map((value) => value.replace(/\.$/, "").trim())
        .filter((value) => value.length > 1 && value.length < 80),
    ),
  ].slice(0, 80);
}

/** Convertit une fiche Open Beauty Facts en produit affichable. */
export function fromOpenBeautyFacts(product: OpenBeautyProduct): BeautyProduct {
  const category = /maquillage|make-up|makeup|lipstick|rouge|mascara|gloss|fond de teint/i.test(
    product.categories,
  )
    ? "Makeup"
    : "Skincare";
  const fallback = category === "Makeup" ? images.makeup : images.cream;
  return {
    id: `obf-${product.code}`,
    name: product.name,
    brand: product.brand || "Marque non renseignée",
    category,
    barcode: product.code,
    image: product.image || fallback,
    fallbackImage: fallback,
    inci: parseInci(product.ingredientsText),
    source: "Open Beauty Facts · base collaborative ouverte",
    sourceUrl: product.url,
  };
}

const cosIng = {
  name: "CosIng — base européenne des ingrédients cosmétiques",
  url: "https://single-market-economy.ec.europa.eu/sectors/cosmetics/cosmetic-ingredient-database_en",
};
const sccs = {
  name: "SCCS — avis du comité scientifique pour la sécurité des consommateurs",
  url: "https://health.ec.europa.eu/scientific-committees/scientific-committee-consumer-safety-sccs_en",
};

/** Rôle cosmétique des ingrédients courants (complète l'évaluation renvoyée par le service). */
const roles: Record<string, string> = {
  aqua: "Solvant : sert de base à de nombreuses formules.",
  water: "Solvant : sert de base à de nombreuses formules.",
  glycerin: "Humectant : aide à retenir l’eau à la surface de la peau.",
  "hyaluronic acid": "Humectant : contribue au confort et à l’hydratation de surface.",
  "sodium hyaluronate": "Humectant : forme saline de l’acide hyaluronique, hydratante.",
  niacinamide: "Agent de soin : utilisé dans les formules destinées au confort cutané.",
  panthenol: "Agent de soin et humectant (provitamine B5).",
  tocopherol: "Antioxydant (vitamine E) : protège la formule de l’oxydation.",
  phenoxyethanol: "Conservateur : limite le développement des micro-organismes.",
  fragrance: "Parfum : apporte une odeur au produit.",
  parfum: "Parfum : apporte une odeur au produit.",
  "cetearyl alcohol": "Alcool gras : émollient et agent de texture, non desséchant.",
  "caprylic/capric triglyceride": "Émollient d’origine végétale : apporte douceur et confort.",
  "salicylic acid": "Agent exfoliant (BHA) : aide à désincruster les pores.",
  "alcohol denat.": "Solvant : apporte une sensation de fraîcheur, peut dessécher.",
  "alcohol denat": "Solvant : apporte une sensation de fraîcheur, peut dessécher.",
  methylisothiazolinone: "Conservateur de la famille des isothiazolinones.",
};

function levelOf(score: number): IngredientAnalysis["level"] {
  return score < 30 ? "low" : score < 60 ? "moderate" : "high";
}

/** Traduit la réponse du Beauty Scanner Service (score de dépistage : élevé = rassurant) en score d'attention. */
export function fromRemoteAnalysis(remote: RemoteIngredientAnalysis): IngredientAnalysis {
  const key = remote.ingredient.trim().toLowerCase();
  const role = roles[key];
  const flagged = remote.assessment === "REVIEW";
  const ruleMatched = flagged || remote.screeningScore >= 90;
  if (!ruleMatched) {
    return {
      name: remote.ingredient,
      score: null,
      level: "unknown",
      role: role || "Fonction non référencée dans notre base d’ingrédients.",
      concern:
        "Aucune règle d’évaluation ne correspond à cet ingrédient. L’absence d’information ne signifie ni absence de risque ni danger avéré.",
      confidence: "Informations insuffisantes",
      sources: [cosIng],
    };
  }
  const score = Math.max(0, Math.min(100, Math.round(100 - remote.screeningScore)));
  return {
    name: remote.ingredient,
    score,
    level: levelOf(score),
    role: role || (flagged ? "Ingrédient à examiner selon la formule." : "Ingrédient courant en cosmétique."),
    concern: remote.explanation,
    confidence: flagged ? "Règle de vigilance du Beauty Scanner" : "Ingrédient courant · évaluation générale",
    sources: [cosIng, sccs],
  };
}

export function summarizeAnalysis(ingredients: readonly IngredientAnalysis[]) {
  const attention = ingredients.filter(
    (item) => item.level === "moderate" || item.level === "high",
  ).length;
  const insufficient = ingredients.filter((item) => item.level === "unknown").length;
  const conclusion =
    !ingredients.length || insufficient >= Math.ceil(ingredients.length / 2)
      ? "Informations insuffisantes pour évaluer la formulation."
      : attention
        ? "Certains ingrédients méritent une attention supplémentaire."
        : "Aucun point particulier identifié parmi les ingrédients évalués.";
  return {
    count: ingredients.length,
    attention,
    insufficient,
    conclusion,
    confidence: "Évaluation générale par règles — pas une expertise toxicologique",
  };
}
