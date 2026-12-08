import { useEffect, useMemo, useState, type FormEvent } from "react";
import Icon from "../Icon";
import { staffPath, orderPath, allowedTab, navigatePath, closeDetail, type Route, type StaffTab } from "../lib/router";
import AccountMenu from "../components/AccountMenu";
import ActionIcon from "../components/ActionIcon";
import {
  createManagedProduct,
  createPartner,
  uploadCatalogImage,
  deleteManagedProduct,
  listManagedProducts,
  listCatalogMediaAssets,
  listPartners,
  savePartnerAccount,
  staffMe,
  updateManagedProduct,
  updatePartner,
  listManagedUsers,
  setManagedUserActive,
  updateManagedClient,
  createManagedClient,
  listManagedStock,
  saveManagedStock,
  listManagedOrders,
  getManagedOrder, validateManagedOrder, archiveManagedOrder, type ManagedOrderDetail,
  type ManagedOrder,
  type ManagedProduct,
  type CatalogMediaAsset,
  type ManagedStock,
  type ManagedUser,
  type PartnerRecord,
  type StaffUser,
} from "../api/backoffice";
import "./Backoffice.css";
import Pagination from "../components/Pagination";
import AdminChallengeParticipations from "./AdminChallengeParticipations";

type ProductForm = {
  name: string;
  description: string;
  category: string;
  brand: string;
  price: string;
  imageUrl: string;
  partnerSlug: string;
};
type Tab = StaffTab;

const emptyProduct: ProductForm = {
  name: "", description: "", category: "HIJAB", brand: "", price: "", imageUrl: "", partnerSlug: "",
};
const categoryOptions = [
  ["HIJAB", "Hijab"], ["TOP", "Pulls et hauts"], ["BOTTOM", "Pantalons"],
  ["CLOTHING", "Vêtements"], ["BAG", "Sacs"], ["ACCESSORY", "Accessoires"],
  ["DRESS", "Total looks"], ["MAKEUP", "Makeup"], ["SKINCARE", "Skincare"],
];
const seededPartnerNames: Record<string, string> = {
  "lune-modeste": "Lune Modeste",
  "atelier-nova": "Atelier Nova",
  "maison-eclat": "Maison Éclat",
};

