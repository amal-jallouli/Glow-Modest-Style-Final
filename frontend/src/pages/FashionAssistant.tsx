import { useEffect, useRef, useState } from "react";
import Icon from "../Icon";
import { type Product } from "../data";
import { assistantPrompts, type AssistantContext } from "../services/aiFashionAssistant";
import {
  cleanAssistantText,
  extractProductIds,
  streamAssistant,
  type ChatTurn,
} from "../api/assistant";
import { load, save } from "../lib/session";
import { Box, Button, Input, Panel, Select, Text, Textarea } from "../components/glow-ui";
import {
  ErrorState,
  FeatureHeading,
  InfoNotice,
  SmartProductCard,
  StatusBadge,
} from "../components/SmartShared";

type Message = {
  id: string;
  role: "user" | "assistant";
  text: string;
  products?: Product[];
  state?: "writing" | "done" | "stopped";
  notice?: string;
};
type Conversation = { id: string; title: string; messages: Message[]; ended: boolean };
const createConversation = (): Conversation => ({
  id: crypto.randomUUID(),
  title: "Nouvelle conversation",
  messages: [],
  ended: false,
});
export type AssistantProps = {
  profile: AssistantContext;
  onApplyProfile: (profile: AssistantContext) => void;
  onViewProduct: (product: Product) => void;
  name: string;
  userId: string;
  catalog: Product[];
};

export function ChatMessage({
  message,
  onViewProduct,
}: {
  message: Message;
  onViewProduct: (product: Product) => void;
}) {
  return (
    <Box className={`chat-message ${message.role}`}>
      <Box className="chat-avatar">
        <Icon name={message.role === "user" ? "user" : "sparkles"} size={17} />
      </Box>
      <Box className="chat-message-body">
        <Text as="span" className="smart-kicker">
          {message.role === "user" ? "Toi" : "Glow AI"}
        </Text>
        <Box className="chat-bubble">
          <Text>{message.text || "Je prépare ta réponse…"}</Text>
          {message.state === "writing" && (
            <Box as="span" className="chat-cursor" aria-label="Réponse en cours" />
          )}
          {message.state === "stopped" && (
            <Text as="small" className="smart-muted">
              Réponse interrompue.
            </Text>
          )}
          {message.notice && (
            <Text as="small" className="assistant-engine-note">
              {message.notice}
            </Text>
          )}
        </Box>
        {message.products && message.products.length > 0 && (
          <Box className="chat-product-grid">
            {message.products.map((product) => (
              <SmartProductCard compact key={product.id} product={product} onView={onViewProduct} />
            ))}
          </Box>
        )}
      </Box>
    </Box>
  );
}

/** Conversations gardées sur l'appareil (sans les réponses en cours d'écriture). */
function restoreConversations(): Conversation[] {
  const stored = load<Conversation[]>("assistant-conversations", []);
  const cleaned = stored
    .filter((chat) => chat.messages.length)
    .map((chat) => ({
      ...chat,
      messages: chat.messages.map((message) =>
        message.state === "writing" ? { ...message, state: "stopped" as const } : message,
      ),
    }));
  return [createConversation(), ...cleaned].slice(0, 12);
}

