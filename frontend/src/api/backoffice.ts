export type StaffUser = {
  id: number;
  fullName: string;
  email: string;
  role: "ADMIN" | "PARTNER";
  partnerSlug: string | null;
};

export type StaffLogin = {
  token: string;
  expiresAt: string;
  user: StaffUser;
};

export type PartnerRecord = {
  id: number;
  name: string;
  slug: string;
  description: string | null;
  specialty: string;
  active: boolean;
  accountConfigured: boolean;
  accountEmail: string | null;
};

export type ManagedUser = {
  id: number;
  fullName: string;
  email: string;
  accountType: "CLIENT" | "PROFESSIONNEL";
  role: "CLIENT" | "ADMIN" | "PARTNER";
  partnerSlug: string | null;
  active: boolean;
  createdAt: string | null;
};

export type CatalogMediaAsset = {
  id: number;
  assetKey: string;
  label: string;
  originalName: string;
  category: string;
  partnerSlug: string;
  imageUrl: string;
};

export type ManagedStock = {
  productId: string;
  quantity: number;
  storeName: string;
  partnerSlug: string | null;
  updatedAt: string | null;
};

export type ManagedProduct = {
  id: number;
  name: string;
  description: string | null;
  category: string;
  brand: string | null;
  price: number;
  currency: string;
  imageUrl: string | null;
  partnerSlug: string | null;
  createdAt: string;
};

type Page<T> = { content: T[]; totalElements?: number; totalPages?: number; last?: boolean };

