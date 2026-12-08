import { useCallback, useEffect, useMemo, useRef, useState, type DragEvent, type FormEvent } from "react";
import Icon from "../Icon";
import {
  canUnlockReward,
  challengeBadges,
  challengeRewards,
  type Challenge,
} from "../services/glowChallengesService";
import {
  getRewards,
  joinChallenge,
  listChallenges,
  listParticipationPhotos,
  submitProgressWithPhotos,
  type ParticipationPhoto,
  type RemoteChallenge,
} from "../api/challenges";
import { load, save } from "../lib/session";
import { getUserBenefits, type PromoCoupon, type BasketCoupon } from "../api/benefits";
import { partnerStoreNames, type Product } from "../data";
import { fetchCatalog } from "../api/catalog";
import { InfoNotice, FeatureHeading, LoadingState, StatusBadge } from "../components/SmartShared";
import { Box, Button, Panel, Progress, Text, Textarea } from "../components/glow-ui";

type ViewChallenge = Challenge & { progress: number; joined: boolean; completed: boolean };
type DraftPhoto = { id: string; file: File; previewUrl: string };

const MAX_PHOTOS = 1;
const MAX_PHOTO_SIZE = 8 * 1024 * 1024;
const ACCEPTED_IMAGE_TYPES = ["image/jpeg", "image/png"];

/** Présentation française des défis hebdomadaires générés par le Glow Challenges Service. */
const presentation: { prefix: string; title: string; description: string; unit: string; icon: string; accent: Challenge["accent"] }[] = [
  {
    prefix: "beige-week-",
    title: "Semaine en beige",
    description: "Compose et enregistre trois tenues beiges cette semaine.",
    unit: "tenues",
    icon: "hanger",
    accent: "rose",
  },
  {
    prefix: "one-hijab-three-looks-",
    title: "Un hijab, trois looks",
    description: "Porte un même hijab avec trois tenues différentes.",
    unit: "looks",
    icon: "flower",
    accent: "lilac",
  },
  {
    prefix: "budget-look-",
    title: "Défi petit budget",
    description: "Crée deux looks complets qui respectent ton budget.",
    unit: "looks",
    icon: "bag",
    accent: "sage",
  },
];
const categoryNames: Record<string, Challenge["category"]> = {
  STYLE: "Style",
  STYLING: "Inspiration",
  BUDGET: "Style",
  BEAUTY: "Beauté",
};

function deadline(endDate: string) {
  const date = new Date(`${endDate}T23:59:00`);
  if (Number.isNaN(date.getTime())) return "Fin de semaine";
  return `Jusqu’au ${date.toLocaleDateString("fr-FR", { weekday: "long", day: "numeric", month: "short" })} · 23:59`;
}

function fromRemote(item: RemoteChallenge): ViewChallenge {
  const style = presentation.find((entry) => item.challengeId.startsWith(entry.prefix));
  return {
    id: item.challengeId,
    title: style?.title || item.title,
    description: style?.description || item.description,
    category: categoryNames[item.category] || "Inspiration",
    points: item.pointsReward,
    goal: item.target,
    unit: style?.unit || "étapes",
    icon: style?.icon || "sparkles",
    deadline: deadline(item.endDate),
    accent: style?.accent || "rose",
    progress: item.currentProgress,
    joined: item.joined,
    completed: item.currentProgress >= item.target,
  };
}

function ProtectedPhoto({ photo }: { photo: ParticipationPhoto }) {
  const [url, setUrl] = useState("");
  useEffect(() => {
    const controller = new AbortController();
    let objectUrl = "";
    setUrl("");
    const token = sessionStorage.getItem("glow-client-token");
    if (!token || !photo.url.startsWith("/api/v1/challenges/")) return;
    fetch(photo.url, { headers: { Authorization: `Bearer ${token}` }, signal: controller.signal })
      .then(response => { if (!response.ok) throw new Error("Photo indisponible"); return response.blob(); })
      .then(blob => { if (!controller.signal.aborted) { objectUrl = URL.createObjectURL(blob); setUrl(objectUrl); } })
      .catch(() => {});
    return () => { controller.abort(); if (objectUrl) URL.revokeObjectURL(objectUrl); };
  }, [photo.url]);
  return url ? <a href={url} target="_blank" rel="noreferrer" title={photo.fileName}><img src={url} alt={`Preuve de participation : ${photo.fileName}`} loading="lazy" /></a> : null;
}

