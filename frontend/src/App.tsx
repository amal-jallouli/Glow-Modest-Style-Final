import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import Icon from "./Icon";
import AccountMenu from "./components/AccountMenu";
import { ApiError } from "./api/http";
import AuthPage from "./pages/AuthPage";
import Backoffice from "./pages/Backoffice";
import IntelligentFeatures, { SmartDiscover } from "./pages/IntelligentFeatures";
import OpenBeautyShowcase from "./components/OpenBeautyShowcase";
import ProductImage from "./components/ProductImage";
import Pagination from "./components/Pagination";
import { Button as GlowButton } from "./components/glow-ui";
import { resolveRoute, pagePath, staffPath, productPath, navigatePath, normalizeLocation, closeDetail, ROUTE_EVENT, allowedTab, type Page } from "./lib/router";
import { clientId, load, save, type SessionUser } from "./lib/session";
import { listProducts } from "./services/catalogService";
import { toggleProductFavorite, toggleSavedLook, rateItem } from "./services/favoritesFeedbackService";
import { planLook, planRoutine } from "./services/lookRoutinePlanner";
import { normalizeProfile } from "./services/profileService";
import { rankLooks } from "./services/recommendationService";
import { fetchCatalog } from "./api/catalog";
import { getProfile, updateProfile, clientMe, type RemoteProfile } from "./api/profile";
import { addFavorite, listFavorites, listUserFeedback, rateProduct, removeFavorite } from "./api/favorites";
import { checkAvailability, availabilityLabel, getPartnerDiscountOffer, quotePartnerDiscount, quoteProductCoupon, type PartnerDiscountOffer, type PartnerDiscountQuote, type ProductDiscountQuote } from "./api/partnerStore";
import { initiatePayment, checkPaymentStatus, simulatePaymentSuccess, type PaymentStatus } from "./api/payments";
import { generatePlan, occasionCodes, type PlanResponse } from "./api/planner";
import { getUserBenefits, type UserBenefits } from "./api/benefits";
import { images, looks, productPartnerName, products as referenceCatalog, total, type Look, type Product } from "./data";

/**
 * Calcule le plafond du budget à partir des tenues complètes
 * réellement composables avec les produits du catalogue.
 */
function calculateMaxCompleteLookBudget(catalog: readonly Product[]): number {
  const maximumBySlot: Record<string, number> = {};

  for (const product of catalog) {
    const code = String(product.code || "").trim().toUpperCase();
    const price = Number(product.price);

    if (!Number.isFinite(price) || price <= 0) continue;

    let slot: string | null = null;

    switch (code) {
      case "HIJAB":
        slot = "HIJAB";
        break;
      case "TOP":
        slot = "TOP";
        break;
      case "BOTTOM":
        slot = "BOTTOM";
        break;
      case "DRESS":
      case "CLOTHING":
        slot = "ONE_PIECE";
        break;
      case "BAG":
        slot = "BAG";
        break;
      default:
        break;
    }

    if (slot) {
      maximumBySlot[slot] = Math.max(maximumBySlot[slot] || 0, price);
    }
  }

  const bag = maximumBySlot.BAG || 0;

  function combination(slots: string[]): number {
    if (slots.some((slot) => !maximumBySlot[slot])) return 0;
    return slots.reduce((sum, slot) => sum + maximumBySlot[slot], 0) + bag;
  }

  const possibleTotals = [
    combination(["HIJAB", "TOP", "BOTTOM"]),
    combination(["HIJAB", "ONE_PIECE"]),
  ].filter((value) => value > 0);

  if (possibleTotals.length === 0) return 150;

  return Math.max(150, Math.floor(Math.max(...possibleTotals)));
}

const nav: { page: Page; label: string; icon: string }[] = [
  { page: "home", label: "Mon inspiration", icon: "home" },
  { page: "looks", label: "Mes looks", icon: "hanger" },
  { page: "skincare", label: "Ma routine skincare", icon: "drop" },
  { page: "makeup", label: "Makeup", icon: "makeup" },
  { page: "catalog", label: "Le catalogue", icon: "grid" },
  { page: "assistant", label: "AI Assistant", icon: "sparkles" },
  { page: "scanner", label: "Beauty Scanner", icon: "scan" },
  { page: "challenges", label: "Glow Challenges", icon: "trophy" },
];
const styles = ["Minimaliste chic", "Soft & féminin", "Élégant", "Casual confortable"];
const occasions = [
  "Quotidien / Campus",
  "Travail / Stage",
  "Sortie entre amies",
  "Événement spécial",
];
const palettes = ["Neutres", "Pastels", "Terre", "Contrastes"];
const categories = [
  { name: "Hijabs", desc: "La douceur des matières", img: images.hijab, icon: "flower" },
  { name: "Skincare", desc: "Un rituel rien qu’à toi", img: images.skincare, icon: "drop" },
  { name: "Makeup", desc: "Révèle ton éclat naturel", img: images.makeup, icon: "makeup" },
  { name: "Vêtements", desc: "Modest, mais jamais ordinaire", img: images.clothes, icon: "hanger" },
];
const titles: Record<Page, string> = {
  home: "Mon inspiration",
  looks: "Mon studio de looks",
  skincare: "Ma routine skincare",
  makeup: "Mon univers makeup",
  catalog: "Le catalogue",
  cart: "Mon panier",
  favorites: "Mes favoris",
  profile: "Mon profil",
  login: "Connexion",
  signup: "Inscription",
  assistant: "Glow AI Assistant",
  scanner: "Beauty Product Scanner",
  challenges: "Glow Challenges",
  backoffice: "Espace professionnel",
};
type Preferences = { style: string; colors: string; occasion: string; budget: number };
type CartLine = { productId: number; quantity: number };
const defaultPreferences: Preferences = {
  style: styles[0],
  colors: palettes[0],
  occasion: occasions[0],
  budget: 200,
};

/** Classification Makeup basée sur l'image réelle du catalogue partenaire. */
type MakeupZone = "Teint" | "Yeux" | "Lèvres";

const partnerMakeupZones: Record<string, MakeupZone | null> = {
  "001": "Lèvres",
  "002": "Lèvres",
  "003": "Teint",
  "004": null,
  "005": "Teint",
  "006": "Yeux",
  "007": "Teint",
  "008": "Teint",
  "009": "Teint",
  "010": "Yeux",
  "011": "Lèvres",
  "012": "Teint",
  "013": "Teint",
  "014": "Lèvres",
  "015": "Yeux",
  "016": null,
  "017": "Teint",
  "018": "Lèvres",
  "019": "Yeux",
  "020": "Teint",
  "021": "Yeux",
  "022": "Yeux",
  "023": "Yeux",
  "024": "Yeux",
  "025": "Yeux",
  "026": "Lèvres",
  "027": "Lèvres",
  "028": "Teint",
  "029": "Lèvres",
  "030": "Yeux",
  "031": "Lèvres",
  "032": "Yeux",
  "033": "Lèvres",
  "034": "Lèvres",
  "035": "Yeux",
};