async function staffRequest<T>(token: string, path: string, init: RequestInit = {}): Promise<T> {
  const response = await fetch(path, {
    ...init,
    headers: {
      Accept: "application/json",
      ...(typeof init.body === "string" ? { "Content-Type": "application/json" } : {}),
      Authorization: `Bearer ${token}`,
      ...init.headers,
    },
  });
  if (!response.ok) {
    let message = `Erreur ${response.status}`;
    try {
      const body = await response.json();
      message = body.message || body.detail || body.error || message;
    } catch {
      // Réponse non JSON.
    }
    throw new Error(message);
  }
  if (response.status === 204) return undefined as T;
  const text = await response.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

const body = (value: unknown) => JSON.stringify(value);

export async function staffLogin(email: string, password: string): Promise<StaffLogin> {
  const response = await fetch("/api/v1/auth/login", {
    method: "POST",
    headers: { "Content-Type": "application/json", Accept: "application/json" },
    body: body({ email, password }),
  });
  if (!response.ok) {
    let message = "Connexion refusée. Vérifie ton e-mail et ton mot de passe.";
    try {
      const data = await response.json();
      message = data.message || data.detail || message;
    } catch {
      // Réponse non JSON.
    }
    throw new Error(message);
  }
  return response.json() as Promise<StaffLogin>;
}

export const staffMe = (token: string) => staffRequest<StaffUser>(token, "/api/v1/auth/me");
export const listPartners = (token: string) => staffRequest<PartnerRecord[]>(token, "/api/v1/auth/partners");
export const createPartner = (token: string, partner: Omit<PartnerRecord, "id" | "accountConfigured" | "accountEmail">) =>
  staffRequest<PartnerRecord>(token, "/api/v1/auth/partners", { method: "POST", body: body(partner) });
export const updatePartner = (token: string, slug: string, partner: Omit<PartnerRecord, "id" | "accountConfigured" | "accountEmail">) =>
  staffRequest<PartnerRecord>(token, `/api/v1/auth/partners/${encodeURIComponent(slug)}`, { method: "PUT", body: body(partner) });
export const savePartnerAccount = (token: string, slug: string, account: { fullName: string; email: string; password: string }) =>
  staffRequest<PartnerRecord>(token, `/api/v1/auth/partners/${encodeURIComponent(slug)}/account`, { method: "POST", body: body(account) });

export async function listManagedProducts(token: string): Promise<ManagedProduct[]> {
  const all: ManagedProduct[] = [];
  for (let pageNumber = 0; pageNumber < 500; pageNumber++) {
    const page = await staffRequest<Page<ManagedProduct>>(token, `/api/v1/catalog/products?page=${pageNumber}&size=100&sort=id,asc`);
    all.push(...(page.content || []));
    if (page.last === true || (page.totalPages !== undefined && pageNumber + 1 >= page.totalPages) || (page.totalPages === undefined && (page.content || []).length < 100)) break;
  }
  return all;
}

export const createManagedProduct = (token: string, product: Omit<ManagedProduct, "id" | "createdAt">) =>
  staffRequest<ManagedProduct>(token, "/api/v1/catalog/products", { method: "POST", body: body(product) });
export const updateManagedProduct = (token: string, id: number, product: Omit<ManagedProduct, "id" | "createdAt">) =>
  staffRequest<ManagedProduct>(token, `/api/v1/catalog/products/${id}`, { method: "PUT", body: body(product) });
export const deleteManagedProduct = (token: string, id: number) =>
  staffRequest<void>(token, `/api/v1/catalog/products/${id}`, { method: "DELETE" });


export const listManagedUsers = (token: string) =>
  staffRequest<ManagedUser[]>(token, "/api/v1/auth/users");

export const createManagedClient = (token: string, client: {fullName:string;email:string;password:string}) =>
  staffRequest<ManagedUser>(token, "/api/v1/auth/users/clients", {method:"POST", body:body({profile:{fullName:client.fullName,email:client.email,stylePreference:"Minimaliste chic",favoriteColors:"",budget:100},password:client.password})});

export const updateManagedClient = (token: string, id: number, changes: { fullName: string; email: string; password?: string }) =>
  staffRequest<ManagedUser>(token, `/api/v1/auth/users/clients/${id}`, { method: "PUT", body: body(changes) });

export const setManagedUserActive = (token: string, user: ManagedUser, active: boolean) =>
  staffRequest<ManagedUser>(
    token,
    user.accountType === "CLIENT"
      ? `/api/v1/auth/users/clients/${user.id}/status`
      : `/api/v1/auth/users/staff/${user.id}/status`,
    { method: "PATCH", body: body({ active }) },
  );

export async function listCatalogMediaAssets(token: string): Promise<CatalogMediaAsset[]> {
  // La bibliothèque d'images ne doit pas bloquer l'ouverture du backoffice
  // si le service Catalogue ou sa migration média est momentanément indisponible.
  try {
    return await staffRequest<CatalogMediaAsset[]>(token, "/api/v1/catalog/media-assets");
  } catch {
    return [];
  }
}

export const uploadCatalogImage = (token: string, data: FormData) =>
  staffRequest<CatalogMediaAsset>(token, "/api/v1/catalog/media-assets", { method: "POST", body: data });

export const listManagedStock = (token: string) =>
  staffRequest<ManagedStock[]>(token, "/api/v1/stock");

export const saveManagedStock = (token: string, productId: number, partnerSlug: string, quantity: number) =>
  staffRequest<ManagedStock>(token, `/api/v1/stock/${productId}`, {
    method: "PUT",
    body: body({ quantity, partnerSlug }),
  });

export type ManagedOrder = {
  id: string;
  userId: string;
  customerName: string;
  email: string;
  phone: string;
  deliveryAddress: string;
  totalAmount: number;
  currency: string;
  paymentStatus: string;
  createdAt: string;
  adminValidatedAt: string | null;
};

/** Consultation réservée au rôle ADMIN, validée sur le serveur. */
export const listManagedOrders = (token: string) =>
  staffRequest<ManagedOrder[]>(token, "/api/v1/partner-store/admin/orders");

export type ManagedOrderDetail = { order: ManagedOrder; subtotal:number; discountAmount:number; basketCouponCode:string|null; items: { productId:number; productName:string; partnerSlug:string; quantity:number; unitPrice:number; discountAmount:number; couponCode:string|null }[] };
export const getManagedOrder = (token:string,id:string) => staffRequest<ManagedOrderDetail>(token, `/api/v1/partner-store/admin/orders/${encodeURIComponent(id)}`);
export const validateManagedOrder = (token:string,id:string) => staffRequest<ManagedOrder>(token, `/api/v1/partner-store/admin/orders/${encodeURIComponent(id)}/validate`, {method:"POST"});
export const archiveManagedOrder = (token:string,id:string) => staffRequest<void>(token, `/api/v1/partner-store/admin/orders/${encodeURIComponent(id)}`, {method:"DELETE"});
