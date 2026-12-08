/** Paiement virtuel de démonstration : aucune transaction bancaire réelle. */
import { json, request } from "./http";

export type CheckoutPaymentLine = {
  productId: number;
  quantity: number;
  couponCode?: string | null;
};

export type InitiatePaymentInput = {
  userId: string;
  fullName: string;
  email: string;
  phone: string;
  deliveryAddress: string;
  items: CheckoutPaymentLine[];
  promoCode?: string | null;
};

export type PaymentInitResult = {
  orderId: string;
  payUrl: string;
  totalAmount: number;
  currency: "TND";
  message: string;
};

export type PaymentStatus = {
  orderId: string;
  status: "PAYMENT_PENDING" | "PAID" | "PAID_STOCK_REVIEW" | "PAYMENT_FAILED" | "PAYMENT_INIT_FAILED";
  totalAmount: number;
  currency: "TND";
  message: string;
};

const clientHeaders = () => ({ Authorization: `Bearer ${sessionStorage.getItem("glow-client-token") || ""}` });

export const initiatePayment = (input: InitiatePaymentInput) =>
  request<PaymentInitResult>("/api/v1/partner-store/payments/initiate", {
    method: "POST",
    headers: clientHeaders(),
    body: json(input),
    timeout: 25000,
  });

export const checkPaymentStatus = (orderId: string, userId: string) =>
  request<PaymentStatus>(
    `/api/v1/partner-store/payments/${encodeURIComponent(orderId)}/status?userId=${encodeURIComponent(userId)}`,
    { timeout: 20000, headers: clientHeaders() },
  );

/** Confirme la simulation de paiement pour la commande du client connecté. */
export const simulatePaymentSuccess = (orderId: string, userId: string) =>
  request<PaymentStatus>(
    `/api/v1/partner-store/payments/${encodeURIComponent(orderId)}/simulate-success?userId=${encodeURIComponent(userId)}`,
    { method: "POST", body: json({}), timeout: 20000, headers: clientHeaders() },
  );
