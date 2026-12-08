/**
 * Catalogue : recherche, filtres et tri appliqués au catalogue chargé depuis le Catalog Service.
 */
import { products, productPartnerName, type Product } from "../data";

export type CatalogQuery = { category?: string; search?: string; sort?: string; maxPrice?: number; partner?: string };

export function listProducts(
  query: CatalogQuery = {},
  catalog: readonly Product[] = products,
): Product[] {
  const term = (query.search || "").trim().toLocaleLowerCase("fr");
  return catalog
    .filter(
      (product) =>
        (!query.category || query.category === "Tout" || product.category === query.category) &&
        `${product.name} ${product.desc} ${product.category}`
          .toLocaleLowerCase("fr")
          .includes(term) &&
        (!query.partner || productPartnerName(product) === query.partner) &&
        (query.maxPrice === undefined || product.price <= query.maxPrice),
    )
    .sort((a, b) =>
      query.sort === "asc"
        ? a.price - b.price
        : query.sort === "desc"
          ? b.price - a.price
          : query.sort === "az" ? a.name.localeCompare(b.name, "fr", { sensitivity: "base" }) || a.id - b.id
          : query.sort === "za" ? b.name.localeCompare(a.name, "fr", { sensitivity: "base" }) || a.id - b.id
          : a.id - b.id,
    );
}

export function getProduct(
  id: number,
  catalog: readonly Product[] = products,
): Product | undefined {
  return catalog.find((product) => product.id === id);
}