function makeupZone(product: Product): MakeupZone | null {
  const image = String(product.image || "");
  const imageNumber = image.match(
    /makeup-(\d{3})\.(?:jpe?g|png|webp)(?:[?#].*)?$/i
  )?.[1];

  // Les produits Maison Éclat sont classés par leur véritable image.
  if (imageNumber && Object.prototype.hasOwnProperty.call(partnerMakeupZones, imageNumber)) {
    return partnerMakeupZones[imageNumber];
  }

  // Classement de secours pour les autres produits.
  const value = `${product.name} ${product.desc}`
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase();

  if (/\b(gloss|lipstick|lipliner|lip\s*oil|rouge\s+a\s+levres?|levres?|baume\s+a\s+levres?)\b/.test(value)) {
    return "Lèvres";
  }

  if (/\b(mascara|eyeliner|eye\s*liner|liner|khol|fard|palette|paupi[eè]res?|sourcils?|cils?|eyeshadow|faux\s+cils|recourbe-cils)\b/.test(value)) {
    return "Yeux";
  }

  if (/\b(fond\s+de\s+teint|teint|correcteur|anticernes?|concealer|blush|poudre|highlighter|illuminateur|bronzer|contour|primer|eponge|beauty\s+blender)\b/.test(value)) {
    return "Teint";
  }

  // Ne pas placer arbitrairement un produit inconnu dans Teint.
  return null;
}

/** Ordre d'affichage des pièces d'une tenue. */

/** Vérifie qu'un produit appartient réellement à la catégorie skincare. */
function isSkincareProduct(product: Product): boolean {
  return (
    String(product.category || "").trim().toLowerCase() === "skincare" ||
    String(product.code || "").trim().toUpperCase() === "SKINCARE"
  );
}

const pieceOrder = ["HIJAB", "TOP", "BOTTOM", "DRESS", "CLOTHING", "BAG", "ACCESSORY", "MAKEUP", "SKINCARE"];

/** Transforme le plan du Planner Service en look affichable. */
function lookFromPlan(plan: PlanResponse, catalog: readonly Product[], prefs: Preferences): Look | null {
  const planned = plan.looks[0];
  if (!planned?.items.length) return null;
  const items = [...planned.items].sort(
    (a, b) => pieceOrder.indexOf(a.category) - pieceOrder.indexOf(b.category),
  );
  const ids = items.map((item) => item.productId);
  const lead =
    items.find((item) => item.category === "DRESS") ||
    items.find((item) => item.category === "HIJAB") ||
    items.find((item) => item.category === "TOP") ||
    items[0];
  const image =
    catalog.find((product) => product.id === lead.productId)?.image || lead.imageUrl || images.hijab;
  const pieces = items.map((item) => item.name);
  const list =
    pieces.length > 1 ? `${pieces.slice(0, -1).join(", ")} et ${pieces[pieces.length - 1]}` : pieces[0];
  return {
    id: `plan-${plan.id}`,
    title: `${prefs.occasion.split(" / ")[0]} · ${prefs.style}`,
    desc: `Une tenue complète pour ton occasion : ${list}.`,
    ids,
    occasion: prefs.occasion,
    style: prefs.style,
    color: prefs.colors,
    image,
  };
}

export default function App() {
  const [route, setRoute] = useState(() => resolveRoute(window.location.pathname));
  const page = route.page;
  const [user, setUser] = useState<SessionUser | null>(() => sessionStorage.getItem("glow-client-token") ? load<SessionUser | null>("user", null) : null);
  const [menu, setMenu] = useState(false);
  const [draftName, setDraftName] = useState(() => load<SessionUser | null>("user", null)?.name || "");
  const [prefs, setPrefs] = useState<Preferences>(() => {
    const stored = load<Preferences>("preferences", defaultPreferences);
    const savedBudget = Number(stored?.budget);
    return {
      ...defaultPreferences,
      ...stored,
      budget: Number.isFinite(savedBudget)
        ? Math.max(150, Math.min(10000, Math.round(savedBudget)))
        : defaultPreferences.budget,
    };
  });
  const { style, colors, occasion, budget } = prefs;
  const setStyle = (value: string) => setPrefs((p) => ({ ...p, style: value }));
  const setOccasion = (value: string) => setPrefs((p) => ({ ...p, occasion: value }));
  const setColors = (value: string) => setPrefs((p) => ({ ...p, colors: value }));
  const [catalog, setCatalog] = useState<Product[]>(referenceCatalog);
  const maxLookBudget = useMemo(
    () => calculateMaxCompleteLookBudget(catalog),
    [catalog],
  );

  const setBudget = (value: number) =>
    setPrefs((previous) => ({
      ...previous,
      budget: Math.max(150, Math.min(maxLookBudget, Math.round(value))),
    }));
  const [catalogOnline, setCatalogOnline] = useState<boolean | null>(null);
  const [featured, setFeatured] = useState<Look>(looks[0]);
  const [generated, setGenerated] = useState(false);
  const [generating, setGenerating] = useState(false);
  const [planStock, setPlanStock] = useState<"verified" | "partial" | null>(null);
  const [saved, setSaved] = useState<Look[]>(() => load("saved-looks", []));
  const [favorites, setFavorites] = useState<number[]>(() => load("guest-favorites", []));
  const [ratings, setRatings] = useState<Record<string, number>>(() => load("look-ratings", {}));
  const [feedbackIds, setFeedbackIds] = useState<Record<number, number>>({});
  const [category, setCategory] = useState("Tout");
  const [search, setSearch] = useState("");
  const [sort, setSort] = useState("recommended");
  const [filtersOpen, setFiltersOpen] = useState(false);
  const [filterPartner, setFilterPartner] = useState("");
  const [maxPrice, setMaxPrice] = useState("");
  const filterButton = useRef<HTMLButtonElement>(null);
  const [catalogPage, setCatalogPage] = useState(1);
  const [skinPage, setSkinPage] = useState(1);
  const [makeupPage, setMakeupPage] = useState(1);
  const [period, setPeriod] = useState<"morning" | "evening">("morning");
  const [checked, setChecked] = useState<{ morning: number[]; evening: number[] }>(() =>
    load("routine-checked", { morning: [], evening: [] }),
  );
  const [selectedRoutine, setSelectedRoutine] = useState<number[]>(() => load("routine-products", []));
  const [makeupFilter, setMakeupFilter] = useState("Tout");
  const [stock, setStock] = useState<Record<number, string>>({});
  const [stockLoading, setStockLoading] = useState<number[]>([]);
  const [toast, setToast] = useState("");
  const detail = route.productId !== undefined ? catalog.find(p => p.id === route.productId) || null : null;
  // Panier temporaire. Il n'est restauré après un rechargement que si une redirection de paiement est en cours.
  const [cart, setCart] = useState<CartLine[]>(() => {
    const pending = load<{ orderId: string; userId: string } | null>("pending-payment-order", null);
    return pending && user && pending.userId === clientId(user) ? load<CartLine[]>("pending-payment-cart", []) : [];
  });
  const [cartBusyProducts, setCartBusyProducts] = useState<number[]>([]);
  const [pendingPaymentOrderId, setPendingPaymentOrderId] = useState<string | null>(() => {
    const pending=load<{orderId:string;userId:string}|null>("pending-payment-order",null);
    return user && pending?.userId===clientId(user) ? pending.orderId : null;
  });
  useEffect(()=>{
    const pending=load<{orderId:string;userId:string}|null>("pending-payment-order",null);
    const matches=!!user && pending?.userId===clientId(user);
    setPendingPaymentOrderId(matches ? pending!.orderId : null);
    if(matches)setCart(load<CartLine[]>("pending-payment-cart",[]));
  },[user?.id]);
  const [paymentStatusBusy, setPaymentStatusBusy] = useState(false);
  const [checkoutOpen, setCheckoutOpen] = useState(false);
  const [checkoutCode, setCheckoutCode] = useState("");
  const [checkoutQuote, setCheckoutQuote] = useState<PartnerDiscountQuote | null>(null);
  const [checkoutQuoteBusy, setCheckoutQuoteBusy] = useState(false);
  const [checkoutPhone, setCheckoutPhone] = useState("");
  const [checkoutAddress, setCheckoutAddress] = useState("");
  const [checkoutBusy, setCheckoutBusy] = useState(false);
  const paymentLock = useRef(false);
  const [checkoutError, setCheckoutError] = useState("");
  const [savingProfile, setSavingProfile] = useState(false);
  const [userBenefits, setUserBenefits] = useState<UserBenefits | null>(null);
  const [benefitsLoading, setBenefitsLoading] = useState(false);
  const [exclusiveMode, setExclusiveMode] = useState<"NONE" | "BEIGE_SIGNATURE" | "CREATIVE_PASTEL" | "CREATIVE_CONTRAST" | "CREATIVE_MIX">("NONE");
  const [discountOffer, setDiscountOffer] = useState<PartnerDiscountOffer | null>(null);
  const [discountSubtotal, setDiscountSubtotal] = useState("100");
  const [discountQuote, setDiscountQuote] = useState<PartnerDiscountQuote | null>(null);
  const [discountBusy, setDiscountBusy] = useState(false);
  const [discountError, setDiscountError] = useState("");
  const [productPromoQuotes, setProductPromoQuotes] = useState<Record<number, ProductDiscountQuote>>({});
  const [cartPromoQuotes, setCartPromoQuotes] = useState<Record<number, ProductDiscountQuote>>({});
  const toastTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const resultRef = useRef<HTMLElement | null>(null);
  const lastLocalLookIdRef = useRef<string | null>(load("last-local-look-id", null));
  const name = user?.name || "";
  const initial = name[0]?.toUpperCase() || "G";
  const promoCouponForProduct = (productId: number) =>
    userBenefits?.promoCoupons?.find((coupon) =>
      coupon.productId === productId && new Date(coupon.expiresAt).getTime() > Date.now(),
    );

  // Persistance locale des données propres à l'interface.
  useEffect(() => save("preferences", prefs), [prefs]);
  useEffect(() => save("saved-looks", saved), [saved]);
  useEffect(() => save("look-ratings", ratings), [ratings]);
  useEffect(() => save("routine-checked", checked), [checked]);
  useEffect(() => {
    setSelectedRoutine((current) => {
      const allowedIds = new Set(
        catalog.filter(isSkincareProduct).map((product) => product.id)
      );
      const next = current.filter((id) => allowedIds.has(id));
      return next.length === current.length ? current : next;
    });
  }, [catalog]);

  useEffect(() => save("routine-products", selectedRoutine), [selectedRoutine]);
  useEffect(() => {
    if (!user) save("guest-favorites", favorites);
  }, [favorites, user]);
  useEffect(() => save("user", user), [user]);

  const refreshBenefits = useCallback(async () => {
    if (!user) {
      setUserBenefits(null);
      setDiscountOffer(null);
      setDiscountQuote(null);
      return;
    }
    const id = clientId(user);
    setBenefitsLoading(true);
    try {
      const benefits = await getUserBenefits(id);
      setUserBenefits(benefits);
      setDiscountError("");
    } catch {
      setUserBenefits(null);
    }
    try {
      const offer = await getPartnerDiscountOffer(id);
      setDiscountOffer(offer);
    } catch {
      setDiscountOffer(null);
    } finally {
      setBenefitsLoading(false);
    }
  }, [user]);

  useEffect(() => {
    void refreshBenefits();
  }, [refreshBenefits, page]);

  useEffect(() => {
    const onBenefitsUpdated = () => void refreshBenefits();
    window.addEventListener("glow:benefits-updated", onBenefitsUpdated);
    return () => window.removeEventListener("glow:benefits-updated", onBenefitsUpdated);
  }, [refreshBenefits]);

  useEffect(() => {
    if (!user || !userBenefits?.promoCoupons?.length) {
      setProductPromoQuotes({});
      setCartPromoQuotes({});
      return;
    }
    let cancelled = false;
    const coupons = userBenefits.promoCoupons;
    void Promise.all(coupons.map(async (coupon) => {
      try {
        const quote = await quoteProductCoupon(clientId(user), coupon.productId, 1, coupon.couponCode);
        return [coupon.productId, quote] as const;
      } catch {
        return null;
      }
    })).then((results) => {
      if (cancelled) return;
      const next: Record<number, ProductDiscountQuote> = {};
      results.forEach((item) => { if (item) next[item[0]] = item[1]; });
      setProductPromoQuotes(next);
    });
    return () => { cancelled = true; };
  }, [user?.id, userBenefits?.promoCoupons]);

  // Adapter le budget lorsque le catalogue réel a terminé son chargement.
  useEffect(() => {
    if (catalogOnline === null) return;

    setPrefs((previous) => {
      const nextBudget = Math.max(
        150,
        Math.min(maxLookBudget, Math.round(previous.budget)),
      );

      return nextBudget === previous.budget
        ? previous
        : { ...previous, budget: nextBudget };
    });
  }, [catalogOnline, maxLookBudget]);

  // Catalogue réel (Catalog Service). En cas d'indisponibilité, le catalogue de référence reste affiché.
  useEffect(() => {
    let cancelled = false;
    fetchCatalog()
      .then((remote) => {
        if (cancelled) return;
        setCatalog(remote);
        setCatalogOnline(true);
      })
      .catch(() => !cancelled && setCatalogOnline(false));
    return () => {
      cancelled = true;
    };
  }, []);

  // Données de l'utilisatrice connectée : profil, favoris et avis (Profile + Favorites Services).
  useEffect(() => {
    if (!user) return;
    let cancelled = false;
    clientMe()
      .then((account) => {
        if (account.role !== "CLIENT" || account.id !== user.id) throw Object.assign(new Error("Session invalide"), { status: 401 });
        return getProfile(user.id);
      })
      .then((profile) => {
        if (cancelled) return;
        applyRemoteProfile(profile);
      })
      .catch((error) => {
        if (!cancelled && [401, 403, 404].includes(error?.status)) {
          sessionStorage.removeItem("glow-client-token");
          setUser(null);
          go("login");
          notify("Ta session a expiré ou ton profil est inaccessible. Connecte-toi à nouveau.");
        }
      });
    listFavorites(user.id)
      .then((ids) => !cancelled && setFavorites(ids))
      .catch(() => undefined);
    listUserFeedback(user.id)
      .then((items) => {
        if (cancelled) return;
        setRatings((previous) => ({
          ...previous,
          ...Object.fromEntries(items.map((item) => [`product-${item.productId}`, item.rating])),
        }));
        setFeedbackIds(Object.fromEntries(items.map((item) => [item.productId, item.id])));
      })
      .catch(() => undefined);
    return () => {
      cancelled = true;
    };
  }, [user?.id]);

  useEffect(() => {
    function syncPage() {
      normalizeLocation();
      setRoute(resolveRoute(window.location.pathname));
      setMenu(false);
      setFiltersOpen(false);
    }
    window.addEventListener("popstate", syncPage);
    window.addEventListener("hashchange", syncPage);
    window.addEventListener(ROUTE_EVENT, syncPage);
    return () => {
      window.removeEventListener("popstate", syncPage);
      window.removeEventListener("hashchange", syncPage);
      window.removeEventListener(ROUTE_EVENT, syncPage);
    };
  }, []);

  useEffect(() => {
    if (!filtersOpen) return;
    function dismiss(event: KeyboardEvent) {
      if (event.key === "Escape") { setFiltersOpen(false); filterButton.current?.focus(); }
    }
    document.addEventListener("keydown", dismiss);
    return () => document.removeEventListener("keydown", dismiss);
  }, [filtersOpen]);

  useEffect(
    () => () => {
      if (toastTimer.current) clearTimeout(toastTimer.current);
    },
    [],
  );

  useEffect(() => {
    if (!detail) return;
    const previousFocus = document.activeElement as HTMLElement | null;
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    function handleKey(event: KeyboardEvent) {
      if (event.key === "Escape") closeDetail(pagePath("catalog"));
      if (event.key !== "Tab") return;
      const controls = document.querySelectorAll<HTMLElement>(
        ".product-modal button:not([disabled])",
      );
      const first = controls[0];
      const last = controls[controls.length - 1];
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault();
        last?.focus();
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault();
        first?.focus();
      }
    }
    document.addEventListener("keydown", handleKey);
    return () => {
      document.body.style.overflow = previousOverflow;
      document.removeEventListener("keydown", handleKey);
      previousFocus?.focus();
    };
  }, [detail]);

  function applyRemoteProfile(profile: RemoteProfile) {
    setPrefs((previous) => ({
      ...previous,
      style: styles.includes(profile.stylePreference) ? profile.stylePreference : previous.style,
      colors: palettes.includes(profile.favoriteColors || "") ? profile.favoriteColors! : previous.colors,
      budget: Math.max(150, Math.min(10000, Math.round(Number(profile.budget) || previous.budget))),
    }));
    setDraftName(profile.fullName);
    setUser((current) =>
      current && current.id === profile.id
        ? { ...current, name: profile.fullName, email: profile.email }
        : current,
    );
  }
  function notify(message: string) {
    setToast(message);
    if (toastTimer.current) clearTimeout(toastTimer.current);
    toastTimer.current = setTimeout(() => setToast(""), 3600);
  }
  function go(next: Page) {
    navigatePath(pagePath(next));
    setMenu(false);
    window.scrollTo({ top: 0, behavior: "smooth" });
  }
  function productById(id: number) {
    return catalog.find((product) => product.id === id);
  }
  function toggleFavorite(id: number) {
    const removing = favorites.includes(id);
    setFavorites((previous) => toggleProductFavorite(previous, id));
    notify(removing ? "Produit retiré des favoris." : "Un nouveau coup de cœur dans tes favoris.");
    if (!user) return;
    (removing ? removeFavorite(user.id, id) : addFavorite(user.id, id)).catch((error) => {
      // Déjà en favori (400) ou déjà retiré (404) côté serveur : l'état affiché est correct.
      if ((!removing && error?.status === 400) || (removing && error?.status === 404)) return;
      setFavorites((previous) => toggleProductFavorite(previous, id));
      notify("Tes favoris n’ont pas pu être mis à jour. Réessaie dans un instant.");
    });
  }
  function addFavorites(ids: number[]) {
    const added = ids.filter((id) => !favorites.includes(id));
    setFavorites((previous) => [...new Set([...previous, ...ids])]);
    notify("Les pièces sont dans tes favoris.");
    if (user) added.forEach((id) => addFavorite(user.id, id).catch(() => undefined));
  }
  function saveLook(look: Look) {
    setSaved((previous) => toggleSavedLook(previous, look));
    notify(
      saved.some((item) => item.id === look.id)
        ? "Look retiré de ta collection."
        : "Ton look a rejoint ta collection.",
    );
  }
  async function verifyStock(product: Product, announce = true) {
    if (stockLoading.includes(product.id)) return;
    setStockLoading((previous) => [...previous, product.id]);
    try {
      const result = await checkAvailability(product.id);
      setStock((previous) => ({ ...previous, [product.id]: result.label }));
      if (announce) {
        notify(
          result.status === "unknown"
            ? `${product.name} : la boutique partenaire n’a pas pu confirmer le stock.`
            : `${product.name} : ${result.label.toLowerCase()}.`,
        );
      }
    } finally {
      setStockLoading((previous) => previous.filter((id) => id !== product.id));
    }
  }
  function openProductDetail(product: Product) {
    navigatePath(productPath(product.id), false, { glowDetail: true });
  }
  // La fiche est pilotée par l'URL, y compris après actualisation ou partage du lien.
  useEffect(() => {
    if (detail) void verifyStock(detail, false);
  }, [detail?.id]);
  async function addToCart(product: Product) {
    if (cartBusyProducts.includes(product.id)) return;
    setCartBusyProducts((previous) => [...previous, product.id]);
    try {
      const currentQuantity = cart.find((line) => line.productId === product.id)?.quantity || 0;
      const availability = await checkAvailability(product.id, currentQuantity + 1);
      setStock((previous) => ({ ...previous, [product.id]: availability.label }));
      if (availability.status === "unavailable") {
        notify(availability.quantity && availability.quantity > 0
          ? `Stock insuffisant pour ${product.name} : ${availability.quantity} disponible(s).`
          : `${product.name} est épuisé.`);
        return;
      }
      if (availability.status === "available" && availability.quantity !== null && currentQuantity + 1 > availability.quantity) {
        notify(`Stock insuffisant pour ${product.name} : ${availability.quantity} disponible(s).`);
        return;
      }
      setCart((previous) => {
        const existing = previous.find((line) => line.productId === product.id);
        return existing
          ? previous.map((line) => line.productId === product.id ? { ...line, quantity: line.quantity + 1 } : line)
          : [...previous, { productId: product.id, quantity: 1 }];
      });
      notify(availability.status === "unknown"
        ? `${product.name} ajouté au panier. Stock à confirmer auprès de la boutique.`
        : `${product.name} ajouté au panier.`);
    } catch {
      // Le panier reste une liste de sélection : une indisponibilité du service ne simule jamais un achat.
      setCart((previous) => {
        const existing = previous.find((line) => line.productId === product.id);
        return existing
          ? previous.map((line) => line.productId === product.id ? { ...line, quantity: line.quantity + 1 } : line)
          : [...previous, { productId: product.id, quantity: 1 }];
      });
      notify(`${product.name} ajouté au panier. Stock à confirmer auprès de la boutique.`);
    } finally {
      setCartBusyProducts((previous) => previous.filter((id) => id !== product.id));
    }
  }
  async function changeCartQuantity(product: Product, nextQuantity: number) {
    if (cartBusyProducts.includes(product.id)) return;
    if (nextQuantity <= 0) {
      setCart((previous) => previous.filter((line) => line.productId !== product.id));
      return;
    }
    setCartBusyProducts((previous) => [...previous, product.id]);
    try {
      const availability = await checkAvailability(product.id, nextQuantity);
      setStock((previous) => ({ ...previous, [product.id]: availability.label }));
      if (availability.status === "unavailable" || (availability.status === "available" && availability.quantity !== null && nextQuantity > availability.quantity)) {
        notify(availability.status === "unavailable"
          ? (availability.quantity && availability.quantity > 0
            ? `Il reste ${availability.quantity} exemplaire(s) de ${product.name}.`
            : `${product.name} est épuisé.`)
          : `Il reste ${availability.quantity} exemplaire(s) de ${product.name}.`);
        return;
      }
      setCart((previous) => previous.map((line) => line.productId === product.id ? { ...line, quantity: nextQuantity } : line));
    } catch {
      setCart((previous) => previous.map((line) => line.productId === product.id ? { ...line, quantity: nextQuantity } : line));
      notify("Le stock n’a pas pu être vérifié. La quantité reste modifiable à titre indicatif.");
    } finally {
      setCartBusyProducts((previous) => previous.filter((id) => id !== product.id));
    }
  }
  function removeFromCart(productId: number) {
    setCart((previous) => previous.filter((line) => line.productId !== productId));
    notify("Produit retiré du panier.");
  }
  function rate(id: string, value: number) {
    setRatings((previous) => rateItem(previous, id, value));
    notify("Merci pour ton avis !");
    const productId = id.startsWith("product-") ? Number(id.slice(8)) : null;
    if (!user || productId === null) return;
    rateProduct(user.id, productId, value, feedbackIds[productId])
      .then((feedback) => setFeedbackIds((previous) => ({ ...previous, [productId]: feedback.id })))
      .catch(() => notify("Ton avis n’a pas pu être enregistré. Réessaie dans un instant."));
  }
  function rankedLooks() {
    return rankLooks(looks, { name, style, colors, budget }, occasion);
  }
  /** Fait défiler la page jusqu'aux pièces du look qui vient d'être généré. */
  function showPieces() {
    setTimeout(() => resultRef.current?.scrollIntoView({ behavior: "smooth", block: "start" }), 150);
  }
  function applyLocalSelection(message: string) {
    const result = planLook({ name, style, colors, budget }, occasion, catalog, lastLocalLookIdRef.current);
    if (!result.look) {
      setGenerated(false);
      notify("Aucune tenue complète n'est disponible pour cette occasion dans le catalogue.");
      return;
    }
    setFeatured(result.look);
    lastLocalLookIdRef.current = result.look.id;
    save("last-local-look-id", result.look.id);
    setGenerated(true);
    setPlanStock(null);
    notify(message);
    if (page === "looks") showPieces();
  }
  async function generate() {
    if (generating) return;
    if (!user) {
      applyLocalSelection("Voici notre sélection pour toi. Crée ton espace pour des looks générés selon ton profil.");
      return;
    }
    setGenerating(true);
    try {
      const plan = await generatePlan({
        profileId: user.id,
        occasion: occasionCodes[occasion] || "DAILY",
        budget,
        style,
        preferredColors: [colors],
        // Le Planner compose hijab + haut + bas (ou robe / abaya) + sac selon l'occasion.
        categories: ["HIJAB", "TOP", "BOTTOM", "DRESS", "CLOTHING", "BAG"],
        includeRoutine: false,
        exclusiveMode: exclusiveMode === "NONE" ? undefined : exclusiveMode,
      });
      // Évaluer toutes les propositions selon les prix réels du catalogue.
      const planCandidates = plan.looks.flatMap((candidate) => {
        if (!candidate.items?.length) return [];

        const products = candidate.items.map((item) =>
          catalog.find((product) => product.id === item.productId)
        );

        if (products.some((product) => product === undefined)) return [];

        const actualTotal = products.reduce(
          (sum, product) => sum + (product?.price ?? 0),
          0
        );

        if (!Number.isFinite(actualTotal)) return [];

        return [{ candidate, actualTotal }];
      });

      // Choisir le prix le plus proche du budget, dessous ou dessus.
      planCandidates.sort((a, b) => {
        const difference =
          Math.abs(a.actualTotal - budget) -
          Math.abs(b.actualTotal - budget);

        if (Math.abs(difference) > 0.001) return difference;

        // En cas d'égalité, préférer le prix inférieur.
        return Number(a.actualTotal > budget) -
          Number(b.actualTotal > budget);
      });

      const selectedPlanLook = planCandidates[0]?.candidate;

      if (!selectedPlanLook) {
        applyLocalSelection(
          "Aucune proposition exploitable du Planner. Recherche locale en cours."
        );
        return;
      }

      const look = lookFromPlan(
        { ...plan, looks: [selectedPlanLook] },
        catalog,
        prefs
      );

      if (!look) {
        applyLocalSelection(
          "Impossible de construire ce look. Recherche locale en cours."
        );
        return;
      }

      // Une seule sélection alimente tous les affichages.
      setFeatured(look);
      setGenerated(true);

      // Utiliser les mêmes produits pour les informations de disponibilité.
      const items = selectedPlanLook.items;
      setStock((previous) => ({
        ...previous,
        ...Object.fromEntries(
          items.map((item) => {
            const status =
              item.availability?.status === "AVAILABLE"
                ? "available"
                : item.availability?.status === "OUT_OF_STOCK"
                  ? "unavailable"
                  : "unknown";
            return [item.productId, availabilityLabel(status, item.availability?.quantity ?? null)];
          }),
        ),
      }));
      const verified = items.every((item) => item.availability?.status === "AVAILABLE");
      setPlanStock(verified ? "verified" : "partial");
      if (page === "looks") showPieces();
      notify(
        verified
          ? "Une nouvelle inspiration, pensée pour toi."
          : "Ton look est prêt. Certaines disponibilités restent à confirmer.",
      );
    } catch (error) {
      const status = (error as { status?: number })?.status;
      if (exclusiveMode !== "NONE") {
        notify(error instanceof Error ? error.message : "Cet avantage n'a pas pu être vérifié.");
      } else {
        applyLocalSelection(
          status && status < 500
            ? "Aucun produit ne correspond à ce budget côté Planner : voici notre sélection."
            : "Le Planner est momentanément indisponible : voici notre sélection.",
        );
      }
    } finally {
      setGenerating(false);
    }
  }
  async function applyCheckoutCode() {
    if (!user || !checkoutCode.trim()) return;
    setCheckoutQuoteBusy(true); setCheckoutError(""); setCheckoutQuote(null);
    try { setCheckoutQuote(await quotePartnerDiscount(clientId(user), cartSubtotal, checkoutCode.trim())); }
    catch (error) {
      const generic = error instanceof ApiError && [400,403].includes(error.status) && /^(Forbidden|Bad Request|Erreur (400|403))$/i.test(error.message);
      setCheckoutError(generic ? "Code promo invalide." : error instanceof Error ? error.message : "Impossible de vérifier le code promo.");
    }
    finally { setCheckoutQuoteBusy(false); }
  }
  async function beginCheckoutPayment() {
    if (!user) {
      setCheckoutOpen(false);
      notify("Connecte-toi à ton compte client pour payer.");
      go("login");
      return;
    }
    if (!cartItems.length) {
      setCheckoutError("Ton panier est vide.");
      return;
    }
    if (!checkoutPhone.trim() || !checkoutAddress.trim()) {
      setCheckoutError("Ajoute ton numéro de téléphone et ton adresse de livraison.");
      return;
    }
    if (checkoutCode.trim() && (!checkoutQuote || checkoutQuote.couponCode.toUpperCase() !== checkoutCode.trim().toUpperCase() || Math.abs(checkoutQuote.subtotal-cartSubtotal)>0.001)) {
      setCheckoutError("Applique d’abord le code promo pour vérifier la remise."); return;
    }
    if (paymentLock.current) return;
    const pending = load<{orderId:string;userId:string}|null>("pending-payment-order",null);
    if (pending?.userId === clientId(user)) {
      setPendingPaymentOrderId(pending.orderId);
      setCheckoutError("Une commande est déjà en attente. Ferme ce formulaire et reprends son paiement depuis le panier.");
      return;
    }
    paymentLock.current = true;
    setCheckoutBusy(true);
    setCheckoutError("");
    try {
      const result = await initiatePayment({
        userId: clientId(user),
        fullName: user.name,
        email: user.email,
        phone: checkoutPhone.trim(),
        deliveryAddress: checkoutAddress.trim(),
        promoCode: checkoutQuote?.couponCode || null,
        items: cartItems.map(({ product, quantity }) => ({
          productId: product.id,
          quantity,
          couponCode: checkoutQuote ? null : (cartPromoQuotes[product.id]?.couponCode || null),
        })),
      });
      save("pending-payment-cart", cart);
      save("pending-payment-order", { orderId: result.orderId, userId: clientId(user) });
      setPendingPaymentOrderId(result.orderId);
      // Confirm the existing order on the server; only display success after PAID.
      const confirmation = await simulatePaymentSuccess(result.orderId, clientId(user));
      setCheckoutOpen(false);
      handlePaymentResult(confirmation);
    } catch (error) {
      const message = error instanceof Error ? error.message : "Le paiement n’a pas pu être confirmé.";
      const saved=load<{orderId:string;userId:string}|null>("pending-payment-order",null);
      setCheckoutError(saved?.userId===clientId(user) ? `${message} Ferme le formulaire et reprends la commande depuis ton panier.` : message);
    } finally {
      paymentLock.current = false;
      setCheckoutBusy(false);
    }
  }

  async function verifyOrderPayment(orderId: string, showPendingNotice = true) {
    if (!user || paymentStatusBusy || paymentLock.current) return;
    setPaymentStatusBusy(true);
    try {
      const result = await checkPaymentStatus(orderId, clientId(user));
      handlePaymentResult(result, showPendingNotice);
    } catch {
      if (showPendingNotice) notify("Impossible de vérifier le paiement pour le moment. Ton panier est conservé.");
    } finally {
      setPaymentStatusBusy(false);
    }
  }

  function handlePaymentResult(result: PaymentStatus, showPendingNotice = true) {
      if (result.status === "PAID") {
        setCart([]);
        setCartPromoQuotes({});
        setPendingPaymentOrderId(null);
        save("pending-payment-order", null);
        save("pending-payment-cart", null);
        notify(`Paiement effectué avec succès · commande ${result.orderId.slice(0, 8)}.`);
      } else if (result.status === "PAID_STOCK_REVIEW") {
        setCart([]);
        setCartPromoQuotes({});
        setPendingPaymentOrderId(null);
        save("pending-payment-order", null);
        save("pending-payment-cart", null);
        notify("Paiement confirmé. La boutique doit vérifier un article avant l'expédition.");
      } else if (result.status === "PAYMENT_FAILED" || result.status === "PAYMENT_INIT_FAILED") {
        setPendingPaymentOrderId(null);
        save("pending-payment-order", null);
        save("pending-payment-cart", null);
        notify("Le paiement n'a pas été confirmé. Tu peux réessayer depuis ton panier.");
      } else if (showPendingNotice) {
        notify("Le paiement est encore en attente de confirmation. Ton panier est conservé.");
      }
  }

  async function resumePendingPayment(orderId:string) {
    if(!user || paymentLock.current || paymentStatusBusy) return;
    const pending=load<{orderId:string;userId:string}|null>("pending-payment-order",null);
    if(pending?.userId!==clientId(user)||pending.orderId!==orderId) return;
    paymentLock.current=true;setPaymentStatusBusy(true);
    try {
      let result=await checkPaymentStatus(orderId,clientId(user));
      if(result.status==="PAYMENT_PENDING") result=await simulatePaymentSuccess(orderId,clientId(user));
      handlePaymentResult(result);
    } catch(error) { notify(error instanceof Error?error.message:"Impossible de reprendre le paiement. Ton panier est conservé."); }
    finally { paymentLock.current=false;setPaymentStatusBusy(false); }
  }

  async function calculatePartnerDiscount() {
    if (!user) {
      notify("Connecte-toi pour utiliser tes avantages partenaires.");
      return;
    }
    if (!discountOffer?.eligible || !discountOffer.couponCode) {
      setDiscountError("Termine un challenge pour obtenir une remise.");
      return;
    }
    const amount = Number(discountSubtotal);
    if (!Number.isFinite(amount) || amount <= 0) {
      setDiscountError("Saisis un montant de panier valide.");
      return;
    }
    setDiscountBusy(true);
    setDiscountError("");
    setDiscountQuote(null);
    try {
      const quote = await quotePartnerDiscount(clientId(user), amount, discountOffer.couponCode);
      setDiscountQuote(quote);
    } catch (error) {
      setDiscountError(error instanceof Error ? error.message : "La remise n'a pas pu être calculée.");
    } finally {
      setDiscountBusy(false);
    }
  }

  async function saveProfile() {
    const updated = normalizeProfile({ name: draftName, style, colors, budget });
    if (!user) {
      notify("Tes préférences sont enregistrées sur cet appareil. Crée ton espace pour les retrouver partout.");
      return;
    }
    setSavingProfile(true);
    try {
      const profile = await updateProfile(user.id, {
        fullName: updated.name,
        email: user.email,
        stylePreference: updated.style,
        favoriteColors: updated.colors,
        budget: updated.budget,
      });
      applyRemoteProfile(profile);
      notify("Tes préférences sont à jour. Faisons place à l’inspiration !");
    } catch {
      notify("Ton profil n’a pas pu être enregistré. Réessaie dans un instant.");
    } finally {
      setSavingProfile(false);
    }
  }
  function logout() {
    sessionStorage.removeItem("glow-client-token");
    setCart([]);
    setUser(null);
    setExclusiveMode("NONE");
    setDiscountQuote(null);
    setDraftName("");
    setFavorites(load("guest-favorites", []));
    setFeedbackIds({});
    setRatings((previous) =>
      Object.fromEntries(Object.entries(previous).filter(([key]) => !key.startsWith("product-"))),
    );
    go("login");
    notify("Tu es déconnectée. À très vite !");
  }

  function renderProductCard({ product }: { product: Product }) {
    const isFavorite = favorites.includes(product.id);
    const promoCoupon = promoCouponForProduct(product.id);
    const promoQuote = productPromoQuotes[product.id];
    return (
      <article className="product-card" key={product.id}>
        <button
          className={`favorite-button ${isFavorite ? "is-saved" : ""}`}
          onClick={() => toggleFavorite(product.id)}
          aria-label={`${isFavorite ? "Retirer" : "Ajouter"} ${product.name} ${isFavorite ? "des" : "aux"} favoris`}
        >
          <Icon name="heart" size={18} />
        </button>
        <button
          className={`product-photo photo-${product.category}`}
          onClick={() => openProductDetail(product)}
          aria-label={`Découvrir ${product.name}`}
        >
          <ProductImage product={product} loading="lazy" />
          {product.id === 1 && <span className="photo-label">Coup de cœur</span>}
          {promoCoupon && <span className="product-promo-badge">−{promoCoupon.discountPercent} %</span>}
        </button>
        <div className="product-info">
          <div className="product-category">{product.category}</div>
          <button className="product-name" onClick={() => openProductDetail(product)}>
            {product.name}
          </button>
          <p>{product.desc}</p>
          <div className="product-store">
            <Icon name="bag" size={13} />
            <span>Boutique : <strong>{productPartnerName(product)}</strong></span>
          </div>
          <div className="product-price">
            <strong>
              {promoQuote ? (
                <>
                  <del>{product.price.toFixed(2)} DT</del>
                  <span className="discounted-price">{promoQuote.finalAmount.toFixed(2)} <small>DT</small></span>
                </>
              ) : (<> {product.price} <small>DT</small> </>)}
            </strong>
            <div className="color-dots">
              {product.colors.map((color) => (
                <span key={color} style={{ background: color }} />
              ))}
            </div>
          </div>
          {promoCoupon && <small className="product-promo-copy">Code {promoCoupon.couponCode} · −{promoCoupon.discountPercent} % sur une unité</small>}
          <button
            className={`stock-button ${stock[product.id] === "Stock inconnu" || stock[product.id] === "Épuisé" ? "unknown" : ""}`}
            onClick={() => verifyStock(product)}
            disabled={stockLoading.includes(product.id)}
          >
            <span className="status-dot" />
            {stockLoading.includes(product.id)
              ? "Vérification en cours…"
              : stock[product.id] || "Vérifier la disponibilité"}
            <Icon name="refresh" size={11} />
          </button>
          <button
            className="add-cart-button"
            type="button"
            onClick={() => void addToCart(product)}
            disabled={cartBusyProducts.includes(product.id)}
          >
            <Icon name="bag" size={16} />
            {cartBusyProducts.includes(product.id) ? "Ajout…" : "Ajouter au panier"}
          </button>
        </div>
      </article>
    );
  }
  function renderRating({ id }: { id: string }) {
    return (
      <div className="rating">
        <span>Ton avis</span>
        {[1, 2, 3, 4, 5].map((value) => (
          <button
            key={value}
            className={(ratings[id] || 0) >= value ? "rated" : ""}
            aria-label={`Noter ${value} sur 5`}
            onClick={() => rate(id, value)}
          >
            <Icon name="star" size={17} />
          </button>
        ))}
        {ratings[id] ? <small>{ratings[id]}/5</small> : null}
      </div>
    );
  }
  function renderLookCard({ look, rank }: { look: Look; rank?: number }) {
    return (
      <article className="look-card" key={look.id}>
        <div className={`look-image look-${look.id}`}>
          <img src={look.image} alt={`Inspiration ${look.title}`} loading="lazy" />
          <span className="look-rank">{rank ? `0${rank} · Pour toi` : look.style}</span>
          <button
            className={`favorite-button ${saved.some((x) => x.id === look.id) ? "is-saved" : ""}`}
            onClick={() => saveLook(look)}
            aria-label={`Sauvegarder ${look.title}`}
          >
            <Icon name="heart" size={19} />
          </button>
        </div>
        <div className="look-info">
          <div className="look-title">
            <h3>{look.title}</h3>
            <strong>
              {total(look, catalog)} <small>DT</small>
            </strong>
          </div>
          <p>{look.desc}</p>
          <div className="tags">
            <span>{look.occasion}</span>
            <span>{look.color}</span>
          </div>
          <button
            className="text-link"
            onClick={() => {
              setFeatured(look);
              setGenerated(true);
              setPlanStock(null);
              go("looks");
              window.scrollTo({ top: 0 });
            }}
          >
            Découvrir les pièces <Icon name="arrow" size={15} />
          </button>
          {renderRating({ id: look.id })}
        </div>
      </article>
    );
  }
  function renderPlanner() {
    return (
      <section className="panel planner-panel">
        <div className="panel-heading">
          <div className="heading-icon">
            <Icon name="sparkles" size={19} />
          </div>
          <div>
            <h3>Et si on créait ton prochain look ?</h3>
            <p>Quelques envies, une inspiration qui te ressemble.</p>
          </div>
        </div>
        <div className="planner-fields">
          <label>
            Pour quelle occasion ?
            <select value={occasion} onChange={(e) => setOccasion(e.target.value)}>
              {occasions.map((item) => (
                <option key={item}>{item}</option>
              ))}
            </select>
          </label>
          <label>
            Ton envie du moment
            <select value={style} onChange={(e) => setStyle(e.target.value)}>
              {styles.map((item) => (
                <option key={item}>{item}</option>
              ))}
            </select>
          </label>
        </div>
        <div className="exclusive-mode-panel">
          <label htmlFor="exclusive-look-mode">Tes privilèges Glow</label>
          <select
            id="exclusive-look-mode"
            value={exclusiveMode}
            onChange={(event) => setExclusiveMode(event.target.value as typeof exclusiveMode)}
            disabled={!user || benefitsLoading}
          >
            <option value="NONE">Look personnalisé classique</option>
            {userBenefits?.privileges.includes("BEIGE_SIGNATURE_THEME") && (
              <option value="BEIGE_SIGNATURE">Signature beige · badge Icône beige</option>
            )}
            {userBenefits?.privileges.includes("CREATIVE_STUDIO") && (
              <>
                <option value="CREATIVE_PASTEL">Studio créatif · Pastel layering</option>
                <option value="CREATIVE_CONTRAST">Studio créatif · Contrastes</option>
                <option value="CREATIVE_MIX">Studio créatif · Mix & Match</option>
              </>
            )}
          </select>
          <p>
            {!user
              ? "Connecte-toi pour conserver et utiliser tes privilèges."
              : exclusiveMode === "BEIGE_SIGNATURE"
                ? "Ton badge Icône beige active une sélection priorisant les tons beige et neutres."
                : exclusiveMode.startsWith("CREATIVE_")
                  ? "Ton badge Styliste créative active une palette et un classement d'inspiration exclusifs."
                  : "Les modes exclusifs apparaissent ici dès que tu gagnes les badges correspondants."}
          </p>
          {!user && <button type="button" className="text-link" onClick={() => go("login")}>Se connecter</button>}
          {user && !userBenefits?.privileges.some((privilege) => ["BEIGE_SIGNATURE_THEME", "CREATIVE_STUDIO"].includes(privilege)) && (
            <button type="button" className="text-link" onClick={() => go("challenges")}>Découvrir les badges à gagner <Icon name="arrow" size={13} /></button>
          )}
        </div>
        <div className="budget-label">
          <label htmlFor="look-budget">Ton budget, en toute liberté</label>
          <strong>
            {budget} <small>DT</small>
          </strong>
        </div>
        <input
          aria-label="Budget du look"
          id="look-budget"
          className="budget-range"
          type="range"
          min="150"
          max={maxLookBudget}
          step="1"
          value={Math.min(budget, maxLookBudget)}
          onChange={(e) => setBudget(Number(e.target.value))}
          style={{
            "--range": `${maxLookBudget > 150
              ? Math.max(0, Math.min(100, ((budget - 150) / (maxLookBudget - 150)) * 100))
              : 100}%`,
          } as React.CSSProperties}
        />
        <div className="range-limits">
          <span>150 DT</span>
          <span>{maxLookBudget} DT</span>
        </div>
        <button className="button primary full" onClick={generate} disabled={generating}>
          <Icon name={generating ? "refresh" : "sparkles"} size={16} />
          {generating ? "Composition de ton look…" : "Générer mon inspiration"}
          <Icon name="arrow" size={16} />
        </button>
        <p className="form-note">
          <Icon name="shield" size={12} /> Adapté à ton profil, ton style et ton budget
        </p>
      </section>
    );
  }
  function renderSuggestion() {
    return (
      <section className="panel suggestion-panel">
        <div className="suggestion-top">
          <span className="eyebrow">TA DOSE D’INSPIRATION</span>
          <span className="small-pill">
            <span />
            {generated ? "Juste pour toi" : "Sélection du jour"}
          </span>
        </div>
        <div className="suggestion-content">
          <div className="suggestion-img">
            <ProductImage src={featured.image} alt={featured.title} category="Hijabs" />
            <span>
              <Icon name="sparkles" size={13} />
              {featured.style}
            </span>
          </div>
          <div className="suggestion-copy">
            <h3>{featured.title}</h3>
            <p>{featured.desc}</p>
            <div className="tags">
              <span>{featured.occasion.split(" / ")[0]}</span>
              <span>{featured.color}</span>
            </div>
            <ul className="look-pieces" aria-label="Les pièces du look">
              {featured.ids
                .map(productById)
                .filter((product): product is Product => !!product)
                .map((product) => (
                  <li key={product.id}>
                    <button type="button" onClick={() => openProductDetail(product)}>
                      <ProductImage product={product} loading="lazy" />
                      <span>
                        <strong>{product.name}</strong>
                        <small>{product.price} DT</small>
                      </span>
                      <Icon name="chevron" size={13} />
                    </button>
                  </li>
                ))}
            </ul>
            <strong className="suggestion-price">
              {total(featured, catalog)}{" "}
              <small>
                DT <span>le look complet</span>
              </small>
            </strong>
            <div className="available">
              <span className="status-dot" />
              {planStock === "verified"
                ? "Stock vérifié auprès de la boutique partenaire"
                : planStock === "partial"
                  ? "Stock à confirmer pour certaines pièces"
                  : generated
                    ? "Sélection Glow · disponibilité à vérifier"
                    : "Disponibilité à vérifier"}
            </div>
          </div>
        </div>
        <button
          className={`button soft full ${saved.some((x) => x.id === featured.id) ? "saved-button" : ""}`}
          onClick={() => saveLook(featured)}
        >
          <Icon name="heart" size={16} />
          {saved.some((x) => x.id === featured.id)
            ? "Enregistré dans ma collection"
            : "Garder ce look dans ma collection"}
        </button>
      </section>
    );
  }
  const filteredProducts = listProducts({ category, search, sort, partner: filterPartner, maxPrice: maxPrice.trim() !== "" && Number.isFinite(Number(maxPrice)) ? Math.max(0, Number(maxPrice)) : undefined }, catalog);
  const catalogPageSize = 30;
  const currentCatalogPage = Math.min(catalogPage, Math.max(1, Math.ceil(filteredProducts.length / catalogPageSize)));
  const pagedCatalogProducts = filteredProducts.slice((currentCatalogPage - 1) * catalogPageSize, currentCatalogPage * catalogPageSize);
  const routineProducts = selectedRoutine.flatMap((id) => {
    const product = catalog.find((item) => item.id === id);
    return product && isSkincareProduct(product) ? [product] : [];
  });
  const skinProducts = catalog.filter(isSkincareProduct);
  const makeupProducts = catalog.filter((product) => {
    const category = String(product.category || "").trim().toLowerCase();
    const code = String(product.code || "").trim().toUpperCase();

    const isMakeup =
      category === "makeup" ||
      category === "maquillage" ||
      code === "MAKEUP";

    return isMakeup &&
      (makeupFilter === "Tout" || makeupZone(product) === makeupFilter);
  });
  const currentSkinPage = Math.min(skinPage, Math.max(1, Math.ceil(skinProducts.length / catalogPageSize)));
  const currentMakeupPage = Math.min(makeupPage, Math.max(1, Math.ceil(makeupProducts.length / catalogPageSize)));
  const pagedSkinProducts = skinProducts.slice((currentSkinPage - 1) * catalogPageSize, currentSkinPage * catalogPageSize);
  const pagedMakeupProducts = makeupProducts.slice((currentMakeupPage - 1) * catalogPageSize, currentMakeupPage * catalogPageSize);
  const visibleStockIds = (page === "catalog" ? pagedCatalogProducts :
      page === "skincare" ? pagedSkinProducts : page === "makeup" ? pagedMakeupProducts : [])
    .map((product) => product.id).join(",");
  useEffect(() => {
    if (!catalogOnline || !visibleStockIds) return;
    let cancelled = false;
    const ids = visibleStockIds.split(",").map(Number);
    async function loadVisibleStock() {
      for (let index = 0; index < ids.length && !cancelled; index += 3) {
        const results = await Promise.all(ids.slice(index, index + 3).map(async (id) => {
          try { return await checkAvailability(id); } catch { return null; }
        }));
        if (cancelled) return;
        setStock((previous) => ({
          ...previous,
          ...Object.fromEntries(results.filter((item): item is NonNullable<typeof item> => item !== null).map((item) => [item.productId, item.label])),
        }));
      }
    }
    void loadVisibleStock();
    return () => { cancelled = true; };
  }, [page, catalogOnline, visibleStockIds]);
  const cartItems = cart
    .map((line) => ({ ...line, product: catalog.find((product) => product.id === line.productId) }))
    .filter((line): line is CartLine & { product: Product } => !!line.product);
  const cartCount = cartItems.reduce((sum, line) => sum + line.quantity, 0);
  const cartSubtotal = cartItems.reduce((sum, line) => sum + line.product.price * line.quantity, 0);
  const cartPromoSavings = cartItems.reduce((sum, line) => sum + (cartPromoQuotes[line.product.id]?.discountAmount || 0), 0);
  const cartFinalTotal = Math.max(0, cartSubtotal - cartPromoSavings);

  useEffect(() => {
    if (!user || !userBenefits?.promoCoupons?.length || !cartItems.length) {
      setCartPromoQuotes({});
      return;
    }
    let cancelled = false;
    void Promise.all(cartItems.map(async (line) => {
      const coupon = promoCouponForProduct(line.product.id);
      if (!coupon) return null;
      try {
        const quote = await quoteProductCoupon(clientId(user), line.product.id, line.quantity, coupon.couponCode);
        return [line.product.id, quote] as const;
      } catch {
        return null;
      }
    })).then((results) => {
      if (cancelled) return;
      const next: Record<number, ProductDiscountQuote> = {};
      results.forEach((item) => { if (item) next[item[0]] = item[1]; });
      setCartPromoQuotes(next);
    });
    return () => { cancelled = true; };
  }, [cart, catalog, user?.id, userBenefits?.promoCoupons]);

  // Après le retour du paiement virtuel, le serveur vérifie la transaction avant de vider le panier.
  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    const returnedOrderId = params.get("glowPaymentReturn") || params.get("glowPaymentFailed");
    if (!returnedOrderId || !user) return;
    const pending = load<{ orderId: string; userId: string } | null>("pending-payment-order", null);
    if (pending && (pending.orderId !== returnedOrderId || pending.userId !== clientId(user))) return;
    void verifyOrderPayment(returnedOrderId, false).finally(() => {
      navigatePath(pagePath("cart"), true);
    });
  }, [user?.id]);

  const favoriteCount = useMemo(() => favorites.length + saved.length, [favorites, saved]);

  if (route.notFound) return <main className="auth-page"><h1>Page introuvable</h1><p>Cette adresse ne correspond à aucune page Glow.</p><button className="button primary" onClick={() => go("home")}>Retour à l’accueil</button></main>;

  if (page === "backoffice") {
    return <Backoffice route={route} onExit={() => go("home")} onLogin={() => navigatePath(`${pagePath("login")}?retour=${encodeURIComponent(route.path)}`, true)} />;
  }

  if (page === "login" || page === "signup") {
    return (
      <AuthPage
        key={page}
        mode={page}
        onModeChange={go}
        onGuest={() => go("home")}
        onBackoffice={(role) => {
          setUser(null); setCart([]);
          const target = resolveRoute(new URLSearchParams(location.search).get("retour") || "/");
          navigatePath(target.role === role && allowedTab(role, target.tab || "products") ? target.path : staffPath(role), true);
        }}
        onComplete={(profile, created) => {
          setUser({ id: profile.id, name: profile.fullName, email: profile.email });
          setDraftName(profile.fullName);
          applyRemoteProfile(profile);
          go("home");
          notify(
            created
              ? `Bienvenue ${profile.fullName}, ton espace Glow est prêt.`
              : `Heureuses de te revoir, ${profile.fullName} !`,
          );
        }}
        preferences={prefs}
        catalogOnline={catalogOnline}
      />
    );
  }

  return (
    <div className="app-shell">
      {menu && (
        <button
          className="menu-overlay"
          aria-label="Fermer le menu"
          onClick={() => setMenu(false)}
        />
      )}
      <aside className={`sidebar ${menu ? "open" : ""}`}>
        <button
          className="brand"
          onClick={() => go("home")}
          aria-label="Glow et Modest Style, accueil"
        >
          <img
            className="brand-avatar"
            src="/glow-illustration-complete.jpg"
            alt="Illustration complète Glow et Modest"
            width={1024}
            height={1024}
          />
          <span className="brand-text">
            <strong>
              glow<em>&</em>
            </strong>
            <strong>modest</strong>
            <small>STYLE THAT FEELS LIKE YOU</small>
          </span>
        </button>
        <span className="nav-caption">TON UNIVERS</span>
        <nav className="main-nav" aria-label="Navigation principale">
          {nav.map((item) => (
            <button
              key={item.page}
              className={`nav-item ${page === item.page ? "active" : ""}`}
              onClick={() => go(item.page)}
            >
              <Icon name={item.icon} size={19} />
              <span>{item.label}</span>
              {page === item.page && <span className="active-dot" />}
              {item.page === "looks" && saved.length > 0 && (
                <span className="nav-count">{saved.length}</span>
              )}
            </button>
          ))}
        </nav>
        <span className="nav-caption space-caption">RIEN QU’À TOI</span>
        <nav className="main-nav">
          <button
            className={`nav-item ${page === "favorites" ? "active" : ""}`}
            onClick={() => go("favorites")}
          >
            <Icon name="heart" size={19} />
            <span>Mes favoris</span>
            {favoriteCount > 0 && (
              <span className="nav-count">{favoriteCount}</span>
            )}
          </button>
          <button
            className={`nav-item ${page === "profile" ? "active" : ""}`}
            onClick={() => go("profile")}
          >
            <Icon name="user" size={19} />
            <span>Mon profil</span>
          </button>
          {user ? (
            <button className="nav-item" onClick={logout}>
              <Icon name="lock" size={19} />
              <span>Me déconnecter</span>
            </button>
          ) : (
            <>
              <button className="nav-item" onClick={() => go("login")}>
                <Icon name="lock" size={19} />
                <span>Se connecter</span>
              </button>
              <button className="nav-item" onClick={() => go("signup")}>
                <Icon name="plus" size={19} />
                <span>Créer mon espace</span>
              </button>
            </>
          )}
        </nav>
        <div className="sidebar-bottom">
          <div className="manifesto">
            <Icon name="sparkles" size={22} />
            <h3>
              Ta beauté.
              <br />
              Tes règles.
            </h3>
            <p>
              Le plus beau des styles,
              <br />
              c’est celui qui te ressemble.
            </p>
            <span className="manifesto-flower">
              <Icon name="flower" size={85} />
            </span>
          </div>
          <button className="sidebar-profile" onClick={() => go("profile")}>
            <span className="avatar">{initial}</span>
            <span>
              <strong>{name || "Bienvenue"}</strong>
              <small>{user ? user.email : "Exploration libre · sans compte"}</small>
            </span>
            <Icon name="chevron" size={15} />
          </button>
        </div>
      </aside>
      <div className="main-shell">
        <header className="topbar">
          <div className="breadcrumbs">
            <button
              className="mobile-menu icon-button"
              aria-label="Ouvrir le menu"
              onClick={() => setMenu(true)}
            >
              <Icon name="menu" />
            </button>
            <span>Mon espace</span>
            <Icon name="chevron" size={12} />
            <strong>{titles[page]}</strong>
          </div>
          <div className="topbar-actions">
            <label className="global-search">
              <Icon name="search" size={16} />
              <input
                value={search}
                placeholder="Une envie, un produit..."
                aria-label="Rechercher un produit"
                onChange={(e) => {
                  setSearch(e.target.value);
                  setCategory("Tout");
                  if (page !== "catalog") go("catalog");
                }}
              />
              <span>⌕</span>
            </label>
            <span className="topbar-divider" />
            <button className={`cart-topbar-button ${page === "cart" ? "active" : ""}`} onClick={() => go("cart")} aria-label={`Mon panier, ${cartCount} article(s)`}>
              <Icon name="bag" size={18} />
              <span>Panier</span>
              <strong>{cartCount}</strong>
            </button>
            {!user && (
              <button className="button soft topbar-login" onClick={() => go("login")}>
                <Icon name="user" size={15} /> Se connecter
              </button>
            )}
            <button
              className="icon-button top-heart"
              onClick={() => go("favorites")}
              aria-label="Mes favoris"
            >
              <Icon name="heart" size={20} />
              {favoriteCount > 0 && <i />}
            </button>
            {user && <AccountMenu name={user.name} onProfile={()=>go("profile")} onLogout={logout}/>}
          </div>
        </header>
        <main>
          <IntelligentFeatures
            page={page}
            name={name}
            userId={clientId(user)}
            catalog={catalog}
            profile={{
              style,
              colors,
              occasion,
              budget,
              categories: ["Hijabs", "Vêtements", "Skincare", "Makeup"],
            }}
            onApplyProfile={(preferences) => {
              const updated = normalizeProfile({ name, ...preferences });
              setPrefs({
                style: updated.style,
                colors: updated.colors,
                budget: updated.budget,
                occasion: preferences.occasion,
              });
              if (user)
                updateProfile(user.id, {
                  fullName: user.name,
                  email: user.email,
                  stylePreference: updated.style,
                  favoriteColors: updated.colors,
                  budget: updated.budget,
                }).catch(() => notify("Ton profil n’a pas pu être mis à jour."));
            }}
            onViewProduct={openProductDetail}
          />
          {page === "home" && (
            <>
              <div className="welcome">
                <div>
                  <div className="eyebrow">UN NOUVEAU JOUR, UNE NOUVELLE INSPIRATION</div>
                  <h1>
                    Bonjour{name ? ` ${name}` : ""}, <span>prête à rayonner ?</span>
                    <Icon name="sparkles" size={26} />
                  </h1>
                  <p>Un peu de douceur, beaucoup de toi. Bienvenue dans ton univers.</p>
                </div>
                <span className="welcome-note">
                  <span className="status-dot" /> Ton espace, à ton rythme
                </span>
              </div>
              <section className="hero">
                <img
                  className="hero-photo"
                  src="/glow-editorial.png"
                  alt="Élégance modeste, hijab taupe et blouse crème"
                />
                <div className="hero-shade" />
                <div className="hero-copy">
                  <span className="hero-eyebrow">
                    <span /> BEAUTÉ, MODE & CONFIANCE
                  </span>
                  <h2>
                    Ton style.
                    <br />
                    Ta douceur.
                    <br />
                    <em>Ton glow.</em>
                    <span className="hero-spark">
                      <Icon name="sparkles" size={30} />
                    </span>
                  </h2>
                  <p>
                    Des looks modestes et des rituels beauté
                    <br className="desktop-break" /> pensés pour la femme que tu es.
                  </p>
                  <button
                    className="button primary"
                    onClick={() => {
                      go("looks");
                    }}
                  >
                    <Icon name="sparkles" size={16} /> Je crée mon prochain look{" "}
                    <Icon name="arrow" size={17} />
                  </button>
                  <div className="hero-bottom">
                    <span className="tiny-line" /> Unique. Naturelle. Pleinement toi.
                  </div>
                </div>
                <div className="hero-float">
                  <span className="float-icon">
                    <Icon name="flower" size={23} />
                  </span>
                  <span>
                    <strong>Modest is beautiful.</strong>
                    <small>Et toi aussi, à ta façon.</small>
                  </span>
                </div>
                <span className="hero-edition">THE EVERYDAY GLOW EDIT · 01</span>
              </section>
              <div className="stats-grid">
                <button className="stat-card" onClick={() => go("looks")}>
                  <span className="stat-icon pink">
                    <Icon name="hanger" size={23} />
                  </span>
                  <span>
                    <strong>{String(saved.length).padStart(2, "0")}</strong>
                    <small>Looks dans ma collection</small>
                  </span>
                  <Icon name="chevron" size={16} />
                </button>
                <button className="stat-card" onClick={() => go("favorites")}>
                  <span className="stat-icon lavender">
                    <Icon name="heart" size={23} />
                  </span>
                  <span>
                    <strong>{String(favorites.length).padStart(2, "0")}</strong>
                    <small>Petits coups de cœur</small>
                  </span>
                  <Icon name="chevron" size={16} />
                </button>
                <button className="stat-card" onClick={() => go("skincare")}>
                  <span className="stat-icon sage">
                    <Icon name="drop" size={23} />
                  </span>
                  <span>
                    <strong>
                      {checked.morning.length}
                      <em> / 4</em>
                    </strong>
                    <small>Étapes de ma routine du matin</small>
                  </span>
                  <span className="mini-progress">
                    <svg viewBox="0 0 36 36">
                      <circle cx="18" cy="18" r="15" />
                      <circle
                        cx="18"
                        cy="18"
                        r="15"
                        strokeDasharray={`${(checked.morning.length / 4) * 94.25} 94.25`}
                      />
                    </svg>
                    <Icon name="leaf" size={14} />
                  </span>
                </button>
              </div>
              <SmartDiscover onNavigate={go} />
              <div className="planner-grid">
                {renderPlanner()}
                {renderSuggestion()}
              </div>
              <SectionHeader
                title="À chaque envie, son univers"
                subtitle="Explore, inspire-toi, et trouve ce qui te fait du bien."
                action="Explorer le catalogue"
                onAction={() => {
                  setCategory("Tout");
                  go("catalog");
                }}
              />
              <div className="category-grid">
                {categories.map((item, index) => (
                  <button
                    className={`category-card category-${index}`}
                    key={item.name}
                    onClick={() => {
                      setCategory(item.name);
                      setSearch("");
                      go("catalog");
                    }}
                  >
                    <img src={item.img} alt="" loading="lazy" />
                    <div className="category-shade" />
                    <div className="category-content">
                      <span className="category-icon">
                        <Icon name={item.icon} size={20} />
                      </span>
                      <div>
                        <h3>{item.name === "Vêtements" ? "Modest wear" : item.name}</h3>
                        <p>{item.desc}</p>
                      </div>
                      <Icon name="arrow" size={20} />
                    </div>
                  </button>
                ))}
              </div>
              <SectionHeader
                title="On a pensé à toi"
                subtitle="De jolis essentiels pour compléter ton quotidien."
                action="Tout découvrir"
                onAction={() => {
                  setCategory("Tout");
                  go("catalog");
                }}
                badge="LA SÉLECTION GLOW"
              />
              <div className="product-grid">
                {catalog.slice(0, 4).map((product) => renderProductCard({ product }))}
              </div>
              <div className="quote-strip">
                <Icon name="flower" size={27} />
                <p>« La plus belle façon de briller, c’est de rester soi-même. »</p>
                <span>THE GLOW PHILOSOPHY</span>
              </div>
            </>
          )}
          {page === "looks" && (
            <>
              <PageHeading
                eyebrow="TON STYLE, TA SIGNATURE"
                title="Le studio de tes envies"
                description="Une occasion, une palette, une envie. Composons un look qui ne ressemble qu’à toi."
              />
              {userBenefits?.privileges.includes("CREATIVE_STUDIO") && (
                <section className="creative-studio-panel">
                  <div>
                    <span className="eyebrow">BADGE STYLISTE CRÉATIVE · DÉBLOQUÉ</span>
                    <h2>Ton atelier d’inspirations exclusives</h2>
                    <p>Choisis une direction créative : le Planner vérifiera ton badge et adaptera le classement.</p>
                  </div>
                  <div className="creative-template-grid">
                    <button type="button" onClick={() => { setExclusiveMode("CREATIVE_PASTEL"); window.scrollTo({ top: 0, behavior: "smooth" }); }}>
                      <Icon name="flower" size={23} /><strong>Pastel layering</strong><span>Superpositions douces et nuances pastel</span>
                    </button>
                    <button type="button" onClick={() => { setExclusiveMode("CREATIVE_CONTRAST"); window.scrollTo({ top: 0, behavior: "smooth" }); }}>
                      <Icon name="contrast" size={23} /><strong>Contrastes</strong><span>Associations affirmées et contrastées</span>
                    </button>
                    <button type="button" onClick={() => { setExclusiveMode("CREATIVE_MIX"); window.scrollTo({ top: 0, behavior: "smooth" }); }}>
                      <Icon name="sparkles" size={23} /><strong>Mix & Match</strong><span>Mélange de tons neutres, pastel et contrastés</span>
                    </button>
                  </div>
                </section>
              )}
              <div className="planner-grid">
                {renderPlanner()}
                {renderSuggestion()}
              </div>
              {generated && (
                <section className="result-section" ref={resultRef}>
                  <SectionHeader
                    title={`Les pièces de « ${featured.title} »`}
                    subtitle={`Un total de ${total(featured, catalog)} DT · ${featured.ids.length} pièces du catalogue`}
                  />
                  <div className="product-grid">
                    {featured.ids
                      .map(productById)
                      .filter((product): product is Product => !!product)
                      .map((product) => renderProductCard({ product }))}
                  </div>
                </section>
              )}
              <SectionHeader
                title="Ma collection"
                subtitle={
                  saved.length
                    ? `${saved.length} inspiration${saved.length > 1 ? "s" : ""} à retrouver au fil de tes envies.`
                    : "Un petit écrin pour tes plus belles inspirations."
                }
              />
              {saved.length ? (
                <div className="looks-grid">{saved.map((look) => renderLookCard({ look }))}</div>
              ) : (
                <EmptyState
                  icon="hanger"
                  title="Ta collection commence ici"
                  text="Garde les looks que tu aimes en touchant le cœur de ta suggestion."
                />
              )}
              <SectionHeader
                title="D’autres façons de rayonner"
                subtitle="Alternatives classées selon ton style, tes couleurs et ton occasion."
                badge="RECOMMANDATIONS POUR TOI"
              />
              <div className="looks-grid">
                {rankedLooks()
                  .map((look, index) => renderLookCard({ look, rank: index + 1 }))}
              </div>
              {rankedLooks().length === 0 && (
                <EmptyState
                  icon="search"
                  title="D’autres inspirations bientôt"
                  text="Il n’y a pas encore d’autres tenues disponibles pour ces préférences."
                />
              )}
            </>
          )}
          {page === "catalog" && (
            <>
              <PageHeading
                eyebrow="LES JOLIS ESSENTIELS"
                title="Un catalogue, mille envies"
                description="Des matières douces, des soins choisis et des détails qui changent tout."
              />
              <div className="catalog-banner">
                <Icon name="flower" size={30} />
                <div>
                  <h3>Choisis avec le cœur. Compose à ta façon.</h3>
                  <p>
                    {catalog.length} essentiels mode & beauté · Prix en dinars tunisiens, stock
                    vérifiable en direct auprès des boutiques partenaires.
                  </p>
                </div>
                <span className="small-pill">SÉLECTION GLOW</span>
              </div>
              {user && (
                <section className="partner-discount-panel">
                  <div className="partner-discount-copy">
                    <span className="eyebrow">MODEST PARTNER STORE</span>
                    <h2>{discountOffer?.eligible ? `Ton avantage partenaire : -${discountOffer.discountPercent}%` : "Gagne un tampon promo avec Glow Challenges"}</h2>
                    <p>
                      {discountOffer?.message || "Termine un challenge pour obtenir un code promo sur ton panier."}
                      {discountOffer?.eligible && ` Code : ${discountOffer.couponCode}.` + (discountOffer.minimumSubtotal > 0 ? ` Minimum ${discountOffer.minimumSubtotal} DT.` : "") + (discountOffer.maximumDiscount !== null ? ` Remise plafonnée à ${discountOffer.maximumDiscount} DT.` : "")}
                    </p>
                    {discountOffer?.eligible && <small className="partner-discount-disclaimer">Applique ton code promo lors de la finalisation de la commande.</small>}
                  </div>
                  {discountOffer?.eligible ? (
                    <div className="partner-discount-calculator">
                      <label htmlFor="partner-subtotal">Montant du panier (DT)</label>
                      <input id="partner-subtotal" type="number" min="0.01" step="0.01" value={discountSubtotal} onChange={(event) => setDiscountSubtotal(event.target.value)} />
                      <button className="button primary" type="button" onClick={() => void calculatePartnerDiscount()} disabled={discountBusy}>
                        {discountBusy ? "Calcul…" : "Appliquer mon coupon"}
                      </button>
                      {discountQuote && (
                        <div className="partner-discount-result" role="status">
                          <span>Panier : {discountQuote.subtotal.toFixed(2)} DT</span>
                          <span>Remise : −{discountQuote.discountAmount.toFixed(2)} DT</span>
                          <strong>Total après remise : {discountQuote.finalAmount.toFixed(2)} DT</strong>
                        </div>
                      )}
                      {discountError && <p className="field-error" role="alert">{discountError}</p>}
                    </div>
                  ) : (
                    <button className="button soft" type="button" onClick={() => go("challenges")}>Gagner le badge <Icon name="arrow" size={14} /></button>
                  )}
                </section>
              )}
              <div className="catalog-toolbar">
                <label className="catalog-search">
                  <Icon name="search" size={18} />
                  <input
                    value={search}
                    onChange={(e) => { setSearch(e.target.value); setCatalogPage(1); }}
                    placeholder="Rechercher un hijab, un soin, une couleur..."
                    aria-label="Rechercher dans le catalogue"
                  />
                  {search && (
                    <button aria-label="Effacer la recherche" onClick={() => { setSearch(""); setCatalogPage(1); }}>
                      <Icon name="close" size={16} />
                    </button>
                  )}
                </label>
                <button ref={filterButton} type="button" className={`catalog-filter-button ${filtersOpen || sort !== "recommended" || filterPartner || maxPrice !== "" ? "is-active" : ""}`} aria-label="Filtres et tri" title="Filtres et tri" aria-expanded={filtersOpen} aria-controls="catalog-filter-panel" onClick={() => setFiltersOpen(v => !v)}>
                  <Icon name="sliders" size={22} />
                </button>
              </div>
              {filtersOpen && <section id="catalog-filter-panel" className="catalog-filter-panel" aria-label="Filtres et tri">
                <label>Trier par<select value={sort} onChange={e => { setSort(e.target.value); setCatalogPage(1); }}>
                  <option value="recommended">Par défaut</option><option value="asc">Prix croissant</option><option value="desc">Prix décroissant</option><option value="az">Nom : A à Z</option><option value="za">Nom : Z à A</option>
                </select></label>
                <label>Boutique partenaire<select value={filterPartner} onChange={e => { setFilterPartner(e.target.value); setCatalogPage(1); }}>
                  <option value="">Toutes les boutiques</option>
                  {[...new Set(catalog.map(productPartnerName))].sort((a,b)=>a.localeCompare(b,"fr")).map(name => <option key={name} value={name}>{name}</option>)}
                </select></label>
                <label>Prix maximum (DT)<input type="number" min="0" step="0.01" placeholder="Sans limite" value={maxPrice} onChange={e => { setMaxPrice(e.target.value); setCatalogPage(1); }} /></label>
                <div className="catalog-filter-actions"><button type="button" className="button soft" onClick={() => { setSort("recommended"); setFilterPartner(""); setMaxPrice(""); setCatalogPage(1); }}>Réinitialiser</button><button type="button" className="button primary" onClick={() => { setFiltersOpen(false); filterButton.current?.focus(); }}>Terminer</button></div>
              </section>}
              <div className="filters">
                {["Tout", ...categories.map((item) => item.name), "Accessoires"].map((item) => (
                  <button
                    key={item}
                    className={category === item ? "active" : ""}
                    onClick={() => { setCategory(item); setCatalogPage(1); }}
                  >
                    {item}
                  </button>
                ))}
                <span>{filteredProducts.length} produits</span>
              </div>
              {filteredProducts.length ? (
                <div className="product-grid">
                  {pagedCatalogProducts.map((product) => renderProductCard({ product }))}
                </div>
              ) : (
                <EmptyState
                  icon="search"
                  title="Aucun petit trésor pour l’instant"
                  text="Essaie un autre mot-clé ou une autre catégorie."
                  action="Réinitialiser les filtres"
                  onAction={() => {
                    setSearch("");
                    setCategory("Tout");
                    setFilterPartner(""); setMaxPrice(""); setSort("recommended"); setCatalogPage(1);
                  }}
                />
              )}
              <Pagination page={currentCatalogPage} total={filteredProducts.length} pageSize={catalogPageSize} onChange={setCatalogPage} className="catalog-pagination" />
            </>
          )}
          {page === "skincare" && (
            <>
              <PageHeading
                eyebrow="UN RENDEZ-VOUS AVEC TOI"
                title="La douceur d’un rituel"
                description="Prends quelques minutes pour toi. Ta peau et ton esprit te diront merci."
              />
              <div className="routine-layout">
                <section className="panel routine-panel">
                  <div className="routine-head">
                    <span className="stat-icon sage">
                      <Icon name={period === "morning" ? "sun" : "moon"} size={27} />
                    </span>
                    <div>
                      <h2>Mon rituel du {period === "morning" ? "matin" : "soir"}</h2>
                      <p>Quatre petites étapes, un grand moment pour toi.</p>
                    </div>
                  </div>
                  <div className="segmented">
                    {(["morning", "evening"] as const).map((item) => (
                      <button
                        key={item}
                        className={period === item ? "active" : ""}
                        onClick={() => setPeriod(item)}
                      >
                        <Icon name={item === "morning" ? "sun" : "moon"} size={16} />
                        {item === "morning" ? "Bonjour, douceur" : "Bonsoir, sérénité"}
                      </button>
                    ))}
                  </div>
                  <div className="routine-progress-label">
                    <span>Ton moment de bien-être</span>
                    <strong>{checked[period].length} / 4 étapes</strong>
                  </div>
                  <div className="routine-progress">
                    <span style={{ width: `${(checked[period].length / 4) * 100}%` }} />
                  </div>
                  <div className="routine-steps">
                    {planRoutine(period).map(({ title, description: desc, icon }, index) => (
                      <button
                        className={`routine-step ${checked[period].includes(index) ? "complete" : ""}`}
                        key={title}
                        onClick={() =>
                          setChecked({
                            ...checked,
                            [period]: checked[period].includes(index)
                              ? checked[period].filter((x) => x !== index)
                              : [...checked[period], index],
                          })
                        }
                      >
                        <span className="step-number">0{index + 1}</span>
                        <span className="step-icon">
                          <Icon name={icon} size={22} />
                        </span>
                        <span>
                          <strong>{title}</strong>
                          <small>{desc}</small>
                        </span>
                        <span className="step-check">
                          {checked[period].includes(index) && <Icon name="check" size={15} />}
                        </span>
                      </button>
                    ))}
                    {routineProducts.map((product, index) => (
                      <div
                        className="routine-step routine-product-step"
                        key={`routine-product-${product.id}`}
                      >
                        <span className="step-number">
                          {String(planRoutine(period).length + index + 1).padStart(2, "0")}
                        </span>

                        <span className="step-icon routine-product-photo">
                          <img src={product.image} alt={product.name} />
                        </span>

                        <span>
                          <strong>{product.name}</strong>
                          <small>{product.brand || product.category}</small>
                        </span>

                        <button
                          type="button"
                          className="step-check routine-product-remove"
                          aria-label={`Retirer ${product.name} de ma routine`}
                          onClick={() => {
                            setSelectedRoutine((previous) =>
                              previous.filter((id) => id !== product.id)
                            );
                            notify(`${product.name} retiré de ta routine.`);
                          }}
                        >
                          ×
                        </button>
                      </div>
                    ))}

                  </div>
                  {checked[period].length === 4 && (
                    <p className="completion-message">
                      <Icon name="check" size={16} /> Ton rituel est terminé. Savoure ce moment !
                    </p>
                  )}

                </section>
                <aside className="routine-editorial">
                  <img src={images.skincare} alt="Des soins pour un rituel tout en douceur" />
                  <div>
                    <span className="eyebrow">SLOW DOWN & GLOW</span>
                    <h2>
                      Prendre soin de soi
                      <br />
                      n’est pas un luxe.
                    </h2>
                    <p>
                      C’est une jolie façon de se dire :<br />
                      je compte, moi aussi.
                    </p>
                  </div>
                </aside>
              </div>
              <div className="info-note">
                <Icon name="info" size={18} />
                <p>
                  Ces suggestions cosmétiques ne remplacent pas un avis professionnel. Adapte les
                  produits à ta peau et introduis-les progressivement.
                </p>
              </div>
              <SectionHeader
                title="Les alliés de ton rituel"
                subtitle="Une sélection de soins à découvrir en douceur."
              />
              <div className="product-grid">
                {pagedSkinProducts.map((product) => renderProductCard({ product }))}
              </div>
              <Pagination page={currentSkinPage} total={skinProducts.length} pageSize={catalogPageSize} onChange={setSkinPage} className="catalog-pagination" />
              <OpenBeautyShowcase
                terms="serum hydratant"
                title="Inspirations de la communauté"
                subtitle="Des soins référencés sur Open Beauty Facts, pour comparer les compositions."
                fallback={images.serum}
                onAnalyze={() => go("scanner")}
              />
            </>
          )}
          {page === "makeup" && (
            <>
              <PageHeading
                eyebrow="A LITTLE MAKEUP, A LOT OF YOU"
                title="Ton éclat, simplement"
                description="Un teint frais, une touche de rose. Juste ce qu’il faut pour te sentir toi."
              />
              <div className="makeup-editorial">
                <img src={images.makeup} alt="Une palette de maquillage naturel" />
                <div>
                  <span className="eyebrow">THE SOFT GLOW EDIT</span>
                  <h2>
                    Moins de filtres.
                    <br />
                    <em>Plus de toi.</em>
                  </h2>
                  <p>
                    Découvre tes essentiels pour un maquillage
                    <br />
                    lumineux, naturel et tout en douceur.
                  </p>
                  <span className="tags">
                    <span>Soft glam</span>
                    <span>Naturel</span>
                    <span>Everyday beauty</span>
                  </span>
                </div>
              </div>
              <div className="filters">
                {["Tout", "Teint", "Yeux", "Lèvres"].map((item) => (
                  <button
                    key={item}
                    className={makeupFilter === item ? "active" : ""}
                    onClick={() => { setMakeupFilter(item); setMakeupPage(1); }}
                  >
                    {item}
                  </button>
                ))}
              </div>
              <div className="product-grid">
                {pagedMakeupProducts.map((product) => renderProductCard({ product }))}
              </div>
              <Pagination page={currentMakeupPage} total={makeupProducts.length} pageSize={catalogPageSize} onChange={setMakeupPage} className="catalog-pagination" />
              <div className="info-note">
                <Icon name="flower" size={21} />
                <p>
                  Le plus joli des makeups ? Celui dans lequel tu te sens bien. Teste toujours un
                  nouveau produit sur une petite zone avant de l’adopter.
                </p>
              </div>
              <OpenBeautyShowcase
                terms="lipstick"
                title="Repérés sur Open Beauty Facts"
                subtitle="Des produits makeup de la base ouverte, avec leurs photos et leur composition."
                fallback={images.makeup}
                onAnalyze={() => go("scanner")}
              />
            </>
          )}
          {page === "cart" && (
            <>
              <PageHeading
                eyebrow="MA SÉLECTION"
                title="Mon panier"
                description="Retrouve ta sélection, ajuste les quantités et finalise tes commandes."
              />
              {cartItems.length === 0 ? (
                <section className="cart-empty-state">
                  <span className="cart-empty-icon"><Icon name="bag" size={30} /></span>
                  <h2>Ton panier est vide</h2>
                  <p>Retrouve tes articles préférés dans le catalogue.</p>
                  <button className="button soft" onClick={() => go("catalog")}>Retour au catalogue</button>
                </section>
              ) : (
                <div className="cart-layout">
                  <section className="cart-lines" aria-label="Articles du panier">
                    {cartItems.map(({ product, quantity }) => (
                      <article className="cart-line" key={product.id}>
                        <button className="cart-line-image" onClick={() => openProductDetail(product)} aria-label={`Voir ${product.name}`}>
                          <ProductImage product={product} loading="lazy" />
                        </button>
                        <div className="cart-line-info">
                          <span className="product-category">{product.category}</span>
                          <button className="cart-line-name" onClick={() => openProductDetail(product)}>{product.name}</button>
                          <small>Boutique : <strong>{productPartnerName(product)}</strong></small>
                          <strong className="cart-line-price">
                            {cartPromoQuotes[product.id] ? (
                              <>
                                <del>{(product.price * quantity).toFixed(2)} DT</del>
                                <span>{cartPromoQuotes[product.id].finalAmount.toFixed(2)} DT</span>
                              </>
                            ) : `${(product.price * quantity).toFixed(2)} DT`}
                          </strong>
                          {cartPromoQuotes[product.id] && promoCouponForProduct(product.id) && <small className="cart-promo-copy">Code {promoCouponForProduct(product.id)?.couponCode} appliqué sur une unité · −{promoCouponForProduct(product.id)?.discountPercent} %</small>}
                          <span className="cart-stock-label">{stock[product.id] || "Stock à confirmer auprès de la boutique"}</span>
                        </div>
                        <div className="cart-line-actions">
                          <div className="quantity-control" aria-label={`Quantité de ${product.name}`}>
                            <button type="button" onClick={() => void changeCartQuantity(product, quantity - 1)} disabled={cartBusyProducts.includes(product.id)} aria-label="Diminuer la quantité">−</button>
                            <span>{quantity}</span>
                            <button type="button" onClick={() => void changeCartQuantity(product, quantity + 1)} disabled={cartBusyProducts.includes(product.id)} aria-label="Augmenter la quantité">+</button>
                          </div>
                          <button className="cart-remove" type="button" onClick={() => removeFromCart(product.id)}>Retirer</button>
                        </div>
                      </article>
                    ))}
                  </section>
                  <aside className="cart-summary">
                    <h2>Résumé de ta sélection</h2>
                    <div><span>Articles</span><strong>{cartCount}</strong></div>
                    <div><span>Sous-total</span><strong>{cartSubtotal.toFixed(2)} DT</strong></div>
                    {cartPromoSavings > 0 && <div><span>Remises Glow Challenges</span><strong>−{cartPromoSavings.toFixed(2)} DT</strong></div>}
                    <div className="cart-final-total"><span>Total après remise</span><strong>{cartFinalTotal.toFixed(2)} DT</strong></div>
                    <p>Le paiement est confirmé sans débit bancaire réel.</p>
                    <button className="button primary full" onClick={() => {
                      if (!user) { notify("Connecte-toi à ton compte client pour payer."); go("login"); return; }
                      if (pendingPaymentOrderId) { void resumePendingPayment(pendingPaymentOrderId); return; }
                      setCheckoutError("");
                      setCheckoutCode(""); setCheckoutQuote(null); setCheckoutOpen(true);
                    }} disabled={checkoutBusy || paymentStatusBusy}>
                      <Icon name="lock" size={15} /> {pendingPaymentOrderId ? "Reprendre le paiement" : "Procéder au paiement"}
                    </button>
                    {pendingPaymentOrderId && user && (
                      <button className="button soft full" onClick={() => void verifyOrderPayment(pendingPaymentOrderId)} disabled={paymentStatusBusy}>
                        {paymentStatusBusy ? "Vérification…" : "Vérifier mon paiement en attente"}
                      </button>
                    )}
                    <button className="button primary full" onClick={() => go("catalog")}>Continuer mes achats</button>
                    <button className="button soft full" onClick={() => { setCart([]); notify("Ton panier a été vidé."); }}>Vider le panier</button>
                  </aside>
                </div>
              )}
            </>
          )}
          {page === "favorites" && (
            <>
              <PageHeading
                eyebrow="TES PETITS COUPS DE CŒUR"
                title="Des envies à garder tout près"
                description="Les looks et les essentiels que tu aimes, réunis dans ton petit écrin personnel."
              />
              <SectionHeader
                title="Mes looks préférés"
                subtitle="Retrouve tes inspirations et partage ton avis avec une note."
              />
              {saved.length ? (
                <div className="looks-grid">{saved.map((look) => renderLookCard({ look }))}</div>
              ) : (
                <EmptyState
                  icon="heart"
                  title="Un écrin prêt à se remplir"
                  text="Un look te plaît ? Ajoute-le à ta collection pour le retrouver ici."
                  action="Trouver mon inspiration"
                  onAction={() => go("looks")}
                />
              )}
              <SectionHeader
                title={`Mes essentiels favoris (${favorites.length})`}
                subtitle="Ces petits détails qui font toute la différence."
              />
              {favorites.length ? (
                <div className="product-grid">
                  {catalog
                    .filter((product) => favorites.includes(product.id))
                    .map((product) => renderProductCard({ product }))}
                </div>
              ) : (
                <EmptyState
                  icon="bag"
                  title="Ton prochain coup de cœur t’attend"
                  text="Touche le cœur d’un produit pour l’ajouter à tes favoris."
                  action="Explorer le catalogue"
                  onAction={() => go("catalog")}
                />
              )}
            </>
          )}
          {page === "profile" && (
            <>
              <PageHeading
                eyebrow="ENCHANTÉES DE TE CONNAÎTRE"
                title="Tout commence par toi"
                description="Dis-nous ce que tu aimes. On s’occupe de trouver l’inspiration qui te ressemble."
              />
              <div className="profile-layout">
                <section className="profile-summary">
                  <div className="profile-avatar">{initial}</div>
                  <h2>{name || "Ton profil Glow"}</h2>
                  <p>
                    {style} · {colors}
                  </p>
                  <span className="small-pill">{user ? "MON PROFIL GLOW" : "SANS COMPTE"}</span>
                  <div className="profile-numbers">
                    <span>
                      <strong>{saved.length}</strong>looks aimés
                    </span>
                    <span>
                      <strong>{favorites.length}</strong>coups de cœur
                    </span>
                  </div>
                  <div className="profile-glow-status">
                    <span className="eyebrow">STATUT GLOW</span>
                    <strong>{userBenefits?.profileStatus || (user ? (benefitsLoading ? "Chargement…" : "Statut indisponible") : "Sans compte")}</strong>
                    <p>{userBenefits ? `${userBenefits.totalPoints} points · ${userBenefits.badges.length}/3 badges` : user ? "Les avantages seront affichés lorsque le service sera disponible." : "Connecte-toi pour gagner et conserver tes badges."}</p>
                    {userBenefits ? (
                      <div className="profile-earned-badges">
                        {[
                          { name: "Beige Icon", label: "Icône beige", icon: "hanger" },
                          { name: "Creative Stylist", label: "Styliste créative", icon: "flower" },
                          { name: "Smart Shopper", label: "Acheteuse avisée", icon: "bag" },
                        ].map((badge) => {
                          const earned = userBenefits.badges.includes(badge.name);
                          return <span key={badge.name} className={earned ? "earned" : "locked"}><Icon name={earned ? badge.icon : "lock"} size={14} />{badge.label}</span>;
                        })}
                      </div>
                    ) : null}
                  </div>
                  <Icon name="flower" size={72} />
                  <p className="profile-quote">
                    Unique, jusque dans
                    <br />
                    les moindres détails.
                  </p>
                </section>
                <form
                  className="panel profile-form"
                  onSubmit={(e) => {
                    e.preventDefault();
                    void saveProfile();
                  }}
                >
                  <h3>Ce qui te ressemble</h3>
                  <p>Ces préférences orientent le classement de tes recommandations.</p>
                  <label>
                    Ton prénom
                    <input
                      value={draftName}
                      onChange={(e) => setDraftName(e.target.value)}
                      maxLength={30}
                      required={!!user}
                      placeholder={user ? undefined : "Crée ton espace pour personnaliser"}
                      disabled={!user}
                    />
                  </label>
                  <label>
                    Ton style de cœur
                    <select value={style} onChange={(e) => setStyle(e.target.value)}>
                      {styles.map((item) => (
                        <option key={item}>{item}</option>
                      ))}
                    </select>
                  </label>
                  <fieldset>
                    <legend>Ta palette préférée</legend>
                    <div className="palette-options">
                      {[
                        { label: "Neutres", colors: ["#e2d6c5", "#b9a58f", "#8b7970"] },
                        { label: "Pastels", colors: ["#ddb7bf", "#c5b7d7", "#b8cdd4"] },
                        { label: "Terre", colors: ["#b27559", "#898b6b", "#bc9d6c"] },
                        { label: "Contrastes", colors: ["#353234", "#f4eee8", "#7b3446"] },
                      ].map((palette) => (
                        <button
                          type="button"
                          key={palette.label}
                          className={colors === palette.label ? "selected" : ""}
                          onClick={() => setColors(palette.label)}
                        >
                          <span>
                            {palette.colors.map((color) => (
                              <i key={color} style={{ background: color }} />
                            ))}
                          </span>
                          {palette.label}
                          {colors === palette.label && <Icon name="check" size={12} />}
                        </button>
                      ))}
                    </div>
                  </fieldset>
                  <label>
                    Ton budget habituel <strong>{budget} DT</strong>
                    <input
                      type="range"
                      min="150"
                      max={maxLookBudget}
                      step="1"
                      value={Math.min(budget, maxLookBudget)}
                      onChange={(e) => setBudget(Number(e.target.value))}
                    />
                  </label>
                  <button className="button primary" type="submit" disabled={savingProfile}>
                    <Icon name="check" size={16} />{" "}
                    {savingProfile ? "Enregistrement…" : "Enregistrer mes préférences"}
                  </button>
                  <div className="info-note">
                    <Icon name="shield" size={16} />
                    <p>
                      {user
                        ? "Tes préférences sont enregistrées dans ton profil Glow et orientent tes recommandations, ton planner de looks et ton assistant."
                        : "Sans compte, tes préférences restent sur cet appareil. Crée ton espace pour les retrouver et générer des looks personnalisés."}
                    </p>
                  </div>
                  {!user && (
                    <button type="button" className="button soft" onClick={() => go("signup")}>
                      <Icon name="plus" size={15} /> Créer mon espace
                    </button>
                  )}
                </form>
              </div>
            </>
          )}
        </main>
      </div>
      {toast && (
        <div className="toast" role="status">
          <span>
            <Icon name="check" size={17} />
          </span>
          {toast}
          <button aria-label="Fermer la notification" onClick={() => setToast("")}>
            <Icon name="close" size={15} />
          </button>
        </div>
      )}
      {page !== "assistant" && (
        <GlowButton
          variant="primary"
          className="glow-assistant-shortcut"
          onClick={() => go("assistant")}
          aria-label="Parler à Glow AI Assistant"
        >
          <Icon name="sparkles" size={20} />
          Parler à Glow
        </GlowButton>
      )}
      {checkoutOpen && (
        <div className="modal-overlay" onClick={() => !checkoutBusy && setCheckoutOpen(false)}>
          <section
            className="checkout-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="checkout-modal-title"
            onClick={(event) => event.stopPropagation()}
          >
            <button className="modal-close icon-button" onClick={() => setCheckoutOpen(false)} disabled={checkoutBusy} aria-label="Fermer le paiement">
              <Icon name="close" />
            </button>
            <span className="eyebrow">PAIEMENT</span>
            <h2 id="checkout-modal-title">Finaliser ma commande</h2>
            <p>Vérifie tes coordonnées de livraison avant de confirmer ta commande. Aucun débit bancaire réel.</p>
            <form onSubmit={(event) => { event.preventDefault(); void beginCheckoutPayment(); }}>
              <label>
                Nom complet
                <input value={user?.name || ""} readOnly aria-label="Nom complet" />
              </label>
              <label>
                Adresse e-mail
                <input type="email" value={user?.email || ""} readOnly aria-label="Adresse e-mail" />
              </label>
              <label>
                Téléphone
                <input value={checkoutPhone} onChange={(event) => setCheckoutPhone(event.target.value)} placeholder="Ex. 22 123 456" autoComplete="tel" required />
              </label>
              <label>
                Adresse de livraison
                <textarea value={checkoutAddress} onChange={(event) => setCheckoutAddress(event.target.value)} placeholder="Adresse, ville, code postal" rows={3} required />
              </label>
              <label>Code promo (facultatif)
                <input value={checkoutCode} maxLength={40} onChange={e=>{setCheckoutCode(e.target.value);setCheckoutQuote(null);setCheckoutError("");}} placeholder="Saisis le code reçu dans Challenges" autoComplete="off" disabled={checkoutQuoteBusy || checkoutBusy} />
              </label>
              <button type="button" className="button soft full" disabled={checkoutQuoteBusy || !checkoutCode.trim() || checkoutBusy} onClick={()=>void applyCheckoutCode()}>{checkoutQuoteBusy ? "Vérification…" : "Appliquer le code"}</button>
              {checkoutQuote && <p>Code appliqué : −{checkoutQuote.discountAmount.toFixed(2)} DT (non cumulable avec les remises produit).</p>}
              <div className="checkout-total"><span>Total à payer</span><strong>{(checkoutQuote?.finalAmount ?? cartFinalTotal).toFixed(2)} DT</strong></div>
              {checkoutError && <p className="checkout-error" role="alert">{checkoutError}</p>}
              <button className="button primary full" type="submit" disabled={checkoutBusy || checkoutQuoteBusy}>
                <Icon name="lock" size={15} /> {checkoutBusy ? "Paiement en cours…" : "Payer"}
              </button>
              <button className="button soft full" type="button" onClick={() => setCheckoutOpen(false)} disabled={checkoutBusy}>Annuler</button>
            </form>
          </section>
        </div>
      )}
      {route.productId !== undefined && !detail && (
        <div className="modal-overlay"><section className="product-modal" role="dialog" aria-modal="true" aria-label="Fiche produit"><div className="modal-info"><h2>{catalogOnline === null ? "Chargement du produit…" : "Produit introuvable ou indisponible"}</h2><button className="button primary" onClick={() => closeDetail(pagePath("catalog"))}>Retour au catalogue</button></div></section></div>
      )}
      {detail && (
        <div className="modal-overlay" onClick={() => closeDetail(pagePath("catalog"))}>
          <section
            className="product-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="product-modal-title"
            onClick={(e) => e.stopPropagation()}
          >
            <button
              autoFocus
              className="modal-close icon-button"
              onClick={() => closeDetail(pagePath("catalog"))}
              aria-label="Fermer la fiche produit"
            >
              <Icon name="close" />
            </button>
            <ProductImage className="modal-image" product={detail} />
            <div className="modal-info">
              <span className="eyebrow">{detail.category}</span>
              <h2 id="product-modal-title">{detail.name}</h2>
              <p>{detail.desc}</p>
              <div className="modal-store-line"><Icon name="bag" size={16} /> Boutique : <strong>{productPartnerName(detail)}</strong></div>
              <strong className="modal-price">
                {productPromoQuotes[detail.id] ? (
                  <>
                    <del>{detail.price.toFixed(2)} DT</del>
                    <span className="discounted-price">{productPromoQuotes[detail.id].finalAmount.toFixed(2)} <small>DT</small></span>
                  </>
                ) : <>{detail.price} <small>DT</small></>}
              </strong>
              {promoCouponForProduct(detail.id) && (
                <div className="product-modal-coupon">
                  <Icon name="gift" size={17} />
                  <span>Code <strong>{promoCouponForProduct(detail.id)?.couponCode}</strong> : −{promoCouponForProduct(detail.id)?.discountPercent} % sur une unité de ce produit.</span>
                </div>
              )}
              <div className={`modal-stock-status ${stock[detail.id] === "Épuisé" || stock[detail.id] === "Stock inconnu" ? "is-uncertain" : ""}`}>
                <span className="status-dot" />
                {stockLoading.includes(detail.id) ? "Vérification du stock partenaire…" : stock[detail.id] || "Stock à vérifier auprès de la boutique"}
              </div>
              <div className="info-note">
                <Icon name="info" size={17} />
                <p>
                  {detail.brand ? `${detail.brand} · ` : ""}Produit proposé par {productPartnerName(detail)}. Aucun achat ni réservation n’est effectué depuis cette fiche.
                </p>
              </div>
              <button className="button primary full" onClick={() => toggleFavorite(detail.id)}>
                <Icon name="heart" size={17} />
                {favorites.includes(detail.id) ? "Retirer des favoris" : "Garder dans mes favoris"}
              </button>
              <button
                className="button soft full"
                onClick={() => void addToCart(detail)}
                disabled={cartBusyProducts.includes(detail.id)}
              >
                <Icon name="bag" size={17} />
                {cartBusyProducts.includes(detail.id) ? "Ajout au panier…" : "Ajouter au panier"}
              </button>
              <button
                className="button outline full"
                onClick={() => verifyStock(detail)}
                disabled={stockLoading.includes(detail.id)}
              >
                <Icon name="bag" size={17} />
                {stockLoading.includes(detail.id)
                  ? "Vérification en cours…"
                  : stock[detail.id] || "Vérifier le stock partenaire"}
              </button>
              {isSkincareProduct(detail) && (
                <button
                  className="button outline full"
                  onClick={() => {
                    setSelectedRoutine((previous) =>
                      previous.includes(detail.id) ? previous : [...previous, detail.id],
                    );
                    notify("Produit ajouté aux essentiels de ta routine.");
                    go("skincare");
                  }}
                >
                  <Icon name="plus" size={16} />
                  Ajouter à ma routine
                </button>
              )}
              {renderRating({ id: `product-${detail.id}` })}
            </div>
          </section>
        </div>
      )}
    </div>
  );
}

