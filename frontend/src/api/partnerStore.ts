/**
 * Partner Store Service (SOAP) via le Gateway : /api/partners → /ws.
 * Envoie une enveloppe SOAP CheckAvailabilityRequest conforme au WSDL/XSD du partenaire.
 */
import { ApiError, json, request } from "./http";

const NS = "http://glowmodest.com/partner-store";

export type Availability = {
  productId: number;
  status: "available" | "unavailable" | "unknown";
  label: string;
  quantity: number | null;
};

export function soapEnvelope(productId: number, quantity = 1): string {
  return `<?xml version="1.0" encoding="UTF-8"?>
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ps="${NS}">
  <soapenv:Header/>
  <soapenv:Body>
    <ps:CheckAvailabilityRequest>
      <ps:productId>${productId}</ps:productId>
      <ps:requestedQuantity>${quantity}</ps:requestedQuantity>
    </ps:CheckAvailabilityRequest>
  </soapenv:Body>
</soapenv:Envelope>`;
}

const unknown = (productId: number): Availability => ({
  productId,
  status: "unknown",
  label: "Stock inconnu",
  quantity: null,
});

export function availabilityLabel(status: Availability["status"], quantity: number | null) {
  if (status === "available") return `En stock · ${quantity} disponible${quantity === 1 ? "" : "s"}`;
  if (status === "unavailable") return "Épuisé";
  return "Stock inconnu";
}

/** Une panne ou un SOAP Fault donne « Stock inconnu » : jamais de fausse confirmation. */
export async function checkAvailability(productId: number, requestedQuantity = 1): Promise<Availability> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 8000);
  try {
    const response = await fetch("/api/partners", {
      method: "POST",
      headers: { "Content-Type": "text/xml; charset=utf-8", SOAPAction: "" },
      body: soapEnvelope(productId, Math.max(1, Math.floor(requestedQuantity))),
      signal: controller.signal,
    });
    const xml = new DOMParser().parseFromString(await response.text(), "text/xml");
    if (!response.ok || xml.getElementsByTagNameNS("*", "Fault").length) return unknown(productId);
    const read = (name: string) => xml.getElementsByTagNameNS(NS, name)[0]?.textContent ?? null;
    const available = read("available");
    if (available === null) return unknown(productId);
    const quantity = Number(read("availableQuantity") ?? 0);
    const status = available === "true" ? "available" : "unavailable";
    const label = status === "unavailable" && quantity > 0
      ? `${availabilityLabel("available", quantity)} · quantité demandée indisponible`
      : availabilityLabel(status, quantity);
    return { productId, status, quantity, label };
  } catch (error) {
    if (error instanceof ApiError) throw error;
    return unknown(productId);
  } finally {
    clearTimeout(timer);
  }
}


export type PartnerDiscountOffer = {
  eligible: boolean;
  discountPercent: number;
  couponCode: string | null;
  minimumSubtotal: number;
  maximumDiscount: number | null;
  message: string;
};

export type PartnerDiscountQuote = {
  valid: boolean;
  userId: string;
  couponCode: string;
  discountPercent: number;
  subtotal: number;
  discountAmount: number;
  finalAmount: number;
  maximumDiscount: number | null;
  message: string;
};

/** Eligibility is rechecked by Partner Store against Glow Challenges on the server. */
export const getPartnerDiscountOffer = (userId: string) =>
  request<PartnerDiscountOffer>(
    `/api/v1/partner-store/discounts/${encodeURIComponent(userId)}`,
  );

/** Returns a server-calculated basket quote; it does not create a fictitious order/payment. */
export const quotePartnerDiscount = (userId: string, subtotal: number, couponCode: string) =>
  request<PartnerDiscountQuote>("/api/v1/partner-store/discounts/quote", {
    method: "POST",
    body: json({ userId, subtotal, couponCode }),
  });


export type ProductDiscountQuote = {
  valid: boolean;
  userId: string;
  couponCode: string;
  productId: number;
  productName: string;
  partnerSlug: string;
  discountPercent: number;
  quantity: number;
  discountedQuantity: number;
  unitPrice: number;
  subtotal: number;
  discountAmount: number;
  finalAmount: number;
  message: string;
};

/** The Partner Store validates a coupon against the user's persisted Glow Challenges rewards. */
export const quoteProductCoupon = (userId: string, productId: number, quantity: number, couponCode: string) =>
  request<ProductDiscountQuote>("/api/v1/partner-store/discounts/product-quote", {
    method: "POST",
    body: json({ userId, productId, quantity, couponCode }),
  });