export default function GlowChallenges({ name, userId, active }: { name: string; userId: string; active: boolean }) {
  const [remote, setRemote] = useState<ViewChallenge[] | null>(null);
  const [remotePoints, setRemotePoints] = useState(0);
  const [remoteBadges, setRemoteBadges] = useState<string[]>([]);
  const [basketCoupons, setBasketCoupons] = useState<BasketCoupon[]>([]);
  const [promoCoupons, setPromoCoupons] = useState<PromoCoupon[]>([]);
  const [remotePhotos, setRemotePhotos] = useState<Record<string, ParticipationPhoto[]>>({});
  const [serviceError, setServiceError] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [pending, setPending] = useState<string | null>(null);
  const [claimed, setClaimed] = useState<string[]>(() => load("claimed-rewards", []));
  const [notice, setNotice] = useState("");
  const [participationChallenge, setParticipationChallenge] = useState<ViewChallenge | null>(null);
  const [draftPhotos, setDraftPhotos] = useState<DraftPhoto[]>([]);
  const [draftDescription, setDraftDescription] = useState("");
  const [budgetProducts, setBudgetProducts] = useState<Product[]>([]);
  const [budgetIds, setBudgetIds] = useState<number[]>([]);
  const [budgetSearch, setBudgetSearch] = useState("");
  const [budgetLoading, setBudgetLoading] = useState(false);
  const [budgetError, setBudgetError] = useState("");
  const [formError, setFormError] = useState("");
  const [draggingPhotos, setDraggingPhotos] = useState(false);
  const fileInputRef = useRef<HTMLInputElement>(null);
  const draftPhotosRef = useRef<DraftPhoto[]>([]);

  const refresh = useCallback(async () => {
    setIsLoading(true);
    try {
      const [items, rewards] = await Promise.all([listChallenges(userId), getRewards(userId)]);
      setRemote(items.map(fromRemote));
      setRemotePoints(rewards.totalPoints);
      setRemoteBadges(rewards.badges || []);
      try {
        const benefits = await getUserBenefits(userId);
        setPromoCoupons(benefits.promoCoupons || []);
        setBasketCoupons(benefits.basketCoupons || []);
      } catch {
        // Les défis restent visibles même si la récupération des coupons est momentanément indisponible.
        setPromoCoupons([]); setBasketCoupons([]);
      }
      const photosByChallenge: Record<string, ParticipationPhoto[]> = {};
      await Promise.all(items.filter((item) => item.joined).map(async (item) => {
        try {
          photosByChallenge[item.challengeId] = await listParticipationPhotos(item.challengeId, userId);
        } catch {
          // L’indisponibilité de la galerie ne doit pas masquer les défis ni la progression.
          photosByChallenge[item.challengeId] = [];
        }
      }));
      setRemotePhotos(photosByChallenge);
      setServiceError("");
    } catch {
      setRemote([]);
      setRemotePoints(0);
      setRemoteBadges([]);
      setPromoCoupons([]);
      setRemotePhotos({});
      setBasketCoupons([]);
      setServiceError("Le service Glow Challenges est indisponible. Ta participation n'a pas été enregistrée. Vérifie les conteneurs glow-challenges-service, challenges-db et api-gateway.");
    } finally {
      setIsLoading(false);
    }
  }, [userId]);
  useEffect(() => {
    if (active) void refresh();
  }, [active, refresh]);
  useEffect(() => save("claimed-rewards", claimed), [claimed]);
  useEffect(() => {
    draftPhotosRef.current = draftPhotos;
  }, [draftPhotos]);
  useEffect(
    () => () => draftPhotosRef.current.forEach((photo) => URL.revokeObjectURL(photo.previewUrl)),
    [],
  );

  const challenges: ViewChallenge[] = remote || [];
  const points = remotePoints;
  const badgeIds = challengeBadges
    .filter((badge) => remoteBadges.includes(badge.backendName))
    .map((badge) => badge.id);
  const completed = challenges.filter((challenge) => challenge.completed).length;
  const nextReward = challengeRewards.find((reward) => points < reward.points);
  const activeBadge = [...challengeBadges].reverse().find((badge) => badgeIds.includes(badge.id));
  const activity = useMemo(
    () => challenges.filter((challenge) => challenge.completed).map((challenge) => ({ challengeId: challenge.id, challenge })),
    [challenges],
  );

  function clearDraftPhotos() {
    draftPhotosRef.current.forEach((photo) => URL.revokeObjectURL(photo.previewUrl));
    draftPhotosRef.current = [];
    setDraftPhotos([]);
  }

  function openParticipation(challenge: ViewChallenge) {
    clearDraftPhotos();
    setDraftDescription("");
    setFormError("");
    setBudgetIds([]);
    setBudgetSearch("");
    setBudgetError("");
    setParticipationChallenge(challenge);
    if (challenge.id.startsWith("budget-look-")) {
      setBudgetLoading(true);
      setBudgetProducts([]);
      void fetchCatalog().then(items => setBudgetProducts(items.filter(item =>
        ["HIJAB", "CLOTHING", "TOP", "BOTTOM", "DRESS", "BAG", "ACCESSORY"].includes(item.code || ""))))
        .catch(() => setBudgetError("Catalogue indisponible. Ferme le formulaire et réessaie."))
        .finally(() => setBudgetLoading(false));
    }
  }

  function closeParticipation() {
    if (participationChallenge && pending === participationChallenge.id) return;
    setParticipationChallenge(null);
    clearDraftPhotos();
    setDraftDescription("");
    setFormError("");
  }

  function addPhotos(files: FileList | File[]) {
    const incoming = Array.from(files);
    if (!incoming.length) return;

    const currentPhotos = draftPhotosRef.current;
    const remaining = MAX_PHOTOS - currentPhotos.length;
    if (remaining <= 0) {
      setFormError(`Tu peux ajouter ${MAX_PHOTOS} photos maximum.`);
      return;
    }

    const accepted: DraftPhoto[] = [];
    let validationError = "";
    for (const file of incoming) {
      if (!ACCEPTED_IMAGE_TYPES.includes(file.type)) {
        validationError = "Format non accepté. Utilise une image JPG ou PNG.";
        continue;
      }
      if (file.size > MAX_PHOTO_SIZE) {
        validationError = `${file.name} dépasse la taille maximale de 8 Mo.`;
        continue;
      }
      if (accepted.length + currentPhotos.length >= MAX_PHOTOS) {
        validationError = `Tu peux ajouter ${MAX_PHOTOS} photos maximum.`;
        break;
      }
      accepted.push({
        id: `${file.name}-${file.lastModified}-${Math.random().toString(36).slice(2)}`,
        file,
        previewUrl: URL.createObjectURL(file),
      });
    }

    if (accepted.length) {
      const nextPhotos = [...currentPhotos, ...accepted];
      draftPhotosRef.current = nextPhotos;
      setDraftPhotos(nextPhotos);
    }
    setFormError(validationError);
    if (fileInputRef.current) fileInputRef.current.value = "";
  }

  function removePhoto(photoId: string) {
    const removed = draftPhotosRef.current.find((photo) => photo.id === photoId);
    if (removed) URL.revokeObjectURL(removed.previewUrl);
    const nextPhotos = draftPhotosRef.current.filter((photo) => photo.id !== photoId);
    draftPhotosRef.current = nextPhotos;
    setDraftPhotos(nextPhotos);
  }

  async function submitParticipation(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!participationChallenge) return;
    if (!draftPhotos.length) {
      setFormError("Ajoute au moins une photo pour illustrer ta participation.");
      return;
    }

    const challenge = participationChallenge;
    const isBudget = challenge.id.startsWith("budget-look-");
    if (isBudget && (budgetIds.length === 0 || budgetIds.length > 6)) {
      setFormError("Sélectionne de 1 à 6 articles du catalogue.");
      return;
    }
    const proofNote = (isBudget ? `PRODUCT_IDS:${budgetIds.join(",")}\n` : "") + draftDescription.trim();
    setPending(challenge.id);
    setFormError("");
    try {
      if (!challenge.joined) {
        const joined = await joinChallenge(challenge.id, userId);
        if (!joined.success) {
          setFormError(joined.message || "L'inscription au défi a échoué.");
          return;
        }
        setParticipationChallenge({ ...challenge, joined: true });
      }

      const result = await submitProgressWithPhotos(
        challenge.id,
        userId,
        proofNote,
        draftPhotos.map((photo) => photo.file),
      );
      if (!result.success) {
        setFormError(result.message || "Ta progression n'a pas pu être enregistrée.");
        await refresh();
        return;
      }

      setNotice(
        result.completed && result.pointsAwarded
          ? `Défi terminé : +${result.pointsAwarded} points${result.badgeUnlocked ? ` et le badge « ${result.badgeUnlocked} »` : ""}. Ton coupon de ${challenge.id.startsWith("beige-week-") ? 10 : challenge.id.startsWith("one-hijab-three-looks-") ? 20 : 30} % est disponible !`
          : result.message || "Photo validée et progression mise à jour !",
      );
      await refresh();
      window.dispatchEvent(new Event("glow:benefits-updated"));
      setParticipationChallenge(null);
      clearDraftPhotos();
      setDraftDescription("");
    } catch (error) {
      setFormError(error instanceof Error ? error.message : "Ta participation n’a pas pu être enregistrée. Vérifie ta connexion et réessaie.");
      await refresh();
    } finally {
      setPending(null);
    }
  }

  function claimReward(rewardId: string) {
    if (!canUnlockReward(points, rewardId)) return;
    setClaimed((current) => (current.includes(rewardId) ? current : [...current, rewardId]));
    setNotice("Avantage activé sur ton espace.");
  }

  return (
    <Box className="smart-feature challenge-feature">
      <FeatureHeading
        eyebrow="GLOW CHALLENGES · CETTE SEMAINE"
        title={name ? `À toi de jouer, ${name}` : "À toi de jouer"}
        description="Relève des défis de style et de beauté, collectionne des badges et débloque des attentions virtuelles."
      >
        <StatusBadge tone="gold">
          <Icon name="trophy" size={14} />
          {points} points
        </StatusBadge>
      </FeatureHeading>

      {serviceError && (
        <Box className="challenge-service-error">
          <InfoNotice>{serviceError}</InfoNotice>
          <Button variant="outline" disabled={isLoading} onClick={() => void refresh()}>
            {isLoading ? "Vérification…" : "Réessayer"}
          </Button>
        </Box>
      )}

      {notice && (
        <Box className="challenge-notice" role="status">
          <Icon name="check" size={16} />
          <Text>{notice}</Text>
          <Button variant="plain" aria-label="Fermer" onClick={() => setNotice("")}>
            <Icon name="close" size={14} />
          </Button>
        </Box>
      )}

      <Box className="challenge-overview">
        <Panel className="challenge-score-card">
          <Box
            className="challenge-score-ring"
            style={{ "--score": `${Math.min(points, 180) / 1.8}%` } as React.CSSProperties}
          >
            <Box>
              <Text as="strong">{points}</Text>
              <Text as="span">POINTS</Text>
            </Box>
          </Box>
          <Box>
            <Text as="span" className="smart-kicker">
              TON ÉLAN DE LA SEMAINE
            </Text>
            <Text as="h2">{activeBadge ? activeBadge.title : "Ton aventure commence"}</Text>
            <Text className="smart-muted">
              {completed} défi{completed > 1 ? "s" : ""} terminé{completed > 1 ? "s" : ""}
              {nextReward
                ? ` · encore ${nextReward.points - points} points avant ${nextReward.title}`
                : " · toutes les récompenses sont accessibles"}
            </Text>
          </Box>
        </Panel>
        <Panel className="challenge-badge-preview">
          <Box className="smart-row spread">
            <Box>
              <Text as="span" className="smart-kicker">
                MES BADGES
              </Text>
              <Text as="h2">
                {badgeIds.length} / {challengeBadges.length} collectionnés
              </Text>
            </Box>
            <Box className="challenge-badge-stack">
              {challengeBadges.map((badge) => (
                <Box
                  key={badge.id}
                  className={`challenge-mini-badge ${badgeIds.includes(badge.id) ? "unlocked" : ""}`}
                  title={`${badge.title} · ${badge.backendName}`}
                >
                  <Icon name={badge.icon} size={18} />
                </Box>
              ))}
            </Box>
          </Box>
          <Progress
            max={challengeBadges.length}
            value={badgeIds.length}
            aria-label="Progression des badges"
          />
          <Text className="smart-muted">
            Chaque palier atteint ajoute automatiquement son badge à ta collection.
          </Text>
        </Panel>
      </Box>

      <Box className="smart-section-heading">
        <Text as="span" className="smart-kicker">
          SÉLECTION HEBDOMADAIRE
        </Text>
        <Text as="h2">Trois façons de révéler ton style</Text>
        <Text>Participe à ton rythme. Chaque étape accomplie fait avancer ton objectif.</Text>
      </Box>
      {isLoading && <LoadingState message="Chargement des défis de la semaine…" />}

      {!isLoading && !serviceError && challenges.length === 0 && (
        <Panel className="challenge-empty-state">
          <Icon name="sparkles" size={24} />
          <Text as="h3">Aucun défi actif pour le moment</Text>
          <Text>Les prochains défis apparaîtront ici dès leur activation par le service.</Text>
        </Panel>
      )}
      <Box className="challenge-grid">
        {challenges.map((challenge) => {
          const isComplete = challenge.completed;
          const value = challenge.progress;
          const photos = remotePhotos[challenge.id] || [];
          return (
            <Panel key={challenge.id} className={`challenge-card accent-${challenge.accent}`}>
              <Box className="challenge-card-top">
                <Box className="smart-icon-tile">
                  <Icon name={challenge.icon} size={22} />
                </Box>
                <StatusBadge tone={challenge.accent}>+{challenge.points} points</StatusBadge>
              </Box>
              <Text as="span" className="smart-kicker">
                {challenge.category}
              </Text>
              <Text as="h3">{challenge.title}</Text>
              <Text>{challenge.description}</Text>
              <Box className="challenge-deadline">
                <Icon name="calendar" size={14} />
                <Text as="span">{challenge.deadline}</Text>
              </Box>
              <Box className="challenge-progress-copy">
                <Text as="strong">
                  {value} / {challenge.goal}
                </Text>
                <Text as="span">{challenge.unit}</Text>
              </Box>
              <Progress max={challenge.goal} value={value} aria-label={challenge.title} />
              {photos.length > 0 && (
                <Box className="challenge-saved-photos">
                  <Text as="strong">Mes photos ({photos.length})</Text>
                  <Box className="challenge-saved-photo-grid">
                    {photos.map((photo) => (
                      <ProtectedPhoto key={photo.photoId} photo={photo} />
                    ))}
                  </Box>
                </Box>
              )}
              {!challenge.joined ? (
                <Button
                  variant="primary"
                  className="full"
                  disabled={pending === challenge.id || Boolean(serviceError) || isLoading}
                  onClick={() => openParticipation(challenge)}
                >
                  Participer au défi
                  <Icon name="arrow" size={14} />
                </Button>
              ) : isComplete ? (
                <Button variant="soft" className="full" disabled>
                  <Icon name="check" size={15} />
                  Défi accompli
                </Button>
              ) : (
                <Button
                  variant="outline"
                  className="full"
                  disabled={pending === challenge.id || Boolean(serviceError) || isLoading}
                  onClick={() => openParticipation(challenge)}
                >
                  <Icon name="plus" size={14} />
                  Ajouter une progression
                </Button>
              )}
            </Panel>
          );
        })}
      </Box>

      <Panel className="challenge-coupon-card">
        <Text as="strong">Tes codes promo Challenges</Text>
        <Text>Beige Week : 10 % · One Hijab, Three Looks : 20 % · Budget Challenge : 30 %.</Text>
        {basketCoupons.length === 0 && <Text>Termine un challenge pour obtenir ton code promo personnel.</Text>}
        {basketCoupons.map(coupon => <Box key={coupon.challengeId} className="challenge-coupon-card">
          <Text as="strong">{coupon.challengeTitle} · −{coupon.discountPercent} %</Text>
          <Text as="strong" className="challenge-coupon-code">{coupon.couponCode}</Text>
          <Text>À saisir dans le formulaire de paiement. Une utilisation par code, non cumulable.</Text>
        </Box>)}
      </Panel>
      {promoCoupons.length > 0 && (
        <Box className="challenge-coupon-section">
          <Box className="smart-section-heading">
            <Text as="span" className="smart-kicker">
              TES AVANTAGES PARTENAIRES
            </Text>
            <Text as="h2">Tes tampons promo obtenus</Text>
            <Text>Chaque coupon est lié à un produit précis. Il s’applique automatiquement à cet article dans le catalogue.</Text>
          </Box>
          <Box className="challenge-coupon-grid">
            {promoCoupons.map((coupon) => {
              const partnerName = partnerStoreNames[coupon.partnerSlug] || coupon.partnerSlug.replace(/-/g, " ");
              const expiry = new Date(coupon.expiresAt);
              return (
                <Panel key={coupon.couponId} className="challenge-coupon-card">
                  <Box className="challenge-coupon-heading">
                    <Icon name="gift" size={20} />
                    <Text as="strong">Tampon promo obtenu</Text>
                    <span>−{coupon.discountPercent} %</span>
                  </Box>
                  <Text as="strong" className="challenge-coupon-code">{coupon.couponCode}</Text>
                  <Text>−{coupon.discountPercent} % sur une unité de « {coupon.productName} » · {partnerName}</Text>
                  <Text className="challenge-coupon-expiry">Valable jusqu’au {Number.isNaN(expiry.getTime()) ? "expiration indiquée dans ton compte" : expiry.toLocaleDateString("fr-FR")}</Text>
                </Panel>
              );
            })}
          </Box>
        </Box>
      )}

      <Box className="smart-section-heading challenge-reward-heading">
        <Text as="span" className="smart-kicker">
          LA BOUTIQUE DES ATTENTIONS
        </Text>
        <Text as="h2">Tes points ouvrent de nouveaux détails</Text>
        <Text>Les points ne sont pas dépensés : atteindre un palier suffit pour l’activer.</Text>
      </Box>

      <Box className="challenge-reward-grid">
        {challengeRewards.map((reward) => {
          const unlocked = canUnlockReward(points, reward.id);
          const isClaimed = claimed.includes(reward.id);
          return (
            <Panel key={reward.id} className={`challenge-reward ${unlocked ? "available" : ""}`}>
              <Box className="challenge-reward-icon">
                <Icon name={unlocked ? reward.icon : "lock"} size={23} />
              </Box>
              <Box className="challenge-reward-copy">
                <Text as="span" className="smart-kicker">
                  {reward.kind}
                </Text>
                <Text as="h3">{reward.title}</Text>
                <Text>{reward.description}</Text>
              </Box>
              <Box className="challenge-reward-action">
                <Text as="strong">{reward.points} pts</Text>
                <Button
                  variant={unlocked ? "soft" : "plain"}
                  disabled={!unlocked || isClaimed}
                  onClick={() => claimReward(reward.id)}
                >
                  {isClaimed
                    ? "Activé"
                    : unlocked
                      ? "Activer"
                      : `${reward.points - points} pts restants`}
                </Button>
              </Box>
            </Panel>
          );
        })}
      </Box>

      <Box className="challenge-bottom-grid">
        <Panel>
          <Box className="smart-section-title">
            <Box as="span">
              <Icon name="trophy" size={17} />
            </Box>
            <Box>
              <Text as="h2">Ma collection de badges</Text>
              <Text>Une petite trace de chaque étape accomplie.</Text>
            </Box>
          </Box>
          <Box className="challenge-badge-list">
            {challengeBadges.map((badge) => {
              const unlocked = badgeIds.includes(badge.id);
              return (
                <Box key={badge.id} className={unlocked ? "unlocked" : ""}>
                  <Box className="challenge-badge-medal">
                    <Icon name={unlocked ? badge.icon : "lock"} size={21} />
                  </Box>
                  <Text as="strong">{badge.title}</Text>
                  <Text as="span">{unlocked ? "Collectionné" : "À débloquer avec un défi"}</Text>
                </Box>
              );
            })}
          </Box>
        </Panel>
        <Panel>
          <Box className="smart-section-title">
            <Box as="span">
              <Icon name="history" size={17} />
            </Box>
            <Box>
              <Text as="h2">Mes derniers défis</Text>
              <Text>Tes défis accomplis cette semaine.</Text>
            </Box>
          </Box>
          {activity.length ? (
            <Box className="challenge-activity">
              {activity.map((item) => (
                <Box key={item.challengeId}>
                  <Box className="smart-icon-tile small">
                    <Icon name="check" size={14} />
                  </Box>
                  <Box>
                    <Text as="strong">{item.challenge.title}</Text>
                    <Text as="span">Terminé · +{item.challenge.points} points</Text>
                  </Box>
                </Box>
              ))}
            </Box>
          ) : (
            <Box className="challenge-empty-history">
              <Icon name="sparkles" size={25} />
              <Text as="strong">Ton premier succès apparaîtra ici</Text>
              <Text>Choisis un défi et ajoute ta progression pour commencer.</Text>
            </Box>
          )}
        </Panel>
      </Box>

      {participationChallenge && (
        <Box
          className="smart-modal-overlay challenge-modal-overlay"
          onClick={(event) => {
            if (event.target === event.currentTarget) closeParticipation();
          }}
        >
          <Box
            as="form"
            className="smart-dialog challenge-dialog"
            role="dialog"
            aria-modal="true"
            aria-labelledby="challenge-participation-title"
            onSubmit={submitParticipation}
          >
            <Button
              variant="plain"
              className="smart-dialog-close smart-icon-button"
              onClick={closeParticipation}
              aria-label="Fermer le formulaire"
              disabled={pending === participationChallenge.id}
            >
              <Icon name="close" size={20} />
            </Button>
            <Text as="span" className="smart-kicker">
              GLOW CHALLENGES · TA PARTICIPATION
            </Text>
            <Text as="h2" id="challenge-participation-title">
              {participationChallenge.joined ? "Ajouter une progression" : "Relève le défi !"}
            </Text>
            <Text className="challenge-dialog-intro">
              {participationChallenge.title} — ajoute une photo d’une tenue complète pour chaque étape. Gemini vérifiera les conditions du défi.
            </Text>

            <Box
              className={`challenge-upload-zone ${draggingPhotos ? "is-dragging" : ""}`}
              onDragOver={(event: DragEvent<HTMLDivElement>) => {
                event.preventDefault();
                setDraggingPhotos(true);
              }}
              onDragLeave={(event: DragEvent<HTMLDivElement>) => {
                if (event.currentTarget === event.target) setDraggingPhotos(false);
              }}
              onDrop={(event: DragEvent<HTMLDivElement>) => {
                event.preventDefault();
                setDraggingPhotos(false);
                addPhotos(event.dataTransfer.files);
              }}
            >
              <input
                ref={fileInputRef}
                id="challenge-photo-input"
                className="challenge-file-input"
                type="file"
                accept="image/jpeg,image/png"
                onChange={(event) => addPhotos(event.currentTarget.files || [])}
              />
              <label htmlFor="challenge-photo-input" className="challenge-upload-label">
                <span className="challenge-upload-icon">
                  <Icon name="camera" size={25} />
                </span>
                <strong>Ajoute tes photos</strong>
                <span>Glisse tes images ici ou parcours tes fichiers</span>
                <small>JPG ou PNG · 8 Mo maximum · une photo par étape</small>
              </label>
            </Box>

            {draftPhotos.length > 0 && (
              <Box className="challenge-photo-section">
                <Box className="smart-row spread">
                  <Text as="strong">Tes photos ({draftPhotos.length}/{MAX_PHOTOS})</Text>
                  <Button variant="plain" onClick={clearDraftPhotos}>
                    Tout retirer
                  </Button>
                </Box>
                <Box className="challenge-photo-grid">
                  {draftPhotos.map((photo) => (
                    <Box key={photo.id} className="challenge-photo-card">
                      <img src={photo.previewUrl} alt={`Aperçu de ${photo.file.name}`} />
                      <Text as="span" title={photo.file.name}>
                        {photo.file.name}
                      </Text>
                      <Button
                        variant="plain"
                        aria-label={`Retirer ${photo.file.name}`}
                        onClick={() => removePhoto(photo.id)}
                      >
                        <Icon name="trash" size={14} />
                      </Button>
                    </Box>
                  ))}
                </Box>
              </Box>
            )}

            {participationChallenge.id.startsWith("budget-look-") && (
              <Box className="challenge-description-field">
                <Text as="strong">Articles de ton look (1 à 6)</Text>
                <Text>Les prix sont vérifiés avec le catalogue et ton budget de profil.</Text>
                <input type="search" aria-label="Rechercher un article" placeholder="Rechercher un article…" value={budgetSearch} onChange={e => setBudgetSearch(e.currentTarget.value)} />
                {budgetLoading && <Text>Chargement du catalogue…</Text>}
                {budgetError && <Text>{budgetError}</Text>}
                <div style={{maxHeight: 220, overflowY: "auto", display: "grid", gap: 8}}>
                  {budgetProducts.filter(p => p.name.toLowerCase().includes(budgetSearch.toLowerCase()) || budgetIds.includes(p.id)).map(p => (
                    <label key={p.id} style={{display: "flex", alignItems: "center", gap: 8}}>
                      <input type="checkbox" checked={budgetIds.includes(p.id)} disabled={pending === participationChallenge.id || (budgetIds.length >= 6 && !budgetIds.includes(p.id))}
                        onChange={e => setBudgetIds(ids => e.target.checked ? [...ids,p.id] : ids.filter(id => id !== p.id))}/>
                      <span>{p.name} — {p.price.toFixed(2)} DT</span>
                    </label>
                  ))}
                </div>
                <Text>{budgetIds.length}/6 articles · Total indicatif : {budgetProducts.filter(p => budgetIds.includes(p.id)).reduce((sum,p) => sum+p.price,0).toFixed(2)} DT</Text>
              </Box>
            )}
            <Box className="challenge-description-field">
              <Text as="label" htmlFor="challenge-participation-description">
                Raconte-nous ta participation <span>(facultatif)</span>
              </Text>
              <Textarea
                id="challenge-participation-description"
                rows={3}
                maxLength={500}
                value={draftDescription}
                onChange={(event) => setDraftDescription(event.currentTarget.value)}
                placeholder="Décris ton look, les pièces choisies ou ton inspiration…"
              />
              <Text as="small">{draftDescription.length}/500 caractères</Text>
            </Box>

            <Box className="challenge-upload-disclaimer" role="note">
              <Icon name="info" size={16} />
              <Text>
                Ta photo sera transmise à Google Gemini pour analyse. Seules les preuves acceptées seront enregistrées avec ta progression. Les photos déjà validées pourront être comparées lors des prochaines étapes. Évite les informations personnelles sur les images.
              </Text>
            </Box>

            {formError && (
              <Box className="challenge-form-error" role="alert">
                <Icon name="info" size={15} />
                <Text>{formError}</Text>
              </Box>
            )}

            <Box className="challenge-dialog-actions">
              <Button
                variant="outline"
                onClick={closeParticipation}
                disabled={pending === participationChallenge.id}
              >
                Annuler
              </Button>
              <Button
                type="submit"
                variant="primary"
                disabled={pending === participationChallenge.id || draftPhotos.length === 0}
              >
                {pending === participationChallenge.id ? "Analyse Gemini en cours…" : "Envoyer ma participation"}
                {pending !== participationChallenge.id && <Icon name="arrow" size={14} />}
              </Button>
            </Box>
          </Box>
        </Box>
      )}
    </Box>
  );
}
