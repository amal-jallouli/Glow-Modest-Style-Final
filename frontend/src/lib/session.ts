/**
 * Session locale : identifiant du profil connecté (Profile Service) et données
 * propres à l'interface (looks enregistrés, notes des looks, routine cochée).
 * Les favoris produits et les avis produits sont stockés côté serveur quand l'utilisatrice est connectée.
 */
export type SessionUser = { id: number; name: string; email: string };

const PREFIX = "glow-modest:";

export function load<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(PREFIX + key);
    return raw === null ? fallback : (JSON.parse(raw) as T);
  } catch {
    return fallback;
  }
}

export function save(key: string, value: unknown) {
  try {
    if (value === undefined || value === null) localStorage.removeItem(PREFIX + key);
    else localStorage.setItem(PREFIX + key, JSON.stringify(value));
  } catch {
    // stockage indisponible (navigation privée stricte) : l'application continue en mémoire
  }
}

/** Identifiant stable utilisé par les services gRPC (challenges, assistant). */
export function clientId(user: SessionUser | null): string {
  if (user) return `profile-${user.id}`;
  let id = load<string | null>("guest-id", null);
  if (!id) {
    id = `guest-${crypto.randomUUID()}`;
    save("guest-id", id);
  }
  return id;
}