export default function FashionAssistant({
  profile,
  onApplyProfile,
  onViewProduct,
  name,
  userId,
  catalog,
}: AssistantProps) {
  const [conversations, setConversations] = useState<Conversation[]>(restoreConversations);
  const [activeId, setActiveId] = useState("");
  const active = conversations.find((item) => item.id === activeId) || conversations[0];
  const [input, setInput] = useState("");
  const [context, setContext] = useState<AssistantContext>(profile);
  const [showPreferences, setShowPreferences] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [lastPrompt, setLastPrompt] = useState("");
  const [applied, setApplied] = useState(false);
  const [engine, setEngine] = useState<"unknown" | "gemini" | "fallback">("unknown");
  const controller = useRef<AbortController | null>(null);
  const endRef = useRef<HTMLDivElement>(null);
  const textareaRef = useRef<HTMLTextAreaElement>(null);
  const update = (id: string, callback: (chat: Conversation) => Conversation) =>
    setConversations((previous) =>
      previous.map((chat) => (chat.id === id ? callback(chat) : chat)),
    );

  useEffect(() => () => controller.current?.abort(), []);
  useEffect(() => {
    if (!busy) save("assistant-conversations", conversations.filter((chat) => chat.messages.length));
  }, [conversations, busy]);
  useEffect(() => {
    endRef.current?.scrollIntoView({ block: "nearest", behavior: "auto" });
  }, [active.messages.length, active.messages[active.messages.length - 1]?.text.length, busy]);
  useEffect(() => {
    setApplied(false);
  }, [context]);
  useEffect(() => {
    // Le profil enregistré (page Profil) met à jour le contexte de la conversation.
    setContext((previous) => ({ ...previous, style: profile.style, colors: profile.colors, budget: profile.budget, occasion: profile.occasion }));
  }, [profile.style, profile.colors, profile.budget, profile.occasion]);

  function stop() {
    controller.current?.abort();
    controller.current = null;
    setBusy(false);
    update(active.id, (chat) => ({
      ...chat,
      messages:
        busy && !chat.messages.some((message) => message.state === "writing")
          ? [
              ...chat.messages,
              {
                id: crypto.randomUUID(),
                role: "assistant",
                text: "La réponse a été arrêtée avant de commencer.",
                state: "stopped",
              },
            ]
          : chat.messages.map((message) =>
              message.state === "writing" ? { ...message, state: "stopped" } : message,
            ),
    }));
  }
  function newConversation() {
    if (busy) stop();
    const chat = createConversation();
    setConversations((previous) => [chat, ...previous.filter((item) => item.messages.length)].slice(0, 12));
    setActiveId(chat.id);
    setError("");
    setInput("");
    textareaRef.current?.focus();
  }
  async function send(prompt = input, retry = false) {
    const text = prompt.trim();
    if (!text || busy || active.ended) return;
    const chatId = active.id;
    const responseId = crypto.randomUUID();
    const previous = active.messages.filter(
      (message) => message.text && message.state !== "writing" && !message.text.startsWith("La réponse a été arrêtée"),
    );
    if (retry && previous[previous.length - 1]?.role === "user") previous.pop();
    const history: ChatTurn[] = previous.map((message) => ({ role: message.role, text: message.text }));
    setError("");
    setLastPrompt(text);
    setInput("");
    setBusy(true);
    if (!retry)
      update(chatId, (chat) => ({
        ...chat,
        title: chat.messages.length ? chat.title : text.slice(0, 44),
        messages: [...chat.messages, { id: crypto.randomUUID(), role: "user", text }],
      }));
    const abort = new AbortController();
    controller.current = abort;
    let raw = "";
    let started = false;
    let notice = "";
    try {
      await streamAssistant(
        {
          userId,
          message: text,
          language: "fr",
          userName: name,
          stylePreference: context.style,
          favoriteColors: context.colors,
          occasion: context.occasion,
          budget: context.budget,
          categories: context.categories,
          history,
          conversationId: chatId,
        },
        (chunk) => {
          if (chunk.last) {
            setEngine(chunk.engine === "GEMINI" ? "gemini" : "fallback");
            notice = chunk.notice || "";
            return;
          }
          raw += chunk.text;
          const visible = cleanAssistantText(raw);
          if (!started) {
            started = true;
            update(chatId, (chat) => ({
              ...chat,
              messages: [...chat.messages, { id: responseId, role: "assistant", text: visible, state: "writing" }],
            }));
            return;
          }
          update(chatId, (chat) => ({
            ...chat,
            messages: chat.messages.map((message) =>
              message.id === responseId ? { ...message, text: visible } : message,
            ),
          }));
        },
        abort.signal,
      );
      if (abort.signal.aborted) return;
      const products = extractProductIds(raw)
        .map((id) => catalog.find((product) => product.id === id))
        .filter((product): product is Product => !!product)
        .slice(0, 3);
      if (!started) {
        setError("Glow n’a pas pu formuler de réponse. Tu peux réessayer.");
        return;
      }
      update(chatId, (chat) => ({
        ...chat,
        messages: chat.messages.map((message) =>
          message.id === responseId
            ? { ...message, text: cleanAssistantText(raw), state: "done", products, notice: notice || undefined }
            : message,
        ),
      }));
    } catch (failure) {
      if (abort.signal.aborted) return;
      if (started)
        update(chatId, (chat) => ({
          ...chat,
          messages: chat.messages.map((message) =>
            message.id === responseId ? { ...message, state: "stopped" } : message,
          ),
        }));
      const status = (failure as { status?: number }).status;
      setError(
        status === 503 || status === 0 || status === undefined
          ? "L’assistant est momentanément injoignable. Tu peux réessayer sans renvoyer ton message."
          : status === 504
            ? "La réponse a pris trop de temps. Tu peux réessayer."
            : `La réponse n’a pas pu être générée (${(failure as Error).message}).`,
      );
    } finally {
      if (controller.current === abort) controller.current = null;
      if (!abort.signal.aborted) setBusy(false);
    }
  }
  return (
    <Box className="smart-feature assistant-feature">
      <FeatureHeading
        eyebrow="UN CONSEIL, UNE ENVIE, UNE CONVERSATION"
        title="Glow AI Assistant"
        description="Your personal fashion and beauty assistant."
      >
        <StatusBadge tone={engine === "fallback" ? "gold" : "sage"}>
          {engine === "fallback" ? "Mode local" : "Propulsé par Gemini"}
        </StatusBadge>
      </FeatureHeading>
      <InfoNotice>
        Les réponses sont générées par l’IA Gemini à partir de ton profil, de ta conversation et
        du catalogue Glow. Elles peuvent contenir des imprécisions : vérifie les informations
        importantes.
      </InfoNotice>
      <Box className={`assistant-layout ${showPreferences ? "" : "without-context"}`}>
        <Panel className="assistant-chat-panel">
          <Box className="chat-topline">
            <Box className="smart-row">
              <Box className="smart-icon-tile">
                <Icon name="sparkles" size={23} />
              </Box>
              <Box>
                <Text as="h2">Une parenthèse rien qu’à toi</Text>
                <Text className="smart-muted">Mode modeste, beauté & petits rituels.</Text>
              </Box>
            </Box>
            <Box className="smart-actions">
              <Button
                variant="plain"
                className="smart-icon-button"
                onClick={() => setShowPreferences(!showPreferences)}
                aria-label="Afficher les préférences"
                aria-expanded={showPreferences}
              >
                <Icon name="sliders" size={18} />
              </Button>
              <Button variant="soft" onClick={newConversation}>
                <Icon name="plus" size={15} />
                Nouvelle discussion
              </Button>
            </Box>
          </Box>
          <Box className="chat-history-bar">
            <Box as="details" className="chat-history-menu">
              <Box as="summary">
                <Icon name="history" size={14} />
                Mes conversations
                <Text as="span">{conversations.filter((chat) => chat.messages.length).length}</Text>
              </Box>
              <Box className="chat-history-list">
                {conversations.filter((chat) => chat.messages.length).length ? (
                  conversations
                    .filter((chat) => chat.messages.length)
                    .map((chat) => (
                      <Button
                        key={chat.id}
                        variant="plain"
                        className={chat.id === active.id ? "active" : ""}
                        onClick={() => {
                          if (busy) stop();
                          setActiveId(chat.id);
                          setError("");
                        }}
                      >
                        {chat.title}
                        <Icon name="chevron" size={12} />
                      </Button>
                    ))
                ) : (
                  <Text>Aucune discussion pour le moment.</Text>
                )}
              </Box>
            </Box>
            {active.messages.length > 0 && (
              <Button variant="plain" className="text-link" onClick={newConversation}>
                Repartir de zéro
                <Icon name="arrow" size={13} />
              </Button>
            )}
          </Box>
          <Box className="chat-scroll">
            {!active.messages.length ? (
              <Box className="chat-welcome">
                <Box className="chat-welcome-mark">
                  <Icon name="sparkles" size={35} />
                </Box>
                <Text as="span" className="eyebrow">
                  HELLO, {name ? name.toUpperCase() : "TOI"}
                </Text>
                <Text as="h2">
                  Qu’est-ce qui te ferait
                  <br />
                  <Text as="em">rayonner aujourd’hui ?</Text>
                </Text>
                <Text>
                  Une tenue à composer, une couleur à associer,
                  <br />
                  un rituel à imaginer… On en parle ?
                </Text>
                <Box className="chat-prompts">
                  {assistantPrompts.map((prompt, index) => (
                    <Button variant="plain" key={prompt} onClick={() => void send(prompt)}>
                      <Icon
                        name={["hanger", "flower", "drop", "makeup", "bag", "refresh"][index]}
                        size={18}
                      />
                      <Text as="span">{prompt}</Text>
                      <Icon name="arrow" size={13} />
                    </Button>
                  ))}
                </Box>
              </Box>
            ) : (
              <Box className="chat-messages" aria-busy={busy}>
                {active.messages.map((message) => (
                  <ChatMessage key={message.id} message={message} onViewProduct={onViewProduct} />
                ))}
                {busy && !active.messages.some((message) => message.state === "writing") && (
                  <Box className="chat-thinking" role="status">
                    <Icon name="sparkles" size={17} />
                    <Text>Glow prépare une réponse</Text>
                    <Box as="span" className="thinking-dots">
                      ···
                    </Box>
                  </Box>
                )}
                <Box ref={endRef} />
              </Box>
            )}
          </Box>
          {error && (
            <ErrorState
              title="Réponse indisponible"
              message={error}
              onRetry={() => void send(lastPrompt, true)}
            />
          )}
          {active.ended ? (
            <Box className="chat-ended">
              <Icon name="check" size={19} />
              <Text>
                Cette discussion est terminée. Tu la retrouves dans tes conversations.
              </Text>
              <Button onClick={newConversation}>Nouvelle conversation</Button>
            </Box>
          ) : (
            <Box className="chat-composer">
              <Textarea
                ref={textareaRef}
                value={input}
                maxLength={1500}
                onChange={(event) => setInput(event.target.value)}
                placeholder="Une envie, une question… parle-moi de toi."
                aria-label="Ton message à Glow"
                rows={2}
                onKeyDown={(event) => {
                  if (event.key === "Enter" && !event.shiftKey) {
                    event.preventDefault();
                    void send();
                  }
                }}
              />
              <Box className="chat-composer-bottom">
                <Text>Entrée pour envoyer · Maj + Entrée pour une ligne</Text>
                {busy ? (
                  <Button variant="soft" onClick={stop}>
                    <Icon name="stop" size={14} />
                    Arrêter
                  </Button>
                ) : (
                  <Button variant="primary" disabled={!input.trim()} onClick={() => void send()}>
                    Envoyer
                    <Icon name="send" size={15} />
                  </Button>
                )}
              </Box>
            </Box>
          )}
          <Box className="chat-footnote">
            <Text>Réponses générées par IA · pas de conseil médical.</Text>
            {active.messages.length > 0 && !active.ended && (
              <Button
                variant="plain"
                onClick={() => {
                  if (busy) stop();
                  update(active.id, (chat) => ({ ...chat, ended: true }));
                }}
              >
                Terminer la discussion
              </Button>
            )}
          </Box>
        </Panel>
        {showPreferences && (
          <Box className="assistant-context">
            <Panel>
              <Box className="smart-row">
                <Box className="smart-icon-tile small">
                  <Icon name="sliders" size={18} />
                </Box>
                <Text as="h3">Ton style en quelques mots</Text>
              </Box>
              <Text className="smart-muted">
                Le contexte de ta conversation, à ajuster selon tes envies.
              </Text>
              <Box className="smart-form-fields">
                <Box as="label">
                  Style préféré
                  <Select
                    value={context.style}
                    onChange={(e) => setContext({ ...context, style: e.target.value })}
                    options={[
                      "Minimaliste chic",
                      "Soft & féminin",
                      "Élégant",
                      "Casual confortable",
                    ].map((value) => ({ value, label: value }))}
                  />
                </Box>
                <Box as="label">
                  Palette de couleurs
                  <Select
                    value={context.colors}
                    onChange={(e) => setContext({ ...context, colors: e.target.value })}
                    options={["Neutres", "Pastels", "Terre", "Contrastes"].map((value) => ({
                      value,
                      label: value,
                    }))}
                  />
                </Box>
                <Box as="label">
                  Occasion
                  <Select
                    value={context.occasion}
                    onChange={(e) => setContext({ ...context, occasion: e.target.value })}
                    options={[
                      "Quotidien / Campus",
                      "Travail / Stage",
                      "Sortie entre amies",
                      "Événement spécial",
                    ].map((value) => ({ value, label: value }))}
                  />
                </Box>
                <Box as="label">
                  Budget maximum
                  <Box className="smart-range-label">
                    <Text as="strong">{context.budget} DT</Text>
                  </Box>
                  <Input
                    type="range"
                    min="30"
                    max="250"
                    step="5"
                    value={context.budget}
                    onChange={(e) => setContext({ ...context, budget: Number(e.target.value) })}
                  />
                </Box>
                <Box as="fieldset">
                  <Text as="legend">Tes univers préférés</Text>
                  <Box className="smart-checks">
                    {["Hijabs", "Vêtements", "Skincare", "Makeup"].map((category) => (
                      <Box as="label" key={category}>
                        <Input
                          type="checkbox"
                          checked={context.categories.includes(category)}
                          onChange={() =>
                            setContext({
                              ...context,
                              categories: context.categories.includes(category)
                                ? context.categories.filter((value) => value !== category)
                                : [...context.categories, category],
                            })
                          }
                        />
                        {category}
                      </Box>
                    ))}
                  </Box>
                </Box>
                <Button
                  variant="soft"
                  onClick={() => {
                    onApplyProfile(context);
                    setApplied(true);
                  }}
                >
                  {applied ? <Icon name="check" size={14} /> : <Icon name="user" size={14} />}
                  {applied ? "Profil mis à jour" : "Appliquer à mon profil"}
                </Button>
              </Box>
            </Panel>
            <Panel className="smart-soft-panel">
              <Icon name="flower" size={26} />
              <Text as="h3">Le plus joli conseil ?</Text>
              <Text>Garde ce qui te ressemble. Le style n’a pas besoin de règles compliquées.</Text>
            </Panel>
          </Box>
        )}
      </Box>
    </Box>
  );
}
