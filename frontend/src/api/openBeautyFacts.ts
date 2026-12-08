/**
 * Open Beauty Facts : base ouverte et collaborative de produits cosmétiques.
 * Appelée directement depuis le navigateur (API publique, CORS autorisé) pour identifier
 * un produit par son code-barres, rechercher par nom et récupérer les photos des produits.
 * https://world.openbeautyfacts.org/data
 */
const BASE = "https://world.openbeautyfacts.org";
const FIELDS = [
  "code",
  "product_name",
  "product_name_fr",
  "brands",
  "image_front_url",
  "image_front_small_url",
  "image_url",
  "ingredients_text",
  "ingredients_text_fr",
  "ingredients_text_en",
  "categories",
].join(",");

type RawProduct = {
  code?: string;
  product_name?: string;
  product_name_fr?: string;
  brands?: string;
  image_front_url?: string;
  image_front_small_url?: string;
  image_url?: string;
  ingredients_text?: string;
  ingredients_text_fr?: string;
  ingredients_text_en?: string;
  categories?: string;
};

export type OpenBeautyProduct = {
  code: string;
  name: string;
  brand: string;
  image: string | null;
  ingredientsText: string;
  categories: string;
  url: string;
};

function normalize(raw: RawProduct): OpenBeautyProduct | null {
  const name = (raw.product_name_fr || raw.product_name || "").trim();
  if (!raw.code || !name) return null;
  return {
    code: raw.code,
    name,
    brand: (raw.brands || "").split(",")[0].trim(),
    image: raw.image_front_url || raw.image_url || raw.image_front_small_url || null,
    ingredientsText: (raw.ingredients_text_fr || raw.ingredients_text || raw.ingredients_text_en || "").trim(),
    categories: raw.categories || "",
    url: `${BASE}/product/${raw.code}`,
  };
}

async function get<T>(url: string, signal?: AbortSignal): Promise<T> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 9000);
  signal?.addEventListener("abort", () => controller.abort());
  try {
    const response = await fetch(url, { signal: controller.signal, headers: { Accept: "application/json" } });
    if (!response.ok) throw new Error(`Open Beauty Facts : statut ${response.status}`);
    return (await response.json()) as T;
  } finally {
    clearTimeout(timer);
  }
}

/** Fiche produit par code-barres ; null si le produit n'est pas référencé. */
export async function findByBarcode(code: string, signal?: AbortSignal): Promise<OpenBeautyProduct | null> {
  const data = await get<{ status: number; product?: RawProduct }>(
    `${BASE}/api/v2/product/${encodeURIComponent(code)}?fields=${FIELDS}`,
    signal,
  );
  return data.status === 1 && data.product ? normalize({ code, ...data.product }) : null;
}

/** Recherche plein texte (nom, marque) ; ne garde que les produits nommés. */
export async function searchProducts(
  terms: string,
  { pageSize = 12, withImage = false, signal }: { pageSize?: number; withImage?: boolean; signal?: AbortSignal } = {},
): Promise<OpenBeautyProduct[]> {
  const params = new URLSearchParams({
    search_terms: terms,
    search_simple: "1",
    action: "process",
    json: "1",
    page_size: String(pageSize * (withImage ? 2 : 1)),
    fields: FIELDS,
  });
  const data = await get<{ products?: RawProduct[] }>(`${BASE}/cgi/search.pl?${params}`, signal);
  return (data.products || [])
    .map(normalize)
    .filter((product): product is OpenBeautyProduct => !!product && (!withImage || !!product.image))
    .slice(0, pageSize);
}
