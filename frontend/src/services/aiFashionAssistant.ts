/** Assistant Glow : contexte de conversation et suggestions d'ouverture. Les réponses sont générées par Gemini (voir api/assistant.ts). */
export type AssistantContext = {
  style: string;
  colors: string;
  occasion: string;
  budget: number;
  categories: string[];
};
export const assistantPrompts = [
  "Trouve une tenue modeste pour le travail.",
  "Quelles couleurs avec une abaya beige ?",
  "Conseille-moi une routine skincare.",
  "Aide-moi à choisir un maquillage naturel.",
  "Une tenue à moins de 150 DT.",
  "Comment porter un hijab satin au quotidien ?",
];
