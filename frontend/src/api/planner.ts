/** Look & Routine Planner (REST) via le Gateway : /api/v1/plans/**. Orchestre Profile, Catalog, Recommendation (gRPC) et Partner Store (SOAP). */
import { json, request } from "./http";

export type PlanAvailability = { status: "AVAILABLE" | "OUT_OF_STOCK" | "UNKNOWN"; quantity?: number | null };
export type PlanLookItem = {
  productId: number;
  name: string;
  category: string;
  brand?: string;
  price: number;
  imageUrl?: string;
  rank: number;
  availability?: PlanAvailability;
};
export type PlanResponse = {
  id: number;
  profileId: number;
  occasion: string;
  budget: number;
  status: "COMPLETE" | "PARTIAL";
  looks: { title: string; description: string; totalPrice: number; withinBudget: boolean; items: PlanLookItem[] }[];
  routines: { type: string; title: string; steps: { order: number; action: string; productName?: string }[] }[];
  warnings: string[];
};

/** Occasions de l'interface → enum Occasion du Planner. */
export const occasionCodes: Record<string, string> = {
  "Quotidien / Campus": "UNIVERSITY",
  "Travail / Stage": "WORK",
  "Sortie entre amies": "CASUAL",
  "Événement spécial": "WEDDING",
};

export const generatePlan = (body: {
  profileId: number;
  occasion: string;
  budget: number;
  style?: string;
  preferredColors?: string[];
  categories?: string[];
  includeRoutine?: boolean;
  /** Privilege requested; Planner verifies the corresponding badge with Glow Challenges. */
  exclusiveMode?: "BEIGE_SIGNATURE" | "CREATIVE_PASTEL" | "CREATIVE_CONTRAST" | "CREATIVE_MIX";
}) => request<PlanResponse>("/api/v1/plans/generate", { method: "POST", body: json(body), timeout: 20000 });
