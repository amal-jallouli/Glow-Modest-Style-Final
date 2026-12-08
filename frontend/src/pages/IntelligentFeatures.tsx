import type { Product } from "../data";
import type { Page } from "../lib/router";
import type { AssistantContext } from "../services/aiFashionAssistant";
import FashionAssistant from "./FashionAssistant";
import BeautyScanner from "./BeautyScanner";
import GlowChallenges from "./GlowChallenges";
import Icon from "../Icon";
import { Box, Button, Text } from "../components/glow-ui";
import "./intelligent-features.css";

export function SmartDiscover({ onNavigate }: { onNavigate: (page: Page) => void }) {
  return (
    <Box className="smart-discover">
      {[
        {
          page: "assistant",
          icon: "sparkles",
          title: "Un conseil, tout simplement",
          description: "Parle de tes envies à Glow.",
          label: "AI Assistant",
        },
        {
          page: "scanner",
          icon: "scan",
          title: "Lis entre les ingrédients",
          description: "Comprends ton rituel beauté.",
          label: "Beauty Scanner",
        },
        {
          page: "challenges",
          icon: "trophy",
          title: "Relève ton défi de la semaine",
          description: "Collectionne points et badges.",
          label: "Glow Challenges",
        },
      ].map((item) => (
        <Button
          key={item.page}
          variant="plain"
          className={`smart-discover-card discover-${item.page}`}
          onClick={() => onNavigate(item.page as Page)}
        >
          <Box className="smart-icon-tile">
            <Icon name={item.icon} size={23} />
          </Box>
          <Box>
            <Text as="span" className="smart-kicker">
              {item.label}
            </Text>
            <Text as="h3">{item.title}</Text>
            <Text>{item.description}</Text>
          </Box>
          <Icon name="arrow" size={16} />
        </Button>
      ))}
    </Box>
  );
}
export default function IntelligentFeatures(props: {
  page: Page;
  name: string;
  userId: string;
  catalog: Product[];
  profile: AssistantContext;
  onApplyProfile: (profile: AssistantContext) => void;
  onViewProduct: (product: Product) => void;
}) {
  if (!props.userId.startsWith("profile-")) {
    return ["assistant", "scanner", "challenges"].includes(props.page) ? (
      <Box className="panel"><Text as="h3">Connecte-toi pour accéder à ton espace personnalisé.</Text><a className="button primary" href="/connexion">Se connecter</a></Box>
    ) : null;
  }
  return (
    <Box>
      <Box className="smart-route" hidden={props.page !== "assistant"}>
        <FashionAssistant
          name={props.name}
          userId={props.userId}
          catalog={props.catalog}
          profile={props.profile}
          onApplyProfile={props.onApplyProfile}
          onViewProduct={props.onViewProduct}
        />
      </Box>
      <Box className="smart-route" hidden={props.page !== "scanner"}>
        <BeautyScanner active={props.page === "scanner"} />
      </Box>
      <Box className="smart-route" hidden={props.page !== "challenges"}>
        <GlowChallenges name={props.name} userId={props.userId} active={props.page === "challenges"} />
      </Box>
    </Box>
  );
}
