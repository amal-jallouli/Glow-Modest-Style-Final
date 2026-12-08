/**
 * Assistant Glow : REST/SSE via le Gateway (/api/v1/assistant/**), gRPC vers assistant-service,
 * qui génère les réponses avec l'API Gemini.
 */
import { postEventStream } from "./http";

export type ChatTurn = { role: "user" | "assistant"; text: string };
export type AssistantRequest = {
  userId: string;
  message: string;
  language: string;
  userName: string;
  stylePreference: string;
  favoriteColors: string;
  occasion: string;
  budget: number;
  categories: string[];
  history: ChatTurn[];
  conversationId?: string;
};
export type ChatChunk = {
  conversationId: string;
  sequence: number;
  text: string;
  last: boolean;
  engine?: string;
  notice?: string;
};

export function streamAssistant(
  body: AssistantRequest,
  onChunk: (chunk: ChatChunk) => void,
  signal?: AbortSignal,
) {
  return postEventStream<ChatChunk>("/api/v1/assistant/chat/stream", body, onChunk, signal);
}

/** Les réponses de Gemini signalent les produits recommandés par des marqueurs [[product:ID]]. */
const productMarker = /\[\[\s*product\s*:\s*(\d+)\s*\]\]/gi;

export function extractProductIds(text: string): number[] {
  return [...new Set([...text.matchAll(productMarker)].map((match) => Number(match[1])))];
}

/** Retire les marqueurs (y compris un marqueur incomplet en fin de flux) du texte affiché. */
export function cleanAssistantText(text: string): string {
  return text
    .replace(productMarker, "")
    .replace(/\[\[[^\]]*$/, "")
    .replace(/[ \t]+\n/g, "\n")
    .replace(/\n{3,}/g, "\n\n")
    .trimEnd();
}
