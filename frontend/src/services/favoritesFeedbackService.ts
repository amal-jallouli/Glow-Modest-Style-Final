/**
 * Favoris et notes : transformations d'état utilisées par l'interface
 * (la persistance passe par le Favorites & Feedback Service).
 */
import type { Look } from "../data";

export function toggleProductFavorite(favorites: readonly number[], id: number): number[] {
  return favorites.includes(id) ? favorites.filter((item) => item !== id) : [...favorites, id];
}

export function toggleSavedLook(saved: readonly Look[], look: Look): Look[] {
  return saved.some((item) => item.id === look.id)
    ? saved.filter((item) => item.id !== look.id)
    : [...saved, look];
}

export function rateItem(
  ratings: Record<string, number>,
  id: string,
  value: number,
): Record<string, number> {
  if (!Number.isInteger(value) || value < 1 || value > 5)
    throw new Error("La note doit être comprise entre 1 et 5.");
  return { ...ratings, [id]: value };
}
