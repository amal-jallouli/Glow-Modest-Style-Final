/**
 * Glow Challenges : présentation des défis, badges et récompenses.
 * Les défis, la progression et les points proviennent du Glow Challenges Service.
 */
export type Challenge = {
  id: string;
  title: string;
  description: string;
  category: "Style" | "Beauté" | "Inspiration";
  points: number;
  goal: number;
  unit: string;
  icon: string;
  deadline: string;
  accent: "rose" | "lilac" | "sage";
};

export type ChallengeProgress = {
  challengeId: string;
  progress: number;
  joined: boolean;
  completedAt?: string;
};

export type ChallengeReward = {
  id: string;
  title: string;
  description: string;
  points: number;
  kind: "Thème profil" | "Personnalisation" | "Avantage partenaire";
  icon: string;
};

export const weeklyChallenges: Challenge[] = [
  {
    id: "capsule-neutre",
    title: "Capsule trois nuances",
    description: "Imagine un look modeste harmonieux autour de trois tons neutres.",
    category: "Style",
    points: 40,
    goal: 1,
    unit: "look imaginé",
    icon: "hanger",
    deadline: "Dimanche · 23:59",
    accent: "rose",
  },
  {
    id: "routine-douce",
    title: "Cinq jours de douceur",
    description: "Coche un rituel beauté simple pendant cinq jours.",
    category: "Beauté",
    points: 60,
    goal: 5,
    unit: "jours",
    icon: "drop",
    deadline: "Dimanche · 23:59",
    accent: "sage",
  },
  {
    id: "inspiration-semaine",
    title: "Mon trio d’inspiration",
    description: "Compose une mini sélection de trois inspirations qui te ressemblent.",
    category: "Inspiration",
    points: 80,
    goal: 3,
    unit: "inspirations",
    icon: "sparkles",
    deadline: "Dimanche · 23:59",
    accent: "lilac",
  },
];

export const challengeRewards: ChallengeReward[] = [
  {
    id: "theme-petal",
    title: "Thème Pétale",
    description: "Une décoration de profil rose poudré, présentée dans la vitrine de récompenses.",
    points: 60,
    kind: "Thème profil",
    icon: "flower",
  },
  {
    id: "profile-frame",
    title: "Cadre Glow",
    description: "Un cadre doré autour de ton avatar de profil.",
    points: 110,
    kind: "Personnalisation",
    icon: "sparkles",
  },
  {
    id: "promo-reward",
    title: "Surprise partenaire",
    description: "Une attention exclusive de nos boutiques partenaires, débloquée par tes points.",
    points: 180,
    kind: "Avantage partenaire",
    icon: "gift",
  },
];

export const challengeBadges = [
  { id: "beige-icon", title: "Icône beige", backendName: "Beige Icon", points: 100, icon: "hanger" },
  { id: "creative-stylist", title: "Styliste créative", backendName: "Creative Stylist", points: 80, icon: "flower" },
  { id: "smart-shopper", title: "Acheteuse avisée", backendName: "Smart Shopper", points: 120, icon: "bag" },
] as const;

export function joinChallenge(
  progress: ChallengeProgress[],
  challengeId: string,
): ChallengeProgress[] {
  if (!weeklyChallenges.some((challenge) => challenge.id === challengeId))
    throw new Error("Défi introuvable");
  if (progress.some((entry) => entry.challengeId === challengeId)) return progress;
  return [...progress, { challengeId, progress: 0, joined: true }];
}

export function advanceChallenge(
  progress: ChallengeProgress[],
  challengeId: string,
  completedAt = new Date().toISOString(),
): ChallengeProgress[] {
  const challenge = weeklyChallenges.find((item) => item.id === challengeId);
  if (!challenge) throw new Error("Défi introuvable");
  return progress.map((entry) => {
    if (entry.challengeId !== challengeId || entry.completedAt) return entry;
    const next = Math.min(challenge.goal, entry.progress + 1);
    return {
      ...entry,
      progress: next,
      completedAt: next === challenge.goal ? completedAt : undefined,
    };
  });
}

export function earnedChallengePoints(progress: ChallengeProgress[]): number {
  return progress.reduce((sum, entry) => {
    if (!entry.completedAt) return sum;
    return (
      sum + (weeklyChallenges.find((challenge) => challenge.id === entry.challengeId)?.points || 0)
    );
  }, 0);
}

export function unlockedBadgeIds(points: number): string[] {
  return challengeBadges.filter((badge) => points >= badge.points).map((badge) => badge.id);
}

export function canUnlockReward(points: number, rewardId: string): boolean {
  const reward = challengeRewards.find((item) => item.id === rewardId);
  return Boolean(reward && points >= reward.points);
}
