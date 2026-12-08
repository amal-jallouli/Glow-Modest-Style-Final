import { useEffect, useRef, useState, type FormEvent } from "react";
import Icon from "../Icon";
import {
  beautyProducts,
  exampleBarcode,
  findBeautyProduct,
  fromOpenBeautyFacts,
  fromRemoteAnalysis,
  parseInci,
  searchBeautyProducts,
  summarizeAnalysis,
  validateBarcode,
  type BeautyProduct,
  type IngredientAnalysis,
} from "../services/beautyScannerService";
import { findByBarcode, searchProducts } from "../api/openBeautyFacts";
import { streamIngredientAnalysis } from "../api/beauty";
import { load, save } from "../lib/session";
import ProductImage from "../components/ProductImage";
import {
  Box,
  Button,
  Input,
  Link,
  Panel,
  Progress,
  Text,
  Textarea,
  Video,
} from "../components/glow-ui";
import {
  InfoNotice,
  EmptyState,
  ErrorState,
  FeatureHeading,
  LoadingState,
  StatusBadge,
} from "../components/SmartShared";

const levelNames = {
  low: "Faible attention",
  moderate: "Attention modérée",
  high: "Attention élevée",
  unknown: "Informations insuffisantes",
};
type ScanRecord = {
  id: string;
  date: string;
  product: BeautyProduct;
  ingredients: IngredientAnalysis[];
};
type Detector = { detect: (video: HTMLVideoElement) => Promise<{ rawValue: string }[]> };
type DetectorWindow = Window & {
  BarcodeDetector?: new (options: { formats: string[] }) => Detector;
};

