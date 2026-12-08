/**
 * Accès HTTP à l'API Gateway (port 8087).
 * Le frontend appelle toujours des chemins relatifs (/api/...) : le proxy Vite en
 * développement, et nginx en production, les transmettent au Gateway.
 */
export class ApiError extends Error {
  constructor(
    message: string,
    public status: number,
    public code?: string,
  ) {
    super(message);
  }
}

const DEFAULT_TIMEOUT = 12000;

function clientAuth(path: string): Record<string, string> {
  if (!path.startsWith("/api/")) return {};
  if (/^\/api\/v1\/(auth\/(login|register|public\/partners)|catalog\/)/.test(path)) return {};
  const token = sessionStorage.getItem("glow-client-token");
  return token ? { Authorization: `Bearer ${token}` } : {};
}


export async function request<T>(
  path: string,
  init: RequestInit & { timeout?: number } = {},
): Promise<T> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), init.timeout ?? DEFAULT_TIMEOUT);
  if (init.signal) init.signal.addEventListener("abort", () => controller.abort());
  try {
    const response = await fetch(path, {
      ...init,
      signal: controller.signal,
      headers: {
        Accept: "application/json",
        ...(init.body && typeof init.body === "string" ? { "Content-Type": "application/json" } : {}),
        ...clientAuth(path),
        ...init.headers,
      },
    });
    if (!response.ok) throw await toError(response);
    if (response.status === 204) return undefined as T;
    const text = await response.text();
    return (text ? JSON.parse(text) : undefined) as T;
  } catch (error) {
    if (error instanceof ApiError) throw error;
    if ((error as Error).name === "AbortError")
      throw new ApiError("Le service n’a pas répondu à temps.", 0, "TIMEOUT");
    throw new ApiError("Service momentanément injoignable.", 0, "NETWORK");
  } finally {
    clearTimeout(timer);
  }
}

export async function toError(response: Response): Promise<ApiError> {
  let message = `Erreur ${response.status}`;
  let code: string | undefined;
  try {
    const body = await response.json();
    message = body.message || body.detail || body.error || message;
    code = body.code;
  } catch {
    // corps vide ou non JSON
  }
  return new ApiError(message, response.status, code);
}

export const json = (body: unknown) => JSON.stringify(body);

/**
 * Lit un flux Server-Sent Events émis par le Gateway (WebFlux) en réponse à un POST.
 * Chaque événement « data: {...} » est désérialisé puis transmis à onEvent.
 */
export async function postEventStream<T>(
  path: string,
  body: unknown,
  onEvent: (event: T) => void,
  signal?: AbortSignal,
): Promise<void> {
  const response = await fetch(path, {
    method: "POST",
    headers: { "Content-Type": "application/json", Accept: "text/event-stream", ...clientAuth(path) },
    body: JSON.stringify(body),
    signal,
  });
  if (!response.ok) throw await toError(response);
  if (!response.body) throw new ApiError("Flux de réponse indisponible.", 0);
  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = "";
  for (;;) {
    const { done, value } = await reader.read();
    if (done) break;
    buffer += decoder.decode(value, { stream: true });
    let separator: number;
    while ((separator = buffer.search(/\r?\n\r?\n/)) >= 0) {
      const raw = buffer.slice(0, separator);
      buffer = buffer.slice(separator).replace(/^\r?\n\r?\n/, "");
      const data = raw
        .split(/\r?\n/)
        .filter((line) => line.startsWith("data:"))
        .map((line) => line.slice(5).replace(/^ /, ""))
        .join("\n");
      if (data) onEvent(JSON.parse(data) as T);
    }
  }
}
