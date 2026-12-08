/**
 * Classement des looks éditoriaux selon le profil (style, occasion, palette).
 */
import { type Look } from "../data";
import type { Profile } from "./profileService";

export function rankLooks(candidates: readonly Look[], profile: Profile, occasion: string): Look[] {
  const score = (look: Look) =>
    (look.style === profile.style ? 5 : 0) +
    (look.occasion === occasion ? 3 : 0) +
    (look.color === profile.colors ? 2 : 0);
  return [...candidates].sort((a, b) => score(b) - score(a));
}

export function* streamLookAlternatives(
  candidates: readonly Look[],
  profile: Profile,
  occasion: string,
): Generator<Look> {
  for (const look of rankLooks(candidates, profile, occasion)) yield look;
}
