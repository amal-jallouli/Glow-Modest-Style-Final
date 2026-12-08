/** Glow Challenges via l’API Gateway : défis, participations, preuves photo et récompenses. */
import { json, request } from "./http";

export type RemoteChallenge = {
  challengeId: string;
  title: string;
  description: string;
  category: string;
  target: number;
  pointsReward: number;
  startDate: string;
  endDate: string;
  badgeName: string;
  currentProgress: number;
  joined: boolean;
};
export type Participation = {
  success: boolean;
  message: string;
  currentProgress: number;
  completed: boolean;
  pointsAwarded: number;
  badgeUnlocked: string;
};
export type ParticipationPhoto = {
  photoId: number;
  fileName: string;
  contentType: string;
  fileSize: number;
  createdAt: string;
  url: string;
};
export type Rewards = { userId: string; totalPoints: number; badges: string[] };

export const listChallenges = (userId: string) =>
  request<RemoteChallenge[]>(`/api/v1/challenges?userId=${encodeURIComponent(userId)}`);
export const joinChallenge = (challengeId: string, userId: string) =>
  request<Participation>(`/api/v1/challenges/${encodeURIComponent(challengeId)}/join`, {
    method: "POST",
    body: json({ userId }),
  });

/** Envoie réellement les fichiers, pas seulement leurs aperçus locaux. */
export const submitProgressWithPhotos = (
  challengeId: string,
  userId: string,
  proofNote: string,
  photos: File[],
) => {
  const body = new FormData();
  body.append("userId", userId);
  body.append("progressIncrement", "1");
  body.append("proofNote", proofNote);
  photos.forEach((photo) => body.append("photos", photo, photo.name));
  return request<Participation>(
    `/api/v1/challenges/${encodeURIComponent(challengeId)}/progress-with-photos`,
    { method: "POST", body, timeout: 75_000 },
  );
};

export const listParticipationPhotos = (challengeId: string, userId: string) =>
  request<ParticipationPhoto[]>(
    `/api/v1/challenges/${encodeURIComponent(challengeId)}/photos?userId=${encodeURIComponent(userId)}`,
  );
export const getRewards = (userId: string) =>
  request<Rewards>(`/api/v1/challenges/rewards/${encodeURIComponent(userId)}`);
