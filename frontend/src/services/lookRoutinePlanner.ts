/**
 * Looks et routines : sélection locale utilisée en repli quand le Planner Service
 * est injoignable, et étapes des rituels skincare.
 */
import { looks, routineSteps, type Look, type Product } from "../data";
import { getProduct } from "./catalogService";
import { normalizeProfile, type Profile } from "./profileService";
import { streamLookAlternatives } from "./recommendationService";

export function planLook(
  input: Profile,
  occasion: string,
  catalog: readonly Product[],
  previousLookId?: string | null,
): { look: Look | null; alternatives: Look[] } {
  const profile = normalizeProfile(input);

  // Garder toutes les propositions complètes, même si leur prix
  // dépasse légèrement le budget.
  const candidates = [...streamLookAlternatives(looks, profile, occasion)]
    .flatMap((look) => {
      const pieces = look.ids.map((id) => getProduct(id, catalog));

      if (!pieces.length || pieces.some((piece) => !piece)) {
        return [];
      }

      const amount = pieces.reduce(
        (sum, piece) => sum + (piece?.price ?? 0),
        0
      );

      if (!Number.isFinite(amount)) return [];

      return [{ look, amount }];
    });

  if (!candidates.length) {
    return { look: null, alternatives: [] };
  }

  // Classer selon l'écart absolu avec le budget.
  candidates.sort((a, b) => {
    const difference =
      Math.abs(a.amount - profile.budget) -
      Math.abs(b.amount - profile.budget);

    if (Math.abs(difference) > 0.001) return difference;

    // Préférer le budget non dépassé en cas d'égalité.
    const budgetDifference =
      Number(a.amount > profile.budget) -
      Number(b.amount > profile.budget);

    if (budgetDifference !== 0) return budgetDifference;

    // Éviter de répéter le précédent look en cas d'égalité exacte.
    if (a.look.id === previousLookId) return 1;
    if (b.look.id === previousLookId) return -1;

    return 0;
  });

  const selected = candidates[0];

  return {
    look: { ...selected.look, occasion },
    alternatives: candidates
      .filter((candidate) => candidate.look.id !== selected.look.id)
      .map((candidate) => candidate.look),
  };
}

export function planRoutine(period: "morning" | "evening") {
  return routineSteps[period].map(([title, description, icon], index) => ({
    step: index + 1,
    title,
    description,
    icon,
  }));
}