export function ScoreIndicator({ ingredient }: { ingredient: IngredientAnalysis }) {
  return (
    <Box
      className={`score-indicator level-${ingredient.level}`}
      aria-label={
        ingredient.score === null
          ? "Informations insuffisantes, pas de score"
          : `Score d’attention : ${ingredient.score} sur 100`
      }
    >
      <svg viewBox="0 0 64 64" aria-hidden="true">
        <circle cx="32" cy="32" r="27" />
        <circle
          cx="32"
          cy="32"
          r="27"
          strokeDasharray={`${((ingredient.score || 0) / 100) * 170} 170`}
        />
      </svg>
      <Text as="strong">{ingredient.score ?? "—"}</Text>
      {ingredient.score !== null && <Text as="small">/ 100</Text>}
    </Box>
  );
}
export function IngredientCard({
  ingredient,
  onSelect,
}: {
  ingredient: IngredientAnalysis;
  onSelect: () => void;
}) {
  return (
    <Button
      variant="plain"
      className={`ingredient-card level-${ingredient.level}`}
      onClick={onSelect}
    >
      <ScoreIndicator ingredient={ingredient} />
      <Box>
        <Text as="h3">{ingredient.name}</Text>
        <Text as="span" className={`ingredient-level level-${ingredient.level}`}>
          {levelNames[ingredient.level]}
        </Text>
        <Text>{ingredient.role}</Text>
        <Text as="small">{ingredient.confidence}</Text>
      </Box>
      <Icon name="chevron" size={15} />
    </Button>
  );
}
function IngredientDetails({
  ingredient,
  onClose,
}: {
  ingredient: IngredientAnalysis;
  onClose: () => void;
}) {
  const closeRef = useRef<HTMLButtonElement>(null);
  const dialogRef = useRef<HTMLDivElement>(null);
  useEffect(() => {
    const previous = document.activeElement as HTMLElement | null;
    const overflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    closeRef.current?.focus();
    function keydown(event: KeyboardEvent) {
      if (event.key === "Escape") onClose();
      if (event.key === "Tab") {
        const controls = dialogRef.current?.querySelectorAll<HTMLElement>("button, a[href]");
        const first = controls?.[0];
        const last = controls?.[controls.length - 1];
        if (event.shiftKey && document.activeElement === first) {
          event.preventDefault();
          last?.focus();
        } else if (!event.shiftKey && document.activeElement === last) {
          event.preventDefault();
          first?.focus();
        }
      }
    }
    document.addEventListener("keydown", keydown);
    return () => {
      document.removeEventListener("keydown", keydown);
      document.body.style.overflow = overflow;
      previous?.focus();
    };
  }, [onClose]);
  return (
    <Box
      className="smart-modal-overlay"
      onClick={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <Box
        ref={dialogRef}
        role="dialog"
        aria-modal="true"
        aria-labelledby="ingredient-title"
        className="smart-dialog"
      >
        <Button
          ref={closeRef}
          variant="plain"
          className="smart-dialog-close smart-icon-button"
          onClick={onClose}
          aria-label="Fermer le détail"
        >
          <Icon name="close" size={20} />
        </Button>
        <Text as="span" className="eyebrow">
          COMPRENDRE, SIMPLEMENT
        </Text>
        <Box className="ingredient-detail-title">
          <ScoreIndicator ingredient={ingredient} />
          <Box>
            <Text as="h2" id="ingredient-title">
              {ingredient.name}
            </Text>
            <Text className={`ingredient-level level-${ingredient.level}`}>
              {levelNames[ingredient.level]}
            </Text>
          </Box>
        </Box>
        <Text as="h3">Son rôle cosmétique</Text>
        <Text>{ingredient.role}</Text>
        <Text as="h3">Les points à comprendre</Text>
        <Text>{ingredient.concern}</Text>
        <Text as="h3">Fiabilité de l’évaluation</Text>
        <Text>
          {ingredient.confidence}. Le score ne tient compte ni de la concentration ni de
          l’exposition ou de la formulation complète.
        </Text>
        <Text as="h3">Pour aller plus loin</Text>
        {ingredient.sources.length ? (
          <>
            <Text>Bases de référence pour approfondir :</Text>
            {ingredient.sources.map((source) => (
              <Link
                key={source.url}
                className="smart-source-link"
                href={source.url}
                target="_blank"
                rel="noreferrer"
              >
                {source.name}
                <Icon name="arrow" size={13} />
              </Link>
            ))}
          </>
        ) : (
          <Text>
            Aucune référence spécifique disponible pour cet ingrédient.
          </Text>
        )}
        <InfoNotice>
          Un score élevé ne veut pas dire « dangereux ». Un score faible ne garantit pas l’absence
          de risque. Ce module ne remplace pas un avis médical ou une expertise toxicologique.
        </InfoNotice>
      </Box>
    </Box>
  );
}

export default function BeautyScanner({ active }: { active: boolean }) {
  const [mode, setMode] = useState<"camera" | "barcode" | "search">("barcode");
  const [view, setView] = useState<"scan" | "history">("scan");
  const [barcode, setBarcode] = useState("");
  const [query, setQuery] = useState("");
  const [manual, setManual] = useState("");
  const [identified, setIdentified] = useState<BeautyProduct | null>(null);
  const [searching, setSearching] = useState(false);
  const [notFound, setNotFound] = useState(false);
  const [error, setError] = useState("");
  const [ingredients, setIngredients] = useState<IngredientAnalysis[]>([]);
  const [analysisState, setAnalysisState] = useState<
    "idle" | "loading" | "done" | "error" | "cancelled"
  >("idle");
  const [history, setHistory] = useState<ScanRecord[]>(() => load("scan-history", []));
  const [remoteResults, setRemoteResults] = useState<BeautyProduct[]>([]);
  const [remoteSearching, setRemoteSearching] = useState(false);
  const [remoteSearchError, setRemoteSearchError] = useState(false);
  const [detail, setDetail] = useState<IngredientAnalysis | null>(null);
  const [camera, setCamera] = useState<"off" | "requesting" | "ready" | "error">("off");
  const [cameraError, setCameraError] = useState("");
  const [canDetect, setCanDetect] = useState(false);
  const [detectedCode, setDetectedCode] = useState("");
  const lookup = useRef<AbortController | null>(null);
  const analysisController = useRef<AbortController | null>(null);
  const scanTimer = useRef<ReturnType<typeof setInterval> | null>(null);
  const stream = useRef<MediaStream | null>(null);
  const video = useRef<HTMLVideoElement>(null);
  const cameraTicket = useRef(0);
  const closeDetail = useRef(() => setDetail(null)).current;
  const summary = summarizeAnalysis(ingredients);

  function stopCamera() {
    cameraTicket.current++;
    stream.current?.getTracks().forEach((track) => track.stop());
    stream.current = null;
    if (scanTimer.current) clearInterval(scanTimer.current);
    setCamera("off");
  }
  useEffect(() => {
    if (!active || mode !== "camera" || view !== "scan") stopCamera();
  }, [active, mode, view]);
  useEffect(
    () => () => {
      cameraTicket.current++;
      stream.current?.getTracks().forEach((track) => track.stop());
      lookup.current?.abort();
      analysisController.current?.abort();
      if (scanTimer.current) clearInterval(scanTimer.current);
    },
    [],
  );
  useEffect(() => save("scan-history", history), [history]);
  // Recherche Open Beauty Facts (déclenchée après une courte pause de frappe).
  useEffect(() => {
    const term = query.trim();
    setRemoteSearchError(false);
    if (mode !== "search" || term.length < 3) {
      setRemoteResults([]);
      setRemoteSearching(false);
      return;
    }
    const controller = new AbortController();
    setRemoteSearching(true);
    const debounce = setTimeout(() => {
      searchProducts(term, { pageSize: 8, signal: controller.signal })
        .then((items) => setRemoteResults(items.map(fromOpenBeautyFacts)))
        .catch(() => !controller.signal.aborted && setRemoteSearchError(true))
        .finally(() => !controller.signal.aborted && setRemoteSearching(false));
    }, 450);
    return () => {
      clearTimeout(debounce);
      controller.abort();
    };
  }, [query, mode]);
  useEffect(() => {
    if (camera !== "ready" || !video.current) return;
    video.current.srcObject = stream.current;
    void video.current
      .play()
      .catch(() =>
        setCameraError("La lecture vidéo n’a pas pu démarrer. Ferme puis réactive la caméra."),
      );
    // Lecture des codes-barres : détecteur natif du navigateur s'il existe (Android, macOS),
    // sinon la bibliothèque ZXing (Chrome / Edge / Firefox sous Windows, etc.).
    const ticket = cameraTicket.current;
    let cancelled = false;
    let detecting = false;
    let detect: ((frame: HTMLVideoElement) => Promise<string | null>) | null = null;

    async function setupDetector() {
      const NativeDetector = (window as DetectorWindow).BarcodeDetector;
      if (NativeDetector) {
        try {
          const native = new NativeDetector({ formats: ["ean_13", "ean_8", "upc_a", "upc_e"] });
          detect = async (frame) => (await native.detect(frame))[0]?.rawValue || null;
          return;
        } catch {
          // détecteur natif présent mais inutilisable : on passe à ZXing
        }
      }
      const zx = await import("@zxing/library");
      const hints = new Map();
      hints.set(zx.DecodeHintType.POSSIBLE_FORMATS, [
        zx.BarcodeFormat.EAN_13,
        zx.BarcodeFormat.EAN_8,
        zx.BarcodeFormat.UPC_A,
        zx.BarcodeFormat.UPC_E,
      ]);
      hints.set(zx.DecodeHintType.TRY_HARDER, true);
      const reader = new zx.MultiFormatReader();
      reader.setHints(hints);
      const canvas = document.createElement("canvas");
      const context = canvas.getContext("2d", { willReadFrequently: true });
      detect = async (frame) => {
        if (!context || !frame.videoWidth) return null;
        canvas.width = frame.videoWidth;
        canvas.height = frame.videoHeight;
        context.drawImage(frame, 0, 0, canvas.width, canvas.height);
        try {
          const bitmap = new zx.BinaryBitmap(
            new zx.HybridBinarizer(new zx.HTMLCanvasElementLuminanceSource(canvas)),
          );
          return reader.decodeWithState(bitmap).getText();
        } catch {
          return null; // aucun code lisible sur cette image
        } finally {
          reader.reset();
        }
      };
    }

    void setupDetector()
      .then(() => {
        if (cancelled || ticket !== cameraTicket.current || !detect) return;
        setCanDetect(true);
        scanTimer.current = setInterval(() => {
          if (detecting || !detect || !video.current || video.current.readyState < 2) return;
          detecting = true;
          void detect(video.current)
            .then((code) => {
              if (!code || ticket !== cameraTicket.current) return;
              const value = code.replace(/\s/g, "");
              setDetectedCode(value);
              setBarcode(value);
              stopCamera();
              void identify(value);
            })
            .catch(() => undefined)
            .finally(() => {
              detecting = false;
            });
        }, 400);
      })
      .catch(() => {
        if (!cancelled) setCanDetect(false);
      });
    return () => {
      cancelled = true;
      if (scanTimer.current) clearInterval(scanTimer.current);
    };
  }, [camera]);

  async function startCamera() {
    setCameraError("");
    setDetectedCode("");
    if (!navigator.mediaDevices?.getUserMedia) {
      setCamera("error");
      setCameraError(
        "La caméra n’est pas disponible dans ce navigateur ou cet aperçu. Utilise la saisie manuelle.",
      );
      return;
    }
    const ticket = ++cameraTicket.current;
    setCamera("requesting");
    try {
      const media = await navigator.mediaDevices.getUserMedia({
        video: { facingMode: { ideal: "environment" }, width: { ideal: 1280 }, height: { ideal: 720 } },
        audio: false,
      });
      if (ticket !== cameraTicket.current) {
        media.getTracks().forEach((track) => track.stop());
        return;
      }
      stream.current = media;
      setCanDetect(false);
      setCamera("ready");
    } catch {
      if (ticket !== cameraTicket.current) return;
      setCamera("error");
      setCameraError(
        "L’accès à la caméra a été refusé ou elle est indisponible. Aucun flux n’est envoyé. Tu peux entrer le code manuellement.",
      );
    }
  }
  function selectProduct(product: BeautyProduct) {
    lookup.current?.abort();
    setSearching(false);
    analysisController.current?.abort();
    setIdentified(product);
    setManual(product.inci.join(", "));
    setError("");
    setNotFound(false);
    setIngredients([]);
    setAnalysisState("idle");
    setView("scan");
  }
  /** Identification : Open Beauty Facts d'abord, puis les fiches Glow. */
  async function identify(code = barcode) {
    if (searching) return;
    const validation = validateBarcode(code);
    if (!validation.valid) {
      setError(validation.message);
      return;
    }
    lookup.current?.abort();
    const controller = new AbortController();
    lookup.current = controller;
    setSearching(true);
    setError("");
    setNotFound(false);
    setIdentified(null);
    setIngredients([]);
    setAnalysisState("idle");
    analysisController.current?.abort();
    const local = findBeautyProduct(code);
    let remoteFailed = false;
    let remote: BeautyProduct | null = null;
    if (!local) {
      try {
        const found = await findByBarcode(code.replace(/\s/g, ""), controller.signal);
        remote = found ? fromOpenBeautyFacts(found) : null;
      } catch {
        remoteFailed = !controller.signal.aborted;
      }
    }
    if (controller.signal.aborted) return;
    setSearching(false);
    const product = local || remote;
    if (product) selectProduct(product);
    else if (remoteFailed)
      setError(
        "Open Beauty Facts est momentanément injoignable. Réessaie, ou colle la liste INCI ci-dessous.",
      );
    else setNotFound(true);
  }
  /** Analyse par le Beauty Scanner Service : chaque ingrédient arrive dès qu'il est évalué. */
  async function analyze(product = identified) {
    if (!product || !product.inci.length || analysisState === "loading") return;
    analysisController.current?.abort();
    const controller = new AbortController();
    analysisController.current = controller;
    setIngredients([]);
    setAnalysisState("loading");
    setError("");
    const collected: IngredientAnalysis[] = [];
    try {
      await streamIngredientAnalysis(
        {
          barcode: /^\d+$/.test(product.barcode) ? product.barcode : "",
          productName: product.name,
          ingredients: product.inci,
        },
        (item) => {
          collected.push(fromRemoteAnalysis(item));
          setIngredients([...collected]);
        },
        controller.signal,
      );
      if (controller.signal.aborted) return;
      if (!collected.length) throw new Error("empty");
      setAnalysisState("done");
      setHistory((previous) =>
        [
          {
            id: crypto.randomUUID(),
            date: new Date().toISOString(),
            product: { ...product, inci: [...product.inci] },
            ingredients: [...collected],
          },
          ...previous,
        ].slice(0, 20),
      );
    } catch (failure) {
      if (controller.signal.aborted) return;
      setAnalysisState("error");
      const status = (failure as { status?: number }).status;
      setError(
        status === 400
          ? `L’analyse a été refusée : ${(failure as Error).message}`
          : "Le service d’analyse est momentanément indisponible. Les informations partielles ne constituent pas un bilan. Tu peux relancer l’analyse.",
      );
    }
  }
  function useManual() {
    const inci = parseInci(manual);
    if (!inci.length) {
      setError("Colle au moins un nom d’ingrédient, séparé par une virgule.");
      return;
    }
    selectProduct({
      ...(identified || { ...beautyProducts[0], category: "Skincare" }),
      id: `manual-${crypto.randomUUID()}`,
      name: identified?.name || "Ma composition INCI",
      brand: identified?.brand || "Saisie personnelle",
      barcode: identified?.barcode || "—",
      inci,
      source: "Liste saisie manuellement · non vérifiée",
    });
  }
  function reset() {
    lookup.current?.abort();
    analysisController.current?.abort();
    stopCamera();
    setCameraError("");
    setDetectedCode("");
    setSearching(false);
    setIdentified(null);
    setIngredients([]);
    setAnalysisState("idle");
    setError("");
    setBarcode("");
    setManual("");
    setNotFound(false);
    setView("scan");
  }
  return (
    <Box className="smart-feature scanner-feature">
      <FeatureHeading
        eyebrow="LA BEAUTÉ, EN TOUTE TRANSPARENCE"
        title="Beauty Product Scanner"
        description="Scan your beauty products and understand what's inside."
      >
        <Button onClick={reset}>
          <Icon name="plus" size={15} />
          Nouvelle analyse
        </Button>
      </FeatureHeading>
      <InfoNotice>
        Produits identifiés grâce à Open Beauty Facts, base ouverte et collaborative. Les scores
        d’attention sont une évaluation générale par règles, pas un avis médical ni un verdict sur
        la sécurité d’un produit. La caméra, si autorisée, reste locale.
      </InfoNotice>
      <Box className="scanner-tabs">
        <Button
          variant="plain"
          className={view === "scan" ? "active" : ""}
          onClick={() => setView("scan")}
        >
          <Icon name="scan" size={16} />
          Identifier & comprendre
        </Button>
        <Button
          variant="plain"
          className={view === "history" ? "active" : ""}
          onClick={() => {
            stopCamera();
            setView("history");
          }}
        >
          <Icon name="history" size={16} />
          My Scanned Products<StatusBadge tone="lilac">{history.length}</StatusBadge>
        </Button>
      </Box>
      {view === "history" ? (
        <>
          <Box className="smart-section-heading">
            <Text as="h2">Tes analyses, tout simplement</Text>
            <Text>Tes 20 dernières analyses, gardées sur cet appareil.</Text>
          </Box>
          {history.length ? (
            <Box className="scanner-history-grid">
              {history.map((record) => (
                <Panel key={record.id} className="scan-history-card">
                  <ProductImage
                    src={record.product.image}
                    fallback={record.product.fallbackImage}
                    alt={record.product.name}
                  />
                  <Box>
                    <Text as="span" className="smart-kicker">
                      {record.product.brand}
                    </Text>
                    <Text as="h3">{record.product.name}</Text>
                    <Text className="smart-muted">
                      {new Date(record.date).toLocaleString("fr-FR", {
                        day: "numeric",
                        month: "short",
                        hour: "2-digit",
                        minute: "2-digit",
                      })}
                    </Text>
                    <Text>{summarizeAnalysis(record.ingredients).conclusion}</Text>
                    <Button
                      variant="soft"
                      onClick={() => {
                        selectProduct(record.product);
                        setIngredients(record.ingredients);
                        setAnalysisState("done");
                      }}
                    >
                      Voir l’analyse
                      <Icon name="arrow" size={13} />
                    </Button>
                  </Box>
                </Panel>
              ))}
            </Box>
          ) : (
            <EmptyState
              icon="scan"
              title="Ton carnet beauté attend sa première page"
              description="Identifie un produit puis lance son analyse. Tu retrouveras le résultat ici."
            />
          )}
        </>
      ) : (
        <>
          <Box className="scanner-methods">
            {[
              {
                id: "camera",
                icon: "camera",
                title: "Scanner un code",
                desc: "Avec ta caméra, en toute discrétion",
              },
              {
                id: "barcode",
                icon: "scan",
                title: "Saisir un code-barres",
                desc: "Quelques chiffres, c’est tout",
              },
              {
                id: "search",
                icon: "search",
                title: "Rechercher un produit",
                desc: "Par nom ou par marque",
              },
            ].map((method) => (
              <Button
                variant="plain"
                key={method.id}
                className={`scanner-method ${mode === method.id ? "selected" : ""}`}
                onClick={() => {
                  setMode(method.id as typeof mode);
                  setError("");
                }}
                aria-pressed={mode === method.id}
              >
                <Box className="smart-icon-tile">
                  <Icon name={method.icon} size={23} />
                </Box>
                <Box>
                  <Text as="h3">{method.title}</Text>
                  <Text>{method.desc}</Text>
                </Box>
                <Icon name="chevron" size={16} />
              </Button>
            ))}
          </Box>
          <Box className="scanner-workspace">
            <Box className="scanner-identification">
              <Panel>
                {mode === "barcode" && (
                  <>
                    <Text as="h2">Le petit code qui en dit plus</Text>
                    <Text className="smart-muted">EAN ou UPC de 8, 12 ou 13 chiffres.</Text>
                    <Box
                      as="form"
                      className="scanner-code-form"
                      onSubmit={(event: FormEvent<HTMLFormElement>) => {
                        event.preventDefault();
                        void identify();
                      }}
                    >
                      <Box className="smart-form-fields">
                        <Box as="label">
                          Code-barres
                          <Input
                            value={barcode}
                            onChange={(e) => {
                              setBarcode(e.target.value.replace(/\s/g, ""));
                              setError("");
                            }}
                            inputMode="numeric"
                            maxLength={13}
                            placeholder="Ex. 3600523614462"
                            required
                            aria-describedby="barcode-help"
                          />
                        </Box>
                      </Box>
                      <Button
                        variant="primary"
                        type="submit"
                        disabled={searching || analysisState === "loading"}
                      >
                        <Icon name="search" size={15} />
                        Rechercher
                      </Button>
                    </Box>
                    <Text id="barcode-help" className="smart-small-note">
                      Recherche sur Open Beauty Facts et dans les fiches Glow.
                    </Text>
                    <Button
                      variant="plain"
                      className="text-link"
                      disabled={searching}
                      onClick={() => {
                        setBarcode(exampleBarcode);
                        void identify(exampleBarcode);
                      }}
                    >
                      Essayer avec le sérum Glow
                      <Icon name="arrow" size={13} />
                    </Button>
                  </>
                )}
                {mode === "search" && (
                  <>
                    <Text as="h2">Un nom, une marque, une envie</Text>
                    <Box className="smart-form-fields">
                      <Box as="label">
                        Rechercher sur Open Beauty Facts
                        <Input
                          value={query}
                          placeholder="Nivea, sérum, crème hydratante…"
                          onChange={(e) => setQuery(e.target.value)}
                        />
                      </Box>
                    </Box>
                    <Box className="scanner-search-results">
                      {[...searchBeautyProducts(query), ...remoteResults].map((product) => (
                        <Button
                          variant="plain"
                          key={product.id}
                          disabled={analysisState === "loading"}
                          onClick={() => selectProduct(product)}
                        >
                          <ProductImage src={product.image} fallback={product.fallbackImage} alt="" />
                          <Box>
                            <Text as="strong">{product.name}</Text>
                            <Text>
                              {product.brand} · {product.inci.length ? `${product.inci.length} ingrédients` : product.category}
                            </Text>
                          </Box>
                          <Icon name="chevron" size={14} />
                        </Button>
                      ))}
                      {remoteSearching && <LoadingState message="Recherche sur Open Beauty Facts…" />}
                      {remoteSearchError && (
                        <Text className="smart-muted">
                          Open Beauty Facts ne répond pas pour le moment. Les fiches Glow restent
                          disponibles.
                        </Text>
                      )}
                      {!remoteSearching &&
                        !remoteSearchError &&
                        query.trim().length >= 3 &&
                        !remoteResults.length &&
                        !searchBeautyProducts(query).length && (
                          <Text className="smart-muted">
                            Aucun produit ne correspond. Tu peux coller une liste INCI ci-dessous.
                          </Text>
                        )}
                      {query.trim().length > 0 && query.trim().length < 3 && (
                        <Text className="smart-muted">Encore quelques lettres pour lancer la recherche…</Text>
                      )}
                    </Box>
                  </>
                )}
                {mode === "camera" && (
                  <>
                    <Text as="h2">Approche le code, tout doucement</Text>
                    <Text className="smart-muted">
                      La caméra n’est ouverte qu’après ton autorisation et ne transmet aucune image.
                    </Text>
                    <Box className={`scanner-camera ${camera === "ready" ? "ready" : ""}`}>
                      {camera === "ready" ? (
                        <>
                          <Video
                            ref={video}
                            autoPlay
                            muted
                            playsInline
                            aria-label="Aperçu local de la caméra"
                          />
                          <Box className="scanner-guide">
                            <Box className="scanner-sweep" />
                          </Box>
                        </>
                      ) : (
                        <>
                          <Icon name="camera" size={42} />
                          <Text>
                            {camera === "requesting"
                              ? "Autorisation de la caméra…"
                              : "Positionne le code-barres à l’intérieur du cadre"}
                          </Text>
                        </>
                      )}
                    </Box>
                    {camera === "ready" ? (
                      <>
                        <Text className="smart-small-note">
                          {canDetect
                            ? "Caméra prête · tiens le code-barres bien droit, à 10–15 cm, dans un endroit éclairé."
                            : "Préparation de la lecture des codes-barres…"}
                        </Text>
                        <Button onClick={stopCamera}>Fermer la caméra</Button>
                      </>
                    ) : (
                      <Button
                        variant="primary"
                        disabled={camera === "requesting"}
                        onClick={startCamera}
                      >
                        <Icon name="camera" size={16} />
                        Activer ma caméra
                      </Button>
                    )}
                    {cameraError && <ErrorState message={cameraError} onRetry={startCamera} />}
                    <Button
                      variant="plain"
                      className="text-link"
                      onClick={() => {
                        stopCamera();
                        setMode("barcode");
                      }}
                    >
                      Je préfère saisir le code
                      <Icon name="arrow" size={13} />
                    </Button>
                  </>
                )}
                {detectedCode && (
                  <Text className="smart-success-text" role="status">
                    Code détecté : {detectedCode}
                  </Text>
                )}
                {searching && (
                  <LoadingState message="Recherche sur Open Beauty Facts…" />
                )}
                {notFound && (
                  <EmptyState
                    icon="search"
                    title="Produit pas encore référencé"
                    description="Ce code est valide, mais ce produit n’est pas encore présent sur Open Beauty Facts. Tu peux utiliser la saisie INCI ci-dessous."
                  />
                )}
              </Panel>
              <Panel className="scanner-manual">
                <Box className="smart-row">
                  <Icon name="leaf" size={21} />
                  <Text as="h3">Tu as déjà la liste INCI ?</Text>
                </Box>
                <Text className="smart-muted">
                  Colle la composition, dans l’ordre de l’étiquette. Les noms inconnus resteront
                  sans score.
                </Text>
                <Box className="smart-form-fields">
                  <Box as="label">
                    Liste des ingrédients
                    <Textarea
                      value={manual}
                      onChange={(e) => setManual(e.target.value)}
                      maxLength={6000}
                      rows={4}
                      placeholder="Glycerin, Hyaluronic Acid, Niacinamide, Fragrance…"
                    />
                  </Box>
                </Box>
                <Button
                  disabled={!manual.trim() || analysisState === "loading" || searching}
                  onClick={useManual}
                >
                  Utiliser cette composition
                  <Icon name="arrow" size={14} />
                </Button>
                <Text className="smart-small-note">
                  80 ingrédients maximum · saisie personnelle non vérifiée.
                </Text>
              </Panel>
            </Box>
            <Box className="scanner-result">
              {identified ? (
                <Panel className="identified-product">
                  <Box className="smart-row spread">
                    <Text as="span" className="smart-kicker">
                      FICHE PRODUIT
                    </Text>
                    <StatusBadge tone={identified.inci.length ? "sage" : "gold"}>
                      {identified.inci.length ? "Composition disponible" : "Composition manquante"}
                    </StatusBadge>
                  </Box>
                  <Box className="identified-product-main">
                    <ProductImage
                      src={identified.image}
                      fallback={identified.fallbackImage}
                      alt={identified.name}
                    />
                    <Box>
                      <Text as="span" className="smart-kicker">
                        {identified.brand}
                      </Text>
                      <Text as="h2">{identified.name}</Text>
                      <Text className="smart-muted">
                        {identified.category} · {identified.barcode}
                      </Text>
                    </Box>
                  </Box>
                  <Text as="h3">Ce que contient cette fiche</Text>
                  {identified.inci.length ? (
                    <Box className="inci-tags">
                      {identified.inci.map((ingredient, index) => (
                        <Text key={`${ingredient}-${index}`} as="span">
                          {ingredient}
                        </Text>
                      ))}
                    </Box>
                  ) : (
                    <Text className="smart-muted">
                      La composition n’est pas disponible. Colle une liste INCI pour continuer, sans
                      déduire d’informations manquantes.
                    </Text>
                  )}
                  <Text className="smart-small-note">
                    Source :{" "}
                    {identified.sourceUrl ? (
                      <Link href={identified.sourceUrl} target="_blank" rel="noreferrer">
                        {identified.source}
                      </Link>
                    ) : (
                      identified.source
                    )}
                  </Text>
                  <Button
                    variant="primary"
                    className="full"
                    disabled={!identified.inci.length || analysisState === "loading"}
                    onClick={() => void analyze()}
                  >
                    <Icon name="leaf" size={17} />
                    {analysisState === "loading"
                      ? "Lecture des ingrédients…"
                      : "Analyser les ingrédients"}
                  </Button>
                </Panel>
              ) : (
                <Panel className="scanner-intro-panel">
                  <Box className="scanner-intro-icon">
                    <Icon name="leaf" size={43} />
                  </Box>
                  <Text as="span" className="eyebrow">
                    SAVOIR, C’EST CHOISIR PLUS SEREINEMENT
                  </Text>
                  <Text as="h2">
                    Derrière chaque étiquette,
                    <br />
                    <Text as="em">un peu plus de clarté.</Text>
                  </Text>
                  <Text>
                    Découvre le rôle des ingrédients, leurs points d’attention et les limites des
                    informations disponibles.
                  </Text>
                  <Box className="scanner-intro-marks">
                    <StatusBadge tone="sage">Open Beauty Facts</StatusBadge>
                    <StatusBadge tone="lilac">Sans verdict médical</StatusBadge>
                  </Box>
                  <Button
                    onClick={() => {
                      setBarcode(exampleBarcode);
                      setMode("barcode");
                      void identify(exampleBarcode);
                    }}
                  >
                    Découvrir un exemple
                    <Icon name="arrow" size={14} />
                  </Button>
                </Panel>
              )}
              {error && (
                <ErrorState
                  title="Un petit contretemps"
                  message={error}
                  onRetry={
                    analysisState === "error"
                      ? () => void analyze(identified)
                      : barcode
                        ? () => void identify()
                        : undefined
                  }
                />
              )}
            </Box>
          </Box>
          {(analysisState !== "idle" || ingredients.length > 0) && (
            <Box className="scanner-analysis">
              <Box className="smart-section-heading">
                <Text as="h2">Une composition, pas à pas</Text>
                <Text>
                  Chaque score indique un niveau d’attention, pas la sécurité du produit. Touche une
                  carte pour en savoir plus.
                </Text>
              </Box>
              {analysisState === "loading" && (
                <Panel>
                  <Box className="smart-row spread">
                    <LoadingState
                      message={`Lecture de l’ingrédient ${Math.min(ingredients.length + 1, identified?.inci.length || 0)}…`}
                    />
                    <Button
                      onClick={() => {
                        analysisController.current?.abort();
                        setAnalysisState("cancelled");
                      }}
                    >
                      Annuler
                    </Button>
                  </Box>
                  <Progress
                    max={identified?.inci.length || 1}
                    value={ingredients.length}
                    aria-label="Progression de l’analyse"
                  />
                </Panel>
              )}
              {analysisState === "cancelled" && (
                <InfoNotice>
                  Analyse annulée. Les cartes partielles ne constituent pas un bilan. Relance la
                  lecture des ingrédients pour terminer.
                </InfoNotice>
              )}
              <Box className="attention-legend">
                <Text as="span" className="level-low">
                  0–29 · Faible
                </Text>
                <Text as="span" className="level-moderate">
                  30–59 · Modérée
                </Text>
                <Text as="span" className="level-high">
                  60–100 · Élevée
                </Text>
                <Text as="span" className="level-unknown">
                  — · Données insuffisantes
                </Text>
              </Box>
              <Box className="ingredient-grid">
                {ingredients.map((ingredient, index) => (
                  <IngredientCard
                    key={`${ingredient.name}-${index}`}
                    ingredient={ingredient}
                    onSelect={() => setDetail(ingredient)}
                  />
                ))}
              </Box>
              {analysisState === "done" && (
                <Panel className="analysis-summary">
                  <Box className="smart-row">
                    <Box className="smart-icon-tile">
                      <Icon name="shield" size={25} />
                    </Box>
                    <Box>
                      <Text as="span" className="smart-kicker">
                        BILAN · ANALYSE TERMINÉE
                      </Text>
                      <Text as="h2">{summary.conclusion}</Text>
                    </Box>
                  </Box>
                  <Box className="analysis-metrics">
                    <Box>
                      <Text as="strong">{summary.count}</Text>
                      <Text>ingrédients lus</Text>
                    </Box>
                    <Box>
                      <Text as="strong">{summary.attention}</Text>
                      <Text>points d’attention</Text>
                    </Box>
                    <Box>
                      <Text as="strong">{summary.insufficient}</Text>
                      <Text>informations insuffisantes</Text>
                    </Box>
                  </Box>
                  <Text>
                    Confiance globale : {summary.confidence}. La concentration, les interactions, la
                    qualité des matières premières et l’exposition ne sont pas évaluées.
                  </Text>
                  <InfoNotice>
                    Plus d’attention ne veut pas dire « dangereux » ; un score bas ne garantit pas
                    l’absence de risque. En cas de doute ou de réaction, demande un avis
                    professionnel adapté.
                  </InfoNotice>
                </Panel>
              )}
            </Box>
          )}
        </>
      )}
      {detail && <IngredientDetails ingredient={detail} onClose={closeDetail} />}
    </Box>
  );
}
