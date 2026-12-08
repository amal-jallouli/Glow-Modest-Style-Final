/** Profile Service (REST) via le Gateway : /api/v1/profiles/**. */
import { json, request } from "./http";

export type RemoteProfile = {
  id: number;
  fullName: string;
  email: string;
  stylePreference: string;
  favoriteColors?: string | null;
  budget: number;
};
export type ProfileInput = Omit<RemoteProfile, "id">;

export type AccountLogin = {
  token: string;
  expiresAt: string;
  user: { id: number; fullName: string; email: string; role: "CLIENT" | "ADMIN" | "PARTNER"; partnerSlug: string | null };
};

export const loginAccount = (email: string, password: string) =>
  request<AccountLogin>("/api/v1/auth/login", { method: "POST", body: json({ email: email.trim(), password }), timeout: 30000 });

export const registerAccount = (profile: ProfileInput, password: string) =>
  request<AccountLogin>("/api/v1/auth/register", { method: "POST", body: json({ profile, password }), timeout: 30000 });

export const clientMe = () => request<AccountLogin["user"]>("/api/v1/auth/me", {
  headers: { Authorization: `Bearer ${sessionStorage.getItem("glow-client-token") || ""}` }, timeout: 30000,
});

const clientHeaders = () => {
  const token = sessionStorage.getItem("glow-client-token");
  return token ? { Authorization: `Bearer ${token}` } : undefined;
};

export const createProfile = (profile: ProfileInput) =>
  request<RemoteProfile>("/api/v1/profiles", { method: "POST", body: json(profile) });

export const getProfile = (id: number) => request<RemoteProfile>(`/api/v1/profiles/${id}`, { timeout: 30000, headers: clientHeaders() });

export const updateProfile = (id: number, profile: ProfileInput) =>
  request<RemoteProfile>(`/api/v1/profiles/${id}`, { method: "PUT", body: json(profile), headers: clientHeaders() });