function SectionHeader({
  title,
  subtitle,
  action,
  onAction,
  badge,
}: {
  title: string;
  subtitle: string;
  action?: string;
  onAction?: () => void;
  badge?: string;
}) {
  return (
    <div className="section-heading">
      <div>
        <div className="section-title-row">
          <h2>{title}</h2>
          {badge && <span className="section-badge">{badge}</span>}
        </div>
        <p>{subtitle}</p>
      </div>
      {action && (
        <button className="text-link" onClick={onAction}>
          {action}
          <Icon name="arrow" size={15} />
        </button>
      )}
    </div>
  );
}
function PageHeading({
  eyebrow,
  title,
  description,
}: {
  eyebrow: string;
  title: string;
  description: string;
}) {
  return (
    <div className="page-heading">
      <span className="eyebrow">{eyebrow}</span>
      <h1>{title}</h1>
      <p>{description}</p>
    </div>
  );
}
function EmptyState({
  icon,
  title,
  text,
  action,
  onAction,
}: {
  icon: string;
  title: string;
  text: string;
  action?: string;
  onAction?: () => void;
}) {
  return (
    <div className="empty-state">
      <span>
        <Icon name={icon} size={26} />
      </span>
      <h3>{title}</h3>
      <p>{text}</p>
      {action && (
        <button className="button soft" onClick={onAction}>
          {action}
          <Icon name="arrow" size={15} />
        </button>
      )}
    </div>
  );
}
