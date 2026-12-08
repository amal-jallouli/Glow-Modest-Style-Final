/**
 * Profil : normalisation des préférences avant envoi au Profile Service.
 */
export type Profile = { name: string; style: string; colors: string; budget: number };

export const defaultProfile: Profile = {
  name: "",
  style: "Minimaliste chic",
  colors: "Neutres",
  budget: 150,
};

export function normalizeProfile(input: Partial<Profile>): Profile {
  const budget =
    typeof input.budget === "number" && Number.isFinite(input.budget)
      ? input.budget
      : defaultProfile.budget;
  return {
    name: input.name?.trim().slice(0, 30) || defaultProfile.name,
    style: input.style || defaultProfile.style,
    colors: input.colors || defaultProfile.colors,
    budget: Math.max(150, Math.min(400, budget)),
  };
}

export function updateProfile(profile: Profile, changes: Partial<Profile>): Profile {
  return normalizeProfile({ ...profile, ...changes });
}

export function resetProfile(): Profile {
  return { ...defaultProfile };
}
