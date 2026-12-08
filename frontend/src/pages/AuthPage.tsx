import { useState, type FormEvent } from "react";
import Icon from "../Icon";
import { normalizeProfile } from "../services/profileService";
import { registerAccount, loginAccount, getProfile, type RemoteProfile } from "../api/profile";
import "./AuthPage.css";

type Props = {
  mode: "login" | "signup";
  onModeChange: (mode: "login" | "signup") => void;
  onComplete: (profile: RemoteProfile, created: boolean) => void;
  onGuest: () => void;
  onBackoffice: (role: "ADMIN" | "PARTNER") => void;
  preferences: { style: string; colors: string; budget: number };
  catalogOnline: boolean | null;
};
const styles = ["Minimaliste chic", "Soft & féminin", "Élégant", "Casual confortable"];

/**
 * Connexion / inscription reliées au Profile Service.
 * Connexion commune : le serveur authentifie et détermine le rôle.
 */
export default function AuthPage({ mode, onModeChange, onComplete, onGuest, onBackoffice, preferences }: Props) {
  const signup = mode === "signup";
  const [firstName, setFirstName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [style, setStyle] = useState(preferences.style);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;
    if (signup && !firstName.trim()) {
      setError("Ajoute ton prénom pour personnaliser ton espace.");
      return;
    }
    setBusy(true);
    setError("");
    try {
      const profile = normalizeProfile({ name: firstName, style, colors: preferences.colors, budget: preferences.budget });
      const result = signup
        ? await registerAccount({
          fullName: profile.name, email: email.trim(), stylePreference: profile.style,
          favoriteColors: profile.colors, budget: profile.budget,
        }, password)
        : await loginAccount(email, password);
      if (result.user.role === "ADMIN" || result.user.role === "PARTNER") {
        sessionStorage.removeItem("glow-client-token");
        sessionStorage.setItem("glow-backoffice-token", result.token);
        onBackoffice(result.user.role);
        return;
      }
      if (result.user.role !== "CLIENT") throw new Error("Rôle de compte inconnu.");
      sessionStorage.removeItem("glow-backoffice-token");
      sessionStorage.setItem("glow-client-token", result.token);
      const current = await getProfile(result.user.id);
      onComplete(current, signup);
    } catch (failure) {
      sessionStorage.removeItem("glow-client-token");
      const status = (failure as { status?: number }).status;
      setError(
        status === 409
          ? "Un espace existe déjà avec cette adresse. Connecte-toi pour le retrouver."
          : status === 401 || status === 403
            ? "Identifiants incorrects ou compte inactif. Pour un ancien compte client sans mot de passe, contacte l’administrateur."
            : status === 400
              ? "Vérifie les informations saisies (e-mail et mot de passe d’au moins 8 caractères à l’inscription)."
              : "Le service de profils est momentanément indisponible. Réessaie dans un instant.",
      );
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="auth-page">
      <header className="auth-topbar">
        <button className="auth-wordmark" onClick={onGuest} aria-label="Glow et Modest, accueil">
          glow<span>&</span>modest<small>STYLE THAT FEELS LIKE YOU</small>
        </button>
        <button className="auth-back" onClick={onGuest}>
          <Icon name="arrow" size={16} /> Retour à l’inspiration
        </button>
      </header>
      <div className="auth-layout">
        <aside className="auth-story">
          <span className="auth-story-tag">
            <Icon name="sparkles" size={15} /> UN UNIVERS QUI TE RESSEMBLE
          </span>
          <div className="auth-art">
            <img
              src="/glow-illustration-complete.jpg"
              alt="Illustration aquarelle complète : femme en hijab, maquillage et sérum"
              width={1024}
              height={1024}
            />
          </div>
          <div className="auth-story-copy">
            <h2>
              Ta beauté. Tes envies.
              <br />
              <em>Ton petit monde à toi.</em>
            </h2>
            <p>
              Des looks modestes, des rituels doux et une touche
              <br className="desktop-break" /> de glow pour chaque jour.
            </p>
          </div>
          <div className="auth-story-features">
            <span>
              <Icon name="hanger" size={17} /> Looks personnalisés
            </span>
            <span>
              <Icon name="drop" size={17} /> Rituels beauté
            </span>
            <span>
              <Icon name="heart" size={17} /> Coups de cœur
            </span>
          </div>
        </aside>
        <section className="auth-form-side">
          <div className="auth-form-wrap">
            <span className="auth-demo-badge">
              <span className="status-dot" /> {signup ? "NOUVEL ESPACE" : "MON ESPACE GLOW"}
            </span>
            <div className="auth-tabs" aria-label="Choisir un écran">
              <button
                className={!signup ? "active" : ""}
                onClick={() => onModeChange("login")}
                aria-current={!signup ? "page" : undefined}
              >
                Connexion
              </button>
              <button
                className={signup ? "active" : ""}
                onClick={() => onModeChange("signup")}
                aria-current={signup ? "page" : undefined}
              >
                Inscription
              </button>
            </div>
            <div className="auth-intro">
              <span className="eyebrow">
                {signup ? "UNE JOLIE HISTOIRE COMMENCE" : "HEUREUSES DE TE RETROUVER"}
              </span>
              <h1>{signup ? "Bienvenue dans ton univers." : "Un plaisir de te revoir."}</h1>
              <p>
                {signup
                  ? "Quelques petits détails, et place à tes envies."
                  : "Retrouve ton inspiration et tes petits rituels préférés."}
              </p>
            </div>
            <form className="auth-form" onSubmit={submit}>
              {signup && (
                <label htmlFor="auth-name">
                  Ton prénom
                  <span className="auth-input">
                    <Icon name="user" size={18} />
                    <input
                      id="auth-name"
                      autoComplete="given-name"
                      value={firstName}
                      onChange={(e) => setFirstName(e.target.value)}
                      placeholder="Comment t’appelles-tu ?"
                      required
                      maxLength={30}
                    />
                  </span>
                </label>
              )}
              <label htmlFor="auth-email">
                Adresse e-mail
                <span className="auth-input">
                  <Icon name="mail" size={18} />
                  <input
                    id="auth-email"
                    type="email"
                    autoComplete="email"
                    value={email}
                    onChange={(e) => {
                      setEmail(e.target.value);
                      setError("");
                    }}
                    placeholder="toi@exemple.com"
                    required
                  />
                </span>
              </label>
              <label htmlFor="auth-password">
                Mot de passe
                <span className="auth-input">
                  <Icon name="lock" size={18} />
                  <input id="auth-password" type="password"
                    autoComplete={signup ? "new-password" : "current-password"}
                    value={password} onChange={(e) => { setPassword(e.target.value); setError(""); }}
                    minLength={signup ? 8 : undefined} maxLength={72}
                    placeholder={signup ? "Au moins 8 caractères" : "Ton mot de passe"} required />
                </span>
              </label>
              {signup && (
                <>
                  <label htmlFor="auth-style">
                    Ton style de cœur
                    <span className="auth-input">
                      <Icon name="hanger" size={18} />
                      <select
                        id="auth-style"
                        value={style}
                        onChange={(e) => setStyle(e.target.value)}
                      >
                        {styles.map((item) => (
                          <option key={item}>{item}</option>
                        ))}
                      </select>
                    </span>
                    <small>Tu pourras l’ajuster à tout moment depuis ton profil.</small>
                  </label>
                  <label className="auth-consent">
                    <input type="checkbox" required />
                    <span>
                      J’accepte que mon prénom, mon e-mail et mes préférences de style soient
                      enregistrés dans mon profil Glow.
                    </span>
                  </label>
                </>
              )}
              {error && (
                <p className="auth-error" id="auth-error" role="alert">
                  <Icon name="info" size={15} />
                  {error}
                </p>
              )}
              <button className="button primary auth-submit" type="submit" disabled={busy}>
                {busy ? "Un instant…" : signup ? "Créer mon espace" : "Me connecter"}
                <Icon name="arrow" size={18} />
              </button>
            </form>
            <div className="auth-divider">
              <span /> ou découvre simplement <span />
            </div>
            <button className="button auth-guest" onClick={onGuest}>
              <Icon name="flower" size={18} /> Explorer sans compte
            </button>
            <p className="auth-switch">
              {signup ? "Déjà une envie de revenir ?" : "Pas encore dans la communauté ?"}{" "}
              <button onClick={() => onModeChange(signup ? "login" : "signup")}>
                {signup ? "Se connecter" : "Créer mon espace"}
              </button>
            </p>
            <div className="auth-privacy">
              <Icon name="shield" size={18} />
              <p>
                <strong>Ton espace, en toute simplicité.</strong> Glow enregistre uniquement ton
                prénom, ton e-mail et tes préférences de style. Ton mot de passe est vérifié
                par le serveur et stocké sous forme hachée.
              </p>
            </div>
          </div>
        </section>
      </div>
      <div className="auth-footer">
        <span>GLOW & MODEST STYLE</span>
        <p>Un peu de douceur, beaucoup de toi.</p>
        <span>MODE MODESTE · BEAUTÉ · CONFIANCE</span>
      </div>
    </div>
  );
}
