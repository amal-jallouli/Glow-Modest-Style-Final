/** Beauty Product Scanner (gRPC) via le Gateway : /api/v1/beauty/**. */
import { postEventStream } from "./http";

export type RemoteIngredientAnalysis = {
  ingredient: string;
  screeningScore: number;
  assessment: string;
  explanation: string;
};

/** Analyse streamée : chaque ingrédient est renvoyé dès qu'il est évalué par le service. */
export function streamIngredientAnalysis(
  body: { barcode?: string; productName?: string; ingredients: string[]; skinType?: string },
  onIngredient: (item: RemoteIngredientAnalysis) => void,
  signal?: AbortSignal,
) {
  return postEventStream<RemoteIngredientAnalysis>("/api/v1/beauty/scan/stream", body, onIngredient, signal);
}
