/** Catalog Service (REST) via le Gateway : /api/v1/catalog/** → /api/v1/**. */
import { defaultPartnerSlug, images, products as referenceCatalog, type Product } from "../data";
import { request } from "./http";

type CatalogProduct = {
  id: number;
  name: string;
  description?: string | null;
  category: string;
  brand?: string | null;
  price: number;
  currency?: string;
  imageUrl?: string | null;
  partnerSlug?: string | null;
};
type PublicPartner = { name: string; slug: string };
type Page<T> = { content: T[]; totalPages?: number; last?: boolean };

/** Catégories du Catalog Service (codes) ↔ libellés de l'interface. */
export const categoryLabels: Record<string, string> = {
  HIJAB: "Hijabs",
  TOP: "Vêtements",
  BOTTOM: "Vêtements",
  DRESS: "Vêtements",
  CLOTHING: "Vêtements",
  MAKEUP: "Makeup",
  SKINCARE: "Skincare",
  BAG: "Accessoires",
  ACCESSORY: "Accessoires",
};
/** Libellé de la pièce dans une tenue (catégories détaillées du catalogue). */
export const pieceLabels: Record<string, string> = {
  HIJAB: "Hijab",
  TOP: "Haut",
  BOTTOM: "Bas",
  DRESS: "Robe / abaya",
  CLOTHING: "Tenue",
  BAG: "Sac",
  ACCESSORY: "Accessoire",
  MAKEUP: "Makeup",
  SKINCARE: "Skincare",
};

/** Image locale utilisée quand un produit n'a pas d'image ou que son image ne charge pas. */
export function fallbackImage(category: string): string {
  switch (category) {
    case "Skincare":
      return images.serum;
    case "Makeup":
      return images.makeup;
    case "Vêtements":
      return images.clothes;
    case "Accessoires":
      return images.bag;
    default:
      return images.hijab;
  }
}

function toProduct(item: CatalogProduct, partnerNames: Record<string, string>): Product {
  const category = categoryLabels[item.category?.toUpperCase()] || item.category || "Accessoires";
  const reference = referenceCatalog.find((product) => product.name === item.name);
  return {
    id: item.id,
    name: item.name,
    category,
    price: Number(item.price),
    desc: item.description || item.brand || "",
    // Les produits de référence (reconnus par leur nom) utilisent les photos du dossier
    // public/images/products et leurs nuanciers ; les autres produits ajoutés via l'API
    // utilisent l'image enregistrée dans le catalogue.
    image: item.imageUrl?.trim() || reference?.image || fallbackImage(category),
    colors: reference ? reference.colors : [],
    brand: item.brand || undefined,
    partnerSlug: item.partnerSlug || reference?.partnerSlug || defaultPartnerSlug(item.category),
    partnerName: partnerNames[item.partnerSlug || reference?.partnerSlug || defaultPartnerSlug(item.category)]
      || undefined,
    code: item.category?.toUpperCase(),
  };
}

export async function fetchCatalog(): Promise<Product[]> {
  const partners = await request<PublicPartner[]>("/api/v1/auth/public/partners", { timeout: 3000 }).catch(() => [] as PublicPartner[]);
  const names = Object.fromEntries(partners.map((partner) => [partner.slug, partner.name] as const));
  const all: CatalogProduct[] = [];
  for (let pageNumber = 0; pageNumber < 500; pageNumber++) {
    const page = await request<Page<CatalogProduct>>(`/api/v1/catalog/products?page=${pageNumber}&size=100&sort=id,asc`, { timeout: 30000 });
    all.push(...(page.content || []));
    if (page.last === true || (page.totalPages !== undefined && pageNumber + 1 >= page.totalPages) || (page.totalPages === undefined && (page.content || []).length < 100)) break;
  }
  return all.map((item) => toProduct(item, names));
}
