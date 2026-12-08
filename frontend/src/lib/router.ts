/** Routes de l'interface. Les API REST /api/v1 et SOAP /ws restent inchangées. */
export const pages = ["home", "looks", "skincare", "makeup", "catalog", "cart", "favorites", "profile", "login", "signup", "assistant", "scanner", "challenges", "backoffice"] as const;
export type Page = (typeof pages)[number];
export type StaffRole = "ADMIN" | "PARTNER";
export type StaffTab = "products" | "images" | "partners" | "users" | "stock" | "orders" | "challenges";
const paths: Record<Page, string> = {
  home: "/accueil", looks: "/looks", skincare: "/skincare", makeup: "/makeup", catalog: "/catalogue",
  cart: "/panier", favorites: "/favoris", profile: "/profil", login: "/connexion", signup: "/inscription",
  assistant: "/assistant", scanner: "/beauty-scanner", challenges: "/challenges", backoffice: "/backoffice",
};
const tabs: Record<StaffTab, string> = {products:"produits", images:"images", partners:"partenaires", users:"utilisateurs", stock:"stock", orders:"commandes", challenges:"challenges"};
export type Route = { page: Page; path: string; role?: StaffRole; tab?: StaffTab; productId?: number; orderId?: string; staffProfile?: boolean; notFound?: boolean };
export const pagePath = (page: Page) => paths[page];
export const staffPath = (role: StaffRole, tab: StaffTab | "profile" = "products") => `/${role === "ADMIN" ? "admin" : "partenaire"}/${tab === "profile" ? "profil" : tabs[tab]}`;
export const productPath = (id: number) => `/catalogue/produits/${id}`;
export const orderPath = (id: string) => `/admin/commandes/${encodeURIComponent(id)}`;
export const allowedTab = (role: StaffRole, tab: StaffTab) => role === "ADMIN" || ["products", "images", "stock"].includes(tab);
export function resolveRoute(raw: string): Route {
  const path = raw.split(/[?#]/)[0].replace(/\/+$/, "") || "/";
  if (!path.startsWith("/") || path.startsWith("//") || path.includes("\\")) return {page:"home", path:paths.home};
  if (path === "/") return {page:"home", path:paths.home};
  const product = /^\/catalogue\/produits\/([1-9]\d*)$/.exec(path);
  if (product && Number.isSafeInteger(Number(product[1]))) return {page:"catalog", path, productId:Number(product[1])};
  const professional = /^\/(admin|partenaire)(?:\/([^/]+))?(?:\/([^/]+))?$/.exec(path);
  if (professional) {
    const role = professional[1] === "admin" ? "ADMIN" : "PARTNER";
    const segment = professional[2];
    const tab = (Object.keys(tabs) as StaffTab[]).find(t => tabs[t] === segment || t === segment);
    if (!segment) return {page:"backoffice", role, tab:"products", path:staffPath(role)};
    if (segment === "profil" && !professional[3]) return {page:"backoffice", role, tab:"products", staffProfile:true, path:staffPath(role,"profile")};
    if (tab && !professional[3]) return {page:"backoffice", role, tab, path:staffPath(role,tab)};
    if (role === "ADMIN" && tab === "orders" && professional[3] && /^[a-zA-Z0-9-]+$/.test(professional[3])) return {page:"backoffice", role, tab, orderId:professional[3], path:orderPath(professional[3])};
    return {page:"backoffice", role, tab:"products", path:staffPath(role)};
  }
  const page = pages.find(p => paths[p] === path || `/${p}` === path);
  return page ? {page, path:paths[page]} : {page:"home", path, notFound:true};
}
/** Compatibilité des anciens favoris/liens #/..., y compris paramètres de paiement. */
export function canonicalLocation(pathname: string, search = "", hash = "") {
  const legacy = hash.startsWith("#/") ? hash.slice(1) : "";
  const [path, legacyQuery = ""] = legacy ? legacy.split("?", 2) : [pathname];
  const query = new URLSearchParams(search);
  new URLSearchParams(legacyQuery).forEach((v,k) => { if (!query.has(k)) query.set(k,v); });
  for (const key of [...query.keys()]) if (key.toLowerCase().startsWith("utm_")) query.delete(key);
  const q = query.toString();
  return resolveRoute(path).path + (q ? `?${q}` : "") + (legacy ? "" : hash);
}
export function normalizeLocation() {
  const next = canonicalLocation(location.pathname, location.search, location.hash);
  if (next !== location.pathname + location.search + location.hash) history.replaceState(history.state, "", next);
}
export const ROUTE_EVENT = "glow-route-change";
export function navigatePath(path: string, replace = false, state: unknown = null) {
  if (path === location.pathname + location.search + location.hash) return;
  if (replace) history.replaceState(state, "", path); else history.pushState(state, "", path);
  window.dispatchEvent(new Event(ROUTE_EVENT));
}
export function closeDetail(fallback: string) {
  if (history.state?.glowDetail === true) history.back();
  else navigatePath(fallback, true);
}