function Backoffice({ route, onExit, onLogin }: { route: Route; onExit: () => void; onLogin: () => void }) {
  const [token, setToken] = useState(() => sessionStorage.getItem("glow-backoffice-token") || "");
  const [staff, setStaff] = useState<StaffUser | null>(null);
  const [checking, setChecking] = useState(true);
  const [busy, setBusy] = useState(false);
  const role = staff?.role === "ADMIN" ? "ADMIN" : "PARTNER";
  const tab: Tab = route.role === role && allowedTab(role, route.tab || "products") ? route.tab || "products" : "products";
  const setTab = (next: Tab) => navigatePath(staffPath(role, allowedTab(role, next) ? next : "products"));
  useEffect(() => {
    if (staff && (route.role !== role || !allowedTab(role, route.tab || "products"))) {
      navigatePath(staffPath(role), true);
    }
  }, [staff, role, route.role, route.tab]);
  const [menu, setMenu] = useState(false);
  const [products, setProducts] = useState<ManagedProduct[]>([]);
  const [partners, setPartners] = useState<PartnerRecord[]>([]);
  const [users, setUsers] = useState<ManagedUser[]>([]);
  const [stock, setStock] = useState<ManagedStock[]>([]);
  const [orders, setOrders] = useState<ManagedOrder[]>([]);
  const [orderDetail,setOrderDetail]=useState<ManagedOrderDetail|null>(null);
  const [orderBusy,setOrderBusy]=useState(false);
  const showStaffProfile = route.role === role && route.staffProfile === true;
  const [stockQuery,setStockQuery]=useState("");
  const [stockSort,setStockSort]=useState("name-asc");
  const [stockStatus,setStockStatus]=useState("");
  const [stockCategory,setStockCategory]=useState("");
  const [stockFrom,setStockFrom]=useState("");
  const [stockTo,setStockTo]=useState("");
  const [adminDataError, setAdminDataError] = useState("");
  const [tablePage, setTablePage] = useState(1);
  const pageSize = 15;
  const paged = <T,>(items: T[]) => {const page=Math.min(tablePage,Math.max(1,Math.ceil(items.length/pageSize)));return items.slice((page-1)*pageSize,page*pageSize);};
  const pages = (count: number) => <Pagination page={Math.min(tablePage, Math.max(1, Math.ceil(count / pageSize)))} total={count} pageSize={pageSize} onChange={setTablePage} />;
  const [mediaAssets, setMediaAssets] = useState<CatalogMediaAsset[]>([]);
  const [stockInputs, setStockInputs] = useState<Record<string, string>>({});
  const [loadingData, setLoadingData] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [search, setSearch] = useState("");
  const [editingId, setEditingId] = useState<number | null>(null);
  const [productForm, setProductForm] = useState<ProductForm>(emptyProduct);
  const [showProductForm, setShowProductForm] = useState(false);
  const [partnerForm, setPartnerForm] = useState({ name: "", slug: "", description: "", specialty: "", active: true });
  const [creatingPartner, setCreatingPartner] = useState(false);
  const [showImageForm, setShowImageForm] = useState(false);
  const [imageFile, setImageFile] = useState<File | null>(null);
  const [imageForm, setImageForm] = useState({ label: "", category: "HIJAB", partnerSlug: "" });
  const [editingPartnerSlug, setEditingPartnerSlug] = useState<string | null>(null);
  const [accountPartner, setAccountPartner] = useState<string | null>(null);
  const [accountForm, setAccountForm] = useState({ fullName: "", email: "", password: "" });
  const [creatingClient,setCreatingClient] = useState(false);
  const [editingClientId, setEditingClientId] = useState<number | null>(null);
  const [clientForm, setClientForm] = useState({ fullName: "", email: "", password: "" });

  useEffect(() => {
    let cancelled = false;
    if (!token) { setChecking(false); return; }
    staffMe(token)
      .then((current) => { if (current.role !== "ADMIN" && current.role !== "PARTNER") throw new Error("Accès professionnel requis"); if (!cancelled) setStaff(current); })
      .catch(() => {
        sessionStorage.removeItem("glow-backoffice-token");
        if (!cancelled) { setToken(""); setStaff(null); }
      })
      .finally(() => { if (!cancelled) setChecking(false); });
    return () => { cancelled = true; };
  }, [token]);

  useEffect(() => {
    if (!token || !staff) return;
    let cancelled = false;
    setLoadingData(true);
    setError("");
    const calls = staff.role === "ADMIN"
      ? Promise.all([listManagedProducts(token), listPartners(token), listManagedUsers(token), listManagedStock(token), listCatalogMediaAssets(token)])
        .then(async ([loadedProducts, loadedPartners, loadedUsers, loadedStock, loadedMediaAssets]) => {
          const mismatches = loadedProducts.filter((product) => {
            const existing = loadedStock.find((item) => item.productId === String(product.id));
            return existing && product.partnerSlug && existing.partnerSlug !== product.partnerSlug;
          });
          if (mismatches.length) {
            await Promise.all(mismatches.map((product) => {
              const existing = loadedStock.find((item) => item.productId === String(product.id));
              return existing && product.partnerSlug
                ? saveManagedStock(token, product.id, product.partnerSlug, existing.quantity)
                : Promise.resolve(null);
            }));
          }
          const synchronizedStock = mismatches.length ? await listManagedStock(token) : loadedStock;
          if (cancelled) return;
          setProducts(loadedProducts); setPartners(loadedPartners); setUsers(loadedUsers); setStock(synchronizedStock); setMediaAssets(loadedMediaAssets);
          setStockInputs(Object.fromEntries(synchronizedStock.map((item) => [item.productId, String(item.quantity)])));
        })
      : Promise.all([listManagedProducts(token), listManagedStock(token), listCatalogMediaAssets(token)])
        .then(([loadedProducts, loadedStock, loadedMediaAssets]) => {
          if (cancelled) return;
          setProducts(loadedProducts.filter(p=>p.partnerSlug===staff.partnerSlug)); setStock(loadedStock.filter(p=>p.partnerSlug===staff.partnerSlug)); setMediaAssets(loadedMediaAssets);
          setStockInputs(Object.fromEntries(loadedStock.map((item) => [item.productId, String(item.quantity)])));
        });
    calls.catch((failure) => { if (!cancelled) setError(failure instanceof Error ? failure.message : "Chargement impossible."); })
      .finally(() => { if (!cancelled) setLoadingData(false); });
    return () => { cancelled = true; };
  }, [token, staff]);

  useEffect(() => {
    if (!token || staff?.role !== "ADMIN") return;
    let cancelled = false;
    listManagedOrders(token).then((value) => {
      if (!cancelled) { setOrders(value); setAdminDataError(""); }
    }).catch(() => {
      if (!cancelled) setAdminDataError("Les commandes ne sont pas accessibles. Vérifie le service Commandes.");
    });
    return () => { cancelled = true; };
  }, [token, staff]);

  const isAdmin = staff?.role === "ADMIN";
  const partnerName = staff?.partnerSlug ? (partners.find((item) => item.slug === staff?.partnerSlug)?.name || seededPartnerNames[staff.partnerSlug] || staff.partnerSlug) : "Administration Glow";
  const visibleProducts = useMemo(() => {
    const query = search.trim().toLowerCase();
    if (!query) return products;
    return products.filter((item) => [item.name, item.category, item.brand, item.partnerSlug]
      .some((value) => value?.toLowerCase().includes(query)));
  }, [products, search]);
  const stockByProduct = useMemo(() => new Map(stock.map((item) => [String(item.productId), item] as const)), [stock]);
  // La bibliothèque est partagée : tous les comptes professionnels peuvent choisir
  // n'importe quelle image, quelle que soit sa boutique ou sa catégorie d'origine.
  // Toutes les images du ZIP source sont publiées dans une bibliothèque commune.
  // Le partenaire d'origine et la catégorie sont des métadonnées, jamais des filtres d'accès.
  const availableImageAssets = mediaAssets;
  const visibleImageAssets = useMemo(() => {
    const query = search.trim().toLowerCase();
    if (!query) return mediaAssets;
    return mediaAssets.filter((asset) => [asset.label, asset.originalName, asset.category, asset.partnerSlug]
      .some((value) => value?.toLowerCase().includes(query)));
  }, [mediaAssets, search]);
  const visibleUsers = useMemo(() => users.filter((user) => !search.trim() ||
    [user.fullName, user.email, user.role, user.partnerSlug]
      .some((value) => value?.toLowerCase().includes(search.trim().toLowerCase()))), [users, search]);
  const visibleOrders = useMemo(() => orders.filter((order) => !search.trim() ||
    [order.id, order.customerName, order.email, order.paymentStatus]
      .some((value) => value.toLowerCase().includes(search.trim().toLowerCase()))), [orders, search]);
  const visibleStockProducts = useMemo(() => {
    const queries = [search, stockQuery].map(q=>q.trim().toLowerCase());
    return products.filter(product=>{
      const record=stockByProduct.get(String(product.id));
      const qty=record?.quantity??0;
      const date=record?.updatedAt?.slice(0,10)||"";
      const text=[product.name,product.category,product.partnerSlug,String(product.id)].join(" ").toLowerCase();
      return queries.every(q=>text.includes(q)) && (!stockCategory||product.category===stockCategory)
        && (!stockStatus||(stockStatus==="missing"?!record:!!record&&(stockStatus==="empty"?qty===0:stockStatus==="low"?qty>0&&qty<=5:qty>5)))
        && (!stockFrom||(date!==""&&date>=stockFrom)) && (!stockTo||(date!==""&&date<=stockTo));
    }).sort((a,b)=>{
      const sa=stockByProduct.get(String(a.id)), sb=stockByProduct.get(String(b.id));
      const name=a.name.localeCompare(b.name,"fr");
      if(stockSort==="name-desc")return -name;
      if(stockSort==="date-desc"||stockSort==="date-asc"){
        const da=sa?.updatedAt, db=sb?.updatedAt;
        if(!da||!db)return da?-1:db?1:name;
        return (stockSort==="date-desc"?Date.parse(db)-Date.parse(da):Date.parse(da)-Date.parse(db))||name;
      }
      if(stockSort==="qty-asc")return (sa?.quantity??0)-(sb?.quantity??0)||name;
      if(stockSort==="qty-desc")return (sb?.quantity??0)-(sa?.quantity??0)||name;
      return name;
    });
  }, [products,search,stockQuery,stockCategory,stockStatus,stockSort,stockFrom,stockTo,stockByProduct]);
  useEffect(()=>setTablePage(1),[tab,stockQuery,stockCategory,stockStatus,stockSort,stockFrom,stockTo]);

  const orderId = isAdmin && route.role === "ADMIN" ? route.orderId : undefined;
  useEffect(() => {
    setOrderDetail(null);
    if (!orderId || !token) return;
    let cancelled = false;
    setOrderBusy(true); setAdminDataError("");
    getManagedOrder(token, orderId).then(value => {
      if (!cancelled) setOrderDetail(value);
    }).catch(e => {
      if (!cancelled) setAdminDataError(e instanceof Error ? e.message : "Détails indisponibles.");
    }).finally(() => { if (!cancelled) setOrderBusy(false); });
    return () => { cancelled = true; setOrderBusy(false); };
  }, [orderId, token]);
  function viewOrder(order: ManagedOrder) {
    navigatePath(orderPath(order.id), false, { glowDetail: true });
  }
  async function approveOrder(order:ManagedOrder){
    if(!window.confirm(`Valider administrativement la commande ${order.id.slice(0,8)} ?`))return;
    setOrderBusy(true);setAdminDataError("");
    try {const updated=await validateManagedOrder(token,order.id);setOrders(prev=>prev.map(o=>o.id===updated.id?updated:o));setNotice("Commande validée.");}
    catch(e){setAdminDataError(e instanceof Error?e.message:"Validation impossible.");}
    finally{setOrderBusy(false);}
  }
  async function removeOrder(order:ManagedOrder){
    if(!window.confirm(`Retirer la commande ${order.id.slice(0,8)} de la liste ? L'historique est conservé. Aucun remboursement ni retour de stock automatique.`))return;
    setOrderBusy(true);setAdminDataError("");
    try {await archiveManagedOrder(token,order.id);setOrders(prev=>prev.filter(o=>o.id!==order.id));setNotice("Commande archivée et retirée de la liste.");}
    catch(e){setAdminDataError(e instanceof Error?e.message:"Suppression impossible.");}
    finally{setOrderBusy(false);}
  }

  async function refresh() {
    if (!token || !staff) return;
    if (staff.role === "ADMIN") {
      const [loadedProducts, loadedPartners, loadedUsers, loadedStock, loadedMediaAssets] = await Promise.all([
        listManagedProducts(token), listPartners(token), listManagedUsers(token), listManagedStock(token), listCatalogMediaAssets(token),
      ]);
      const mismatches = loadedProducts.filter((product) => {
        const existing = loadedStock.find((item) => item.productId === String(product.id));
        return existing && product.partnerSlug && existing.partnerSlug !== product.partnerSlug;
      });
      if (mismatches.length) {
        await Promise.all(mismatches.map((product) => {
          const existing = loadedStock.find((item) => item.productId === String(product.id));
          return existing && product.partnerSlug
            ? saveManagedStock(token, product.id, product.partnerSlug, existing.quantity)
            : Promise.resolve(null);
        }));
      }
      const synchronizedStock = mismatches.length ? await listManagedStock(token) : loadedStock;
      setProducts(loadedProducts); setPartners(loadedPartners); setUsers(loadedUsers); setStock(synchronizedStock); setMediaAssets(loadedMediaAssets);
      setStockInputs(Object.fromEntries(synchronizedStock.map((item) => [item.productId, String(item.quantity)])));
    } else {
      const [loadedProducts, loadedStock, loadedMediaAssets] = await Promise.all([listManagedProducts(token), listManagedStock(token), listCatalogMediaAssets(token)]);
      setProducts(loadedProducts.filter(p=>p.partnerSlug===staff.partnerSlug)); setStock(loadedStock.filter(p=>p.partnerSlug===staff.partnerSlug)); setMediaAssets(loadedMediaAssets);
      setStockInputs(Object.fromEntries(loadedStock.map((item) => [item.productId, String(item.quantity)])));
    }
  }

  useEffect(() => {
    if (!checking && !staff) onLogin();
  }, [checking, staff, onLogin]);

  function logout() {
    sessionStorage.removeItem("glow-backoffice-token");
    setToken(""); setStaff(null); setProducts([]); setPartners([]); setUsers([]); setStock([]); setMediaAssets([]);
    setNotice(""); setError(""); setOrders([]);
    onLogin();
  }

  function startCreateProduct() {
    setEditingId(null);
    setProductForm({ ...emptyProduct, partnerSlug: staff?.role === "PARTNER" ? staff.partnerSlug || "" : (partners.find((p) => p.active)?.slug || "") });
    setShowProductForm(true);
  }

  function useImageAsset(asset: CatalogMediaAsset) {
    setEditingId(null);
    setProductForm({
      ...emptyProduct,
      imageUrl: asset.imageUrl,
      partnerSlug: staff?.role === "PARTNER" ? staff.partnerSlug || "" : (partners.find((p) => p.active)?.slug || asset.partnerSlug),
    });
    setShowProductForm(true);
    setTab("products");
    setNotice(`Image « ${asset.label} » sélectionnée. Complète le nom et le prix du produit.`);
  }

  function startEditProduct(product: ManagedProduct) {
    setEditingId(product.id);
    setProductForm({
      name: product.name, description: product.description || "", category: product.category,
      brand: product.brand || "", price: String(product.price), imageUrl: product.imageUrl || "",
      partnerSlug: product.partnerSlug || "",
    });
    setShowProductForm(true);
  }

  async function submitProduct(event: FormEvent) {
    event.preventDefault();
    if (!token || !staff) return;
    setBusy(true); setError(""); setNotice("");
    try {
      const assignedPartner = staff.role === "PARTNER" ? staff.partnerSlug : productForm.partnerSlug;
      const payload = {
        name: productForm.name.trim(), description: productForm.description.trim(), category: productForm.category,
        brand: productForm.brand.trim() || (staff.role === "PARTNER" ? partnerName : "Glow & Modest"),
        price: Number(productForm.price), currency: "TND", imageUrl: productForm.imageUrl.trim() || null,
        partnerSlug: assignedPartner,
      };
      if (!payload.name || !Number.isFinite(payload.price) || payload.price <= 0 || !payload.partnerSlug) {
        throw new Error("Renseigne un nom, un prix valide et une boutique partenaire.");
      }
      const previousStock = editingId === null ? null : stockByProduct.get(String(editingId));
      let saved: ManagedProduct;
      if (editingId === null) saved = await createManagedProduct(token, payload);
      else saved = await updateManagedProduct(token, editingId, payload);
      if (previousStock && previousStock.partnerSlug !== saved.partnerSlug && saved.partnerSlug) {
        await saveManagedStock(token, saved.id, saved.partnerSlug, previousStock.quantity);
      }
      setShowProductForm(false); setEditingId(null); setProductForm(emptyProduct);
      await refresh(); setNotice(editingId === null ? "Produit créé et affecté à sa boutique." : "Produit mis à jour.");
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : "Enregistrement impossible.");
    } finally { setBusy(false); }
  }

  async function removeProduct(product: ManagedProduct) {
    if (!token || !window.confirm(`Supprimer « ${product.name} » ?`)) return;
    setBusy(true); setError("");
    try {
      await deleteManagedProduct(token, product.id);
      await refresh(); setNotice("Produit supprimé du catalogue.");
    } catch (failure) { setError(failure instanceof Error ? failure.message : "Suppression impossible."); }
    finally { setBusy(false); }
  }

  function startPartnerEdit(partner: PartnerRecord) {
    setCreatingPartner(false); setEditingPartnerSlug(partner.slug);
    setPartnerForm({ name: partner.name, slug: partner.slug, description: partner.description || "", specialty: partner.specialty, active: partner.active });
  }

  async function submitPartner(event: FormEvent) {
    event.preventDefault(); if (!token) return;
    setBusy(true); setError("");
    try {
      if (creatingPartner) await createPartner(token, { ...partnerForm });
      else if (editingPartnerSlug) await updatePartner(token, editingPartnerSlug, { ...partnerForm });
      else throw new Error("Sélectionne une boutique à modifier.");
      setCreatingPartner(false);
      setPartnerForm({ name: "", slug: "", description: "", specialty: "", active: true });
      setEditingPartnerSlug(null); await refresh(); setNotice("Partenaire mis à jour.");
    } catch (failure) { setError(failure instanceof Error ? failure.message : "Enregistrement partenaire impossible."); }
    finally { setBusy(false); }
  }

  async function submitImage(event: FormEvent) {
    event.preventDefault(); if (!imageFile || !token) return;
    setBusy(true); setError("");
    try {
      const data = new FormData(); data.append("file", imageFile);
      Object.entries(imageForm).forEach(([key,value]) => data.append(key,value));
      const asset = await uploadCatalogImage(token,data);
      setMediaAssets(previous => [...previous,asset]); setShowImageForm(false); setImageFile(null);
      setNotice("Image ajoutée à la bibliothèque partagée.");
    } catch (failure) { setError(failure instanceof Error ? failure.message : "Import impossible."); }
    finally { setBusy(false); }
  }

  async function submitAccount(event: FormEvent) {
    event.preventDefault(); if (!token || !accountPartner) return;
    setBusy(true); setError("");
    try {
      await savePartnerAccount(token, accountPartner, accountForm);
      setAccountPartner(null); setAccountForm({ fullName: "", email: "", password: "" });
      await refresh(); setNotice("Compte partenaire enregistré. Transmets les identifiants de façon privée.");
    } catch (failure) { setError(failure instanceof Error ? failure.message : "Création du compte impossible."); }
    finally { setBusy(false); }
  }

  function startEditClient(user: ManagedUser) {
    setCreatingClient(false);
    setEditingClientId(user.id);
    setClientForm({ fullName: user.fullName, email: user.email, password: "" });
    setError(""); setNotice("");
  }

  async function submitClientEdit(event: FormEvent) {
    event.preventDefault();
    if (!token || (!creatingClient && editingClientId === null)) return;
    setBusy(true); setError("");
    try {
      if (creatingClient) await createManagedClient(token, clientForm);
      else if (editingClientId !== null) await updateManagedClient(token, editingClientId, {
        fullName: clientForm.fullName.trim(), email: clientForm.email.trim(), password: clientForm.password || undefined,
      });
      setCreatingClient(false); setEditingClientId(null); setClientForm({ fullName: "", email: "", password: "" });
      await refresh(); setNotice("Compte client enregistré.");
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : "Modification du client impossible.");
    } finally { setBusy(false); }
  }

  async function toggleUserStatus(user: ManagedUser) {
    if (!token) return;
    const action = user.active ? "désactiver" : "réactiver";
    if (!window.confirm(`Confirmer la demande de ${action} le compte de ${user.fullName} ?`)) return;
    setBusy(true); setError("");
    try {
      await setManagedUserActive(token, user, !user.active);
      await refresh(); setNotice(`Compte ${user.active ? "désactivé" : "réactivé"}.`);
    } catch (failure) { setError(failure instanceof Error ? failure.message : "Modification du compte impossible."); }
    finally { setBusy(false); }
  }

  async function saveStock(product: ManagedProduct) {
    if (!token || !product.partnerSlug) return;
    const raw = stockInputs[String(product.id)] ?? String(stockByProduct.get(String(product.id))?.quantity ?? 0);
    const quantity = Number(raw);
    if (!Number.isInteger(quantity) || quantity < 0) { setError("La quantité doit être un entier positif ou égal à zéro."); return; }
    setBusy(true); setError("");
    try {
      await saveManagedStock(token, product.id, product.partnerSlug, quantity);
      await refresh(); setNotice(`Stock de « ${product.name} » mis à jour.`);
    } catch (failure) { setError(failure instanceof Error ? failure.message : "Mise à jour du stock impossible."); }
    finally { setBusy(false); }
  }

  if (checking) return <div className="backoffice-loading">Vérification de la session professionnelle…</div>;
  if (!staff) return <div className="backoffice-loading">Redirection vers la connexion…</div>;

  const initial = staff.fullName?.[0]?.toUpperCase() || "G";
  const tabs: { id: Tab; label: string; icon: string; count?: number }[] = [
    { id: "products", label: isAdmin ? "Catalogue produits" : "Mes produits", icon: "hanger", count: products.length },
    { id: "images", label: "Bibliothèque d'images", icon: "image", count: mediaAssets.length },
    ...(isAdmin ? [{ id: "partners" as Tab, label: "Partenaires", icon: "bag", count: partners.length }] : []),
    ...(isAdmin ? [{ id: "users" as Tab, label: "Utilisateurs", icon: "user", count: users.length }] : []),
    { id: "stock", label: isAdmin ? "Gestion du stock" : "Mon stock", icon: "grid", count: stock.length },
    ...(isAdmin ? [{ id: "orders" as Tab, label: "Commandes clients", icon: "bag", count: orders.length }] : []),
    ...(isAdmin ? [{ id: "challenges" as Tab, label: "Suivi des challenges", icon: "sparkles" }] : []),
  ];
  const currentTitle = tabs.find((item) => item.id === tab)?.label || "Espace professionnel";

  return (
    <div className="app-shell backoffice-app-shell">
      {menu && <button className="menu-overlay" aria-label="Fermer le menu" onClick={() => setMenu(false)} />}
      <aside className={`sidebar ${menu ? "open" : ""}`}>
        <button className="brand" onClick={onExit} aria-label="Glow & Modest Style, accueil">
          <img className="brand-avatar" src="/glow-illustration-complete.jpg" alt="Glow & Modest" width={1024} height={1024} />
          <span className="brand-text"><strong>glow<em>&</em></strong><strong>modest</strong><small>STYLE THAT FEELS LIKE YOU</small></span>
        </button>
        <span className="nav-caption">ESPACE PROFESSIONNEL</span>
        <nav className="main-nav" aria-label="Navigation professionnelle">
          {tabs.map((item) => (
            <button key={item.id} className={`nav-item ${tab === item.id ? "active" : ""}`} onClick={() => { setTab(item.id); setTablePage(1); setMenu(false); }}>
              <Icon name={item.icon} size={19} /><span>{item.label}</span>{item.count !== undefined && <span className="nav-count">{item.count}</span>}
              {tab === item.id && <span className="active-dot" />}
            </button>
          ))}
        </nav>
        <span className="nav-caption space-caption">NAVIGATION</span>
        <nav className="main-nav">
          <button className="nav-item" onClick={onExit}><Icon name="home" size={19} /><span>Retour à l'espace client</span></button>
          <button className="nav-item" onClick={logout}><Icon name="lock" size={19} /><span>Déconnexion</span></button>
        </nav>
        <div className="sidebar-bottom">
          <div className="manifesto">
            <Icon name="sparkles" size={22} />
            <h3>Une gestion claire.<br />Un univers Glow.</h3>
            <p>Chaque boutique garde la maîtrise de ses produits et de son stock.</p>
            <span className="manifesto-flower"><Icon name="flower" size={85} /></span>
          </div>
          <div className="sidebar-profile">
            <span className="avatar">{initial}</span>
            <span><strong>{staff.fullName}</strong><small>{isAdmin ? "Administrateur" : partnerName}</small></span>
            <Icon name="chevron" size={15} />
          </div>
        </div>
      </aside>

      <div className="main-shell backoffice-main-shell">
        <header className="topbar">
          <div className="breadcrumbs">
            <button className="mobile-menu icon-button" aria-label="Ouvrir le menu" onClick={() => setMenu(true)}><Icon name="menu" /></button>
            <span>Mon espace</span><Icon name="chevron" size={12} /><strong>{currentTitle}</strong>
          </div>
          <div className="topbar-actions">
            <label className="global-search"><Icon name="search" size={16} /><input value={search} placeholder="Rechercher…" aria-label="Rechercher" onChange={(event) => { setSearch(event.target.value); setTablePage(1); }} /><span>⌕</span></label>
            <span className="topbar-divider" />
            <span className="backoffice-role-pill">{isAdmin ? "ADMIN" : "PARTENAIRE"}</span>
            <AccountMenu name={staff.fullName} onProfile={()=>navigatePath(staffPath(role,"profile"),false,{glowDetail:true})} onLogout={logout}/>
          </div>
        </header>

        <main className="backoffice-main-content">
          <div className="page-heading backoffice-page-heading">
            <span className="eyebrow">TABLEAU DE BORD GLOW</span>
            <h1>{isAdmin ? "Vue d'ensemble" : partnerName}</h1>
            <p>{isAdmin ? "Supervise les produits, les boutiques, les utilisateurs et les stocks." : "Gère uniquement les produits et le stock de ta boutique."}</p>
          </div>

          <div className="backoffice-overview-grid">
            <article className="panel backoffice-overview-card"><span>Produits accessibles</span><strong>{products.length}</strong><small>{isAdmin ? "Dans le catalogue global" : "Rattachés à ta boutique"}</small></article>
            {isAdmin && <article className="panel backoffice-overview-card"><span>Boutiques partenaires</span><strong>{partners.length}</strong><small>Comptes partenaires configurables</small></article>}
            {isAdmin && <article className="panel backoffice-overview-card"><span>Commandes</span><strong>{orders.length}</strong><small>Commandes enregistrées</small></article>}
            {isAdmin && <article className="panel backoffice-overview-card"><span>Utilisateurs</span><strong>{users.length}</strong><small>Clients et comptes professionnels</small></article>}
            <article className="panel backoffice-overview-card"><span>Images disponibles</span><strong>{mediaAssets.length}</strong><small>Bibliothèque partagée sans restriction</small></article>
            <article className="panel backoffice-overview-card"><span>Références de stock</span><strong>{stock.length}</strong><small>{isAdmin ? "Toutes les boutiques" : "Ta boutique uniquement"}</small></article>
          </div>

          {error && <div className="backoffice-error" role="alert">{error}</div>}
          {notice && <div className="backoffice-notice" role="status"><span>{notice}</span><button onClick={() => setNotice("")} aria-label="Fermer">×</button></div>}

          {tab === "images" && <section className="panel backoffice-section">
            <div className="backoffice-section-head">
              <div>
                <span className="eyebrow">BIBLIOTHÈQUE PARTAGÉE</span>
                <h2>Toutes les images ({mediaAssets.length})</h2>
                <p>Les images sont partagées entre les comptes et la galerie client, avec pagination.</p>
              </div>
              {isAdmin && <ActionIcon icon="plus" label="Ajouter une image" onClick={() => { setImageForm({ label: "", category: "HIJAB", partnerSlug: partners.find(p=>p.active)?.slug || "" }); setImageFile(null); setShowImageForm(true); }}/>}
            </div>
            {isAdmin && showImageForm && <form className="backoffice-form panel-soft" onSubmit={submitImage}>
              <div className="backoffice-form-title"><h3>Ajouter une image</h3><button type="button" onClick={()=>setShowImageForm(false)}>Annuler</button></div>
              <div className="backoffice-form-grid">
                <label>Image JPEG ou PNG (4 Mo max)<input type="file" accept="image/jpeg,image/png" required onChange={e=>setImageFile(e.target.files?.[0] || null)} /></label>
                <label>Libellé<input required maxLength={180} value={imageForm.label} onChange={e=>setImageForm({...imageForm,label:e.target.value})}/></label>
                <label>Catégorie<select value={imageForm.category} onChange={e=>setImageForm({...imageForm,category:e.target.value})}>{categoryOptions.map(([code,label])=><option key={code} value={code}>{label}</option>)}</select></label>
                <label>Partenaire<select required value={imageForm.partnerSlug} onChange={e=>setImageForm({...imageForm,partnerSlug:e.target.value})}><option value="">Choisir</option>{partners.filter(p=>p.active).map(p=><option key={p.slug} value={p.slug}>{p.name}</option>)}</select></label>
              </div><button className="button primary" disabled={busy}>Enregistrer</button>
            </form>}
            {loadingData ? <div className="backoffice-empty">Chargement des images…</div> : mediaAssets.length === 0 ? <div className="backoffice-empty">La bibliothèque est indisponible ou vide. Vérifie le service Catalogue.</div> : visibleImageAssets.length === 0 ? <div className="backoffice-empty">Aucune image ne correspond à cette recherche.</div> : <div className="backoffice-media-grid">
              {paged(visibleImageAssets).map((asset) => (
                <article className="backoffice-media-card" key={asset.assetKey}>
                  <div className="backoffice-media-image"><img src={asset.imageUrl} alt={asset.label} loading="lazy" /></div>
                  <div className="backoffice-media-info">
                    <strong>{asset.label}</strong>
                    <span>{partners.find(p=>p.slug===asset.partnerSlug)?.name || seededPartnerNames[asset.partnerSlug] || asset.partnerSlug} · {asset.category}</span>
                    <small title={asset.originalName}>{asset.originalName}</small>
                    <button type="button" className="backoffice-media-use" onClick={() => useImageAsset(asset)}>Utiliser pour un produit</button>
                  </div>
                </article>
              ))}
            </div>}
            {pages(visibleImageAssets.length)}
          </section>}

          {tab === "products" && <section className="panel backoffice-section">
            <div className="backoffice-section-head"><div><span className="eyebrow">CATALOGUE</span><h2>{isAdmin ? "Catalogue produits" : "Mes produits"}</h2><p>{isAdmin ? "Chaque produit doit être affecté à une seule boutique partenaire." : "Tu peux créer et modifier les produits affectés à ta boutique uniquement."}</p></div><ActionIcon icon="plus" label="Ajouter un produit" onClick={startCreateProduct}/></div>
            {showProductForm && <form className="backoffice-form panel-soft" onSubmit={submitProduct}>
              <div className="backoffice-form-title"><h3>{editingId === null ? "Nouveau produit" : `Modifier le produit #${editingId}`}</h3><button type="button" className="icon-button" onClick={() => setShowProductForm(false)} aria-label="Fermer"><Icon name="close" size={15} /></button></div>
              <div className="backoffice-form-grid">
                <label>Nom du produit<input value={productForm.name} onChange={(event) => setProductForm({ ...productForm, name: event.target.value })} maxLength={140} required /></label>
                <label>Catégorie<select value={productForm.category} onChange={(event) => setProductForm({ ...productForm, category: event.target.value })}>{categoryOptions.map(([code, label]) => <option key={code} value={code}>{label}</option>)}</select></label>
                <label>Prix (DT)<input type="number" min="0.01" step="0.01" value={productForm.price} onChange={(event) => setProductForm({ ...productForm, price: event.target.value })} required /></label>
                <label>Marque<input value={productForm.brand} onChange={(event) => setProductForm({ ...productForm, brand: event.target.value })} maxLength={100} /></label>
                <label className="wide">Description<textarea value={productForm.description} onChange={(event) => setProductForm({ ...productForm, description: event.target.value })} maxLength={1500} rows={2} /></label>
                <label className="wide">Choisir une image importée ({availableImageAssets.length} disponibles)
                  <select
                    value={availableImageAssets.some((asset) => asset.imageUrl === productForm.imageUrl) ? productForm.imageUrl : ""}
                    onChange={(event) => setProductForm({ ...productForm, imageUrl: event.target.value })}
                  >
                    <option value="">Sélectionner une image de la bibliothèque…</option>
                    {availableImageAssets.map((asset) => <option key={asset.assetKey} value={asset.imageUrl}>{asset.label} · {asset.category} · {partners.find(p=>p.slug===asset.partnerSlug)?.name || seededPartnerNames[asset.partnerSlug] || asset.partnerSlug} · {asset.originalName}</option>)}
                  </select>
                </label>
                {productForm.imageUrl && <div className="wide backoffice-image-preview"><img src={productForm.imageUrl} alt="Aperçu du produit" /><span>Aperçu de l’image qui sera enregistrée avec le produit.</span></div>}
                <label className="wide">URL de l'image (saisie manuelle)<input value={productForm.imageUrl} onChange={(event) => setProductForm({ ...productForm, imageUrl: event.target.value })} placeholder="/images/partner-catalog/…jpg" maxLength={1000} /></label>
                {isAdmin ? <label>Boutique partenaire<select value={productForm.partnerSlug} onChange={(event) => setProductForm({ ...productForm, partnerSlug: event.target.value })} required><option value="">Choisir une boutique</option>{partners.filter((partner) => partner.active).map((partner) => <option key={partner.slug} value={partner.slug}>{partner.name}</option>)}</select></label> : <label>Boutique partenaire<input value={partnerName} readOnly /></label>}
              </div>
              <div className="backoffice-form-actions"><button type="button" className="button soft" onClick={() => setShowProductForm(false)}>Annuler</button><button className="button primary" disabled={busy}>{busy ? "Enregistrement…" : "Enregistrer le produit"}</button></div>
            </form>}
            {loadingData ? <div className="backoffice-empty">Chargement du catalogue…</div> : visibleProducts.length === 0 ? <div className="backoffice-empty">Aucun produit à afficher.</div> : <div className="backoffice-table-wrap"><table className="backoffice-table"><thead><tr><th>Produit</th><th>Catégorie</th><th>Prix</th><th>Partenaire</th><th>Actions</th></tr></thead><tbody>
              {paged(visibleProducts).map((product) => {
                const assigned = partners.find((partner) => partner.slug === product.partnerSlug)?.name || seededPartnerNames[product.partnerSlug || ""] || product.partnerSlug;
                return <tr key={product.id}>
                  <td><div className="backoffice-product-cell">{product.imageUrl ? <img src={product.imageUrl} alt="" loading="lazy" /> : <span className="backoffice-product-placeholder">G</span>}<div><strong>{product.name}</strong><small>#{product.id} · {product.brand || "Sans marque"}</small></div></div></td>
                  <td>{product.category}</td><td>{Number(product.price).toFixed(2)} DT</td>
                  <td>{assigned ? <span className="backoffice-partner-chip"><Icon name="bag" size={12} />{assigned}</span> : <span className="backoffice-unassigned">Non affecté</span>}</td>
                  <td><div className="backoffice-actions"><ActionIcon icon="edit" label="Modifier le produit" onClick={() => startEditProduct(product)}/><ActionIcon icon="trash" label="Supprimer le produit" danger onClick={() => void removeProduct(product)} disabled={busy}/></div></td>
                </tr>;
              })}
            </tbody></table></div>}
            {pages(visibleProducts.length)}
          </section>}

          {tab === "partners" && isAdmin && <section className="panel backoffice-section">
            <div className="backoffice-section-head"><div><span className="eyebrow">RÉSEAU DE BOUTIQUES</span><h2>Partenaires</h2><p>Chaque partenaire dispose d'un compte et d'un espace isolé pour ses produits et son stock.</p></div><ActionIcon icon="plus" label="Ajouter un partenaire" onClick={()=>{setEditingPartnerSlug(null);setPartnerForm({name:"",slug:"",description:"",specialty:"",active:true});setCreatingPartner(true);}}/></div>
            {(editingPartnerSlug || creatingPartner) && <form className="backoffice-form panel-soft" onSubmit={submitPartner}>
              <div className="backoffice-form-title"><h3>{creatingPartner ? "Nouveau partenaire" : `Modifier ${editingPartnerSlug}`}</h3><button type="button" className="text-link" onClick={() => { setCreatingPartner(false); setEditingPartnerSlug(null); setPartnerForm({ name: "", slug: "", description: "", specialty: "", active: true }); }}>Annuler</button></div>
              <div className="backoffice-form-grid"><label>Nom<input value={partnerForm.name} onChange={(event) => setPartnerForm({ ...partnerForm, name: event.target.value })} required maxLength={120} /></label><label>Identifiant (slug)<input value={partnerForm.slug} readOnly={!creatingPartner} required maxLength={80} pattern="[a-z0-9]+(-[a-z0-9]+)*" onChange={e=>setPartnerForm({...partnerForm,slug:e.target.value})} /></label><label>Spécialité<input value={partnerForm.specialty} onChange={(event) => setPartnerForm({ ...partnerForm, specialty: event.target.value })} required maxLength={80} /></label><label>Description<input value={partnerForm.description} onChange={(event) => setPartnerForm({ ...partnerForm, description: event.target.value })} maxLength={500} /></label><label className="backoffice-checkbox"><input type="checkbox" checked={partnerForm.active} onChange={(event) => setPartnerForm({ ...partnerForm, active: event.target.checked })} /> Boutique active</label></div>
              <div className="backoffice-form-actions"><button className="button primary" disabled={busy}>Enregistrer les changements</button></div>
            </form>}
            <div className="backoffice-partner-grid">{partners.map((partner) => {
              const count = products.filter((product) => product.partnerSlug === partner.slug).length;
              return <article className="backoffice-partner-card panel-soft" key={partner.slug}>
                <div className="backoffice-partner-mark">{partner.name.split(/\s+/).map((part) => part[0]).join("").slice(0, 2).toUpperCase()}</div>
                <div className="backoffice-partner-title"><div><h3>{partner.name}</h3><span>{partner.specialty}</span></div><span className={partner.active ? "status-active" : "status-inactive"}>{partner.active ? "Active" : "Inactive"}</span></div>
                <p>{partner.description}</p>
                <div className="backoffice-partner-metrics"><span><strong>{count}</strong> produits</span><span><strong>{stock.filter((item) => item.partnerSlug === partner.slug).length}</strong> stocks</span></div>
                <div className="backoffice-actions"><ActionIcon icon="edit" label="Modifier le partenaire" onClick={() => startPartnerEdit(partner)}/><ActionIcon icon="lock" label={partner.accountConfigured ? "Modifier l’accès" : "Créer le compte"} onClick={() => { setAccountPartner(partner.slug); setAccountForm({ fullName: "", email: partner.accountEmail || "", password: "" }); }}/></div>
                <div className="backoffice-account-status">{partner.accountConfigured ? `Compte : ${partner.accountEmail}` : "Aucun compte partenaire configuré"}</div>
                {accountPartner === partner.slug && <form className="backoffice-account-form" onSubmit={submitAccount}><label>Nom du responsable<input value={accountForm.fullName} onChange={(event) => setAccountForm({ ...accountForm, fullName: event.target.value })} required /></label><label>E-mail professionnel<input type="email" value={accountForm.email} onChange={(event) => setAccountForm({ ...accountForm, email: event.target.value })} required /></label><label>{partner.accountConfigured ? "Nouveau mot de passe" : "Mot de passe initial"}<input type="password" minLength={12} value={accountForm.password} onChange={(event) => setAccountForm({ ...accountForm, password: event.target.value })} required /></label><small>12 caractères minimum. Le partenaire utilise la page de connexion commune.</small><button className="button primary" disabled={busy}>Enregistrer l'accès</button><button type="button" className="button soft" onClick={() => setAccountPartner(null)}>Annuler</button></form>}
              </article>;
            })}</div>
          </section>}

          {tab === "users" && isAdmin && <section className="panel backoffice-section">
            <div className="backoffice-section-head"><div><span className="eyebrow">COMPTES ET ACCÈS</span><h2>Gestion des utilisateurs</h2><p>Consulte les comptes clients et professionnels. Tu peux suspendre ou réactiver un compte sans supprimer ses données.</p></div><div className="backoffice-actions"><ActionIcon icon="plus" label="Ajouter une cliente" onClick={()=>{setEditingClientId(null);setCreatingClient(true);setClientForm({fullName:"",email:"",password:""});}}/><ActionIcon icon="bag" label="Ajouter un partenaire" onClick={()=>{setTab("partners");setTablePage(1);setEditingPartnerSlug(null);setPartnerForm({name:"",slug:"",description:"",specialty:"",active:true});setCreatingPartner(true);}}/></div></div>
            {(editingClientId !== null || creatingClient) && <form className="backoffice-form panel-soft" onSubmit={submitClientEdit}>
              <div className="backoffice-form-title"><h3>{creatingClient ? "Nouvelle cliente" : `Modifier le profil client #${editingClientId}`}</h3><button type="button" className="text-link" onClick={() => {setCreatingClient(false);setEditingClientId(null);}}>Annuler</button></div>
              <div className="backoffice-form-grid">
                <label>Nom complet<input value={clientForm.fullName} onChange={(event) => setClientForm({ ...clientForm, fullName: event.target.value })} required maxLength={120} /></label>
                <label>Adresse e-mail<input type="email" value={clientForm.email} onChange={(event) => setClientForm({ ...clientForm, email: event.target.value })} required maxLength={160} /></label>
                <label>{creatingClient ? "Mot de passe initial" : "Nouveau mot de passe (facultatif)"}<input required={creatingClient} type="password" value={clientForm.password} onChange={(event) => setClientForm({ ...clientForm, password: event.target.value })} minLength={8} maxLength={72} autoComplete="new-password" placeholder="Laisser vide pour conserver" /></label>
              </div>
              <div className="backoffice-form-actions"><button className="button primary" disabled={busy}>Enregistrer le profil</button></div>
            </form>}
            {loadingData ? <div className="backoffice-empty">Chargement des utilisateurs…</div> : <div className="backoffice-table-wrap"><table className="backoffice-table"><thead><tr><th>Utilisateur</th><th>Type</th><th>Rôle / boutique</th><th>Inscription</th><th>État</th><th>Actions</th></tr></thead><tbody>
              {paged(visibleUsers).map((user) => <tr key={`${user.accountType}-${user.id}`}>
                <td><div className="backoffice-user-cell"><span className="avatar">{user.fullName[0]?.toUpperCase() || "G"}</span><div><strong>{user.fullName}</strong><small>{user.email}</small></div></div></td>
                <td>{user.accountType === "CLIENT" ? "Client" : "Professionnel"}</td>
                <td>{user.role === "ADMIN" ? "Administrateur" : user.role === "PARTNER" ? (partners.find((partner) => partner.slug === user.partnerSlug)?.name || seededPartnerNames[user.partnerSlug || ""] || "Partenaire") : "Client"}</td>
                <td>{user.createdAt ? new Date(user.createdAt).toLocaleDateString("fr-FR") : "—"}</td>
                <td><span className={user.active ? "status-active" : "status-inactive"}>{user.active ? "Actif" : "Désactivé"}</span></td>
                <td><div className="backoffice-actions">
                  {user.accountType === "CLIENT" && <ActionIcon icon="edit" label="Modifier la cliente" onClick={() => startEditClient(user)}/>}
                  {user.role === "PARTNER" && user.partnerSlug && <ActionIcon icon="lock" label="Gérer l’accès" onClick={() => {
                    setTab("partners");
                    setAccountPartner(user.partnerSlug);
                    setAccountForm({ fullName: user.fullName, email: user.email, password: "" });
                  }}/>}
                  <ActionIcon icon={user.active?"lock":"check"} label={user.active ? "Désactiver" : "Réactiver"} disabled={busy || (user.role === "ADMIN" && user.email.toLowerCase() === staff.email.toLowerCase())} onClick={() => void toggleUserStatus(user)}/>
                </div></td>
              </tr>)}
            </tbody></table></div>}
            {pages(visibleUsers.length)}
          </section>}

          {tab === "stock" && <section className="panel backoffice-section">
            <div className="backoffice-section-head"><div><span className="eyebrow">INVENTAIRE</span><h2>{isAdmin ? "Gestion du stock" : "Stock de ma boutique"}</h2><p>{isAdmin ? "L'admin supervise toutes les quantités ; chaque partenaire reste responsable de son propre inventaire." : "Tu es responsable de la quantité disponible pour les produits de ta boutique."}</p></div></div>
            <div className="backoffice-form panel-soft"><div className="backoffice-form-grid">
              <label className="wide">Rechercher un produit<input placeholder="Nom, catégorie, référence…" value={stockQuery} onChange={e=>setStockQuery(e.target.value)}/></label>
              <label>Trier par<select value={stockSort} onChange={e=>setStockSort(e.target.value)}><option value="name-asc">Nom A–Z</option><option value="name-desc">Nom Z–A</option><option value="date-desc">Stock modifié récemment</option><option value="date-asc">Stock modifié anciennement</option><option value="qty-asc">Quantité croissante</option><option value="qty-desc">Quantité décroissante</option></select></label>
              <label>Catégorie<select value={stockCategory} onChange={e=>setStockCategory(e.target.value)}><option value="">Toutes</option>{Array.from(new Set(products.map(p=>p.category))).sort().map(c=><option key={c} value={c}>{categoryOptions.find(([code])=>code===c)?.[1]||c}</option>)}</select></label>
              <label>État<select value={stockStatus} onChange={e=>setStockStatus(e.target.value)}><option value="">Tous</option><option value="available">En stock (&gt;5)</option><option value="low">Stock faible (1–5)</option><option value="empty">Rupture</option><option value="missing">Non initialisé</option></select></label>
              <label>Stock modifié depuis<input type="date" value={stockFrom} onChange={e=>setStockFrom(e.target.value)}/></label><label>Stock modifié jusqu’au<input type="date" value={stockTo} onChange={e=>setStockTo(e.target.value)}/></label>
            </div><div className="backoffice-form-actions"><span>{visibleStockProducts.length} produit(s)</span><ActionIcon icon="refresh" label="Réinitialiser les filtres du stock" onClick={()=>{setStockQuery("");setSearch("");setStockSort("name-asc");setStockCategory("");setStockStatus("");setStockFrom("");setStockTo("");}}/></div></div>
            {stockFrom&&stockTo&&stockFrom>stockTo&&<p className="backoffice-error">La date de début doit précéder la date de fin.</p>}
            {loadingData ? <div className="backoffice-empty">Chargement du stock…</div> : visibleStockProducts.length === 0 ? <div className="backoffice-empty">Aucun produit disponible pour gérer le stock.</div> : <div className="backoffice-table-wrap"><table className="backoffice-table"><thead><tr><th>Produit</th>{isAdmin && <th>Partenaire</th>}<th>Quantité actuelle</th><th>Nouvelle quantité</th><th>État</th><th>Dernière mise à jour</th><th>Action</th></tr></thead><tbody>
              {paged(visibleStockProducts).map((product) => {
                const record = stockByProduct.get(String(product.id));
                const quantity = record?.quantity ?? 0;
                const partnerLabel = partners.find((partner) => partner.slug === product.partnerSlug)?.name || seededPartnerNames[product.partnerSlug || ""] || product.partnerSlug || "Non affecté";
                return <tr key={product.id}>
                  <td><div className="backoffice-product-cell">{product.imageUrl ? <img src={product.imageUrl} alt="" loading="lazy" /> : <span className="backoffice-product-placeholder">G</span>}<div><strong>{product.name}</strong><small>Référence #{product.id}</small></div></div></td>
                  {isAdmin && <td>{partnerLabel}</td>}
                  <td>{record ? quantity : <span className="backoffice-unassigned">Non initialisé</span>}</td>
                  <td><input className="backoffice-quantity-input" type="number" min="0" step="1" value={stockInputs[String(product.id)] ?? String(quantity)} onChange={(event) => setStockInputs((previous) => ({ ...previous, [String(product.id)]: event.target.value }))} /></td>
                  <td><span className={!record ? "backoffice-stock-uninitialized" : quantity === 0 ? "status-inactive" : quantity <= 5 ? "status-low" : "status-active"}>{!record ? "À initialiser" : quantity === 0 ? "Rupture" : quantity <= 5 ? "Stock faible" : "En stock"}</span></td>
                  <td>{record?.updatedAt?new Date(record.updatedAt).toLocaleString("fr-TN"):"—"}</td>
                  <td><ActionIcon icon="check" label="Enregistrer la quantité" disabled={busy || !product.partnerSlug} onClick={() => void saveStock(product)}/></td>
                </tr>;
              })}
            </tbody></table></div>}
            {pages(visibleStockProducts.length)}
          </section>}

          {tab === "orders" && isAdmin && <section className="panel backoffice-section">
            <div className="backoffice-section-head"><div><span className="eyebrow">SUIVI COMMERCIAL</span><h2>Commandes par client</h2><p>Commandes enregistrées, état du paiement et validation administrative.</p></div></div>
            {adminDataError && <p className="backoffice-error">{adminDataError}</p>}
            {orders.length === 0 ? <div className="backoffice-empty">Aucune commande chargée.</div> : <div className="backoffice-table-wrap"><table className="backoffice-table"><thead><tr><th>Commande</th><th>Client</th><th>Contact</th><th>Adresse</th><th>Total</th><th>Paiement</th><th>Validation</th><th>Date</th><th>Actions</th></tr></thead><tbody>
              {paged(visibleOrders).map((order) => <tr key={order.id}><td>{order.id.slice(0, 8)}</td><td>{order.customerName}</td><td>{order.email}<small style={{display:"block"}}>{order.phone}</small></td><td>{order.deliveryAddress}</td><td>{Number(order.totalAmount).toFixed(2)} {order.currency}</td><td>{order.paymentStatus==="PAID"?"Payé":order.paymentStatus}</td><td><span className={order.adminValidatedAt?"status-active":"status-low"}>{order.adminValidatedAt?"Validée":"À valider"}</span></td><td>{order.createdAt ? new Date(order.createdAt).toLocaleString("fr-FR") : "—"}</td><td><div className="backoffice-actions"><ActionIcon icon="eye" label="Détails de la commande" disabled={orderBusy} onClick={()=>void viewOrder(order)}/><ActionIcon icon="check" label="Valider la commande" disabled={orderBusy||!!order.adminValidatedAt||order.paymentStatus!=="PAID"} onClick={()=>void approveOrder(order)}/><ActionIcon icon="trash" label="Supprimer (archiver) la commande" danger disabled={orderBusy} onClick={()=>void removeOrder(order)}/></div></td></tr>)}
            </tbody></table></div>}
            {pages(visibleOrders.length)}
          </section>}

          {tab === "challenges" && isAdmin && <AdminChallengeParticipations token={token} users={users} search={search} />}

          {orderId && !orderDetail && <div className="modal-overlay"><section className="checkout-modal" role="dialog" aria-modal="true"><h2>{orderBusy ? "Chargement de la commande…" : "Détails indisponibles"}</h2>{adminDataError && <p>{adminDataError}</p>}<button className="button primary" onClick={()=>closeDetail(staffPath("ADMIN","orders"))}>Retour aux commandes</button></section></div>}
          {orderId && orderDetail && orderDetail.order.id === orderId && <div className="modal-overlay" onClick={()=>closeDetail(staffPath("ADMIN","orders"))}><section className="checkout-modal backoffice-detail-modal" role="dialog" aria-modal="true" aria-label="Détails de la commande" onClick={e=>e.stopPropagation()}><button className="modal-close icon-button" aria-label="Fermer" onClick={()=>closeDetail(staffPath("ADMIN","orders"))}><Icon name="close"/></button><h2>Commande #{orderDetail.order.id.slice(0,8)}</h2><p>{orderDetail.order.customerName} · {orderDetail.order.email}</p><p>{orderDetail.order.phone} · {orderDetail.order.deliveryAddress}</p><div className="backoffice-table-wrap"><table className="backoffice-table"><thead><tr><th>Produit</th><th>Partenaire</th><th>Qté</th><th>Prix unitaire</th><th>Remise</th></tr></thead><tbody>{orderDetail.items.map((line,i)=><tr key={i}><td>{line.productName} <small>#{line.productId}</small></td><td>{seededPartnerNames[line.partnerSlug]||line.partnerSlug}</td><td>{line.quantity}</td><td>{Number(line.unitPrice).toFixed(2)} DT</td><td>{Number(line.discountAmount).toFixed(2)} DT{line.couponCode&&<small style={{display:"block"}}>{line.couponCode}</small>}</td></tr>)}</tbody></table></div><p>Sous-total : {Number(orderDetail.subtotal).toFixed(2)} DT</p><p>Remise : {Number(orderDetail.discountAmount).toFixed(2)} DT {orderDetail.basketCouponCode?`(${orderDetail.basketCouponCode})`:""}</p><div className="checkout-total"><span>Total</span><strong>{Number(orderDetail.order.totalAmount).toFixed(2)} DT</strong></div><p>Paiement : {orderDetail.order.paymentStatus} · {orderDetail.order.adminValidatedAt?"Validée":"Non validée"}</p></section></div>}
          {showStaffProfile && <div className="modal-overlay" onClick={()=>closeDetail(staffPath(role))}><section className="checkout-modal" role="dialog" aria-modal="true" aria-label="Mon profil" onClick={e=>e.stopPropagation()}><button className="modal-close icon-button" aria-label="Fermer" onClick={()=>closeDetail(staffPath(role))}><Icon name="close"/></button><h2>Mon profil</h2><p><strong>{staff.fullName}</strong></p><p>{staff.email}</p><p>{isAdmin?"Administrateur":`Partenaire · ${partnerName}`}</p></section></div>}
          <footer className="backoffice-footer">Glow & Modest Style · Espace professionnel · Les droits sont contrôlés côté serveur</footer>
        </main>
      </div>
    </div>
  );
}

export default Backoffice;
