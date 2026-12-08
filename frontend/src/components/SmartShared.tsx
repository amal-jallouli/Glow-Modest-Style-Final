import type { Product } from "../data";
import Icon from "../Icon";
import { Box, Button, Panel, Progress, Text } from "./glow-ui";
import ProductImage from "./ProductImage";

export function StatusBadge({
  children,
  tone = "rose",
}: {
  children: React.ReactNode;
  tone?: "rose" | "sage" | "lilac" | "gold";
}) {
  return (
    <Box as="span" className={`smart-badge tone-${tone}`}>
      <Box as="i" />
      {children}
    </Box>
  );
}
export function FeatureHeading({
  eyebrow,
  title,
  description,
  children,
}: {
  eyebrow: string;
  title: string;
  description: string;
  children?: React.ReactNode;
}) {
  return (
    <Box className="smart-heading">
      <Box>
        <Text as="span" className="eyebrow">
          {eyebrow}
        </Text>
        <Text as="h1">{title}</Text>
        <Text>{description}</Text>
      </Box>
      {children}
    </Box>
  );
}
export function InfoNotice({ children }: { children: React.ReactNode }) {
  return (
    <Box className="smart-demo">
      <Icon name="info" size={16} />
      <Text>{children}</Text>
    </Box>
  );
}
export function SmartProductCard({
  product,
  onView,
  onSelect,
  selected,
  compact = false,
}: {
  product: Product;
  onView?: (product: Product) => void;
  onSelect?: () => void;
  selected?: boolean;
  compact?: boolean;
}) {
  return (
    <Box
      as="article"
      className={`smart-product ${compact ? "compact" : ""} ${selected ? "selected" : ""}`}
    >
      <Box className="smart-product-image">
        <ProductImage product={product} loading="lazy" />
        {selected && (
          <Box as="span" className="smart-selected-mark">
            <Icon name="check" size={14} />
          </Box>
        )}
      </Box>
      <Box className="smart-product-copy">
        <Text as="span" className="smart-kicker">
          {product.category}
        </Text>
        <Text as="h3">{product.name}</Text>
        <Box className="smart-product-price">
          <Text as="strong">
            {product.price} <Text as="small">DT</Text>
          </Text>
          {onView && (
            <Button variant="plain" className="text-link" onClick={() => onView(product)}>
              Voir le produit
              <Icon name="arrow" size={13} />
            </Button>
          )}
        </Box>
        {onSelect && (
          <Button variant={selected ? "soft" : "outline"} className="full" onClick={onSelect}>
            <Icon name={selected ? "check" : "plus"} size={14} />
            {selected ? "Sélectionné" : "Sélectionner"}
          </Button>
        )}
      </Box>
    </Box>
  );
}
export function EmptyState({
  icon = "sparkles",
  title,
  description,
  children,
}: {
  icon?: string;
  title: string;
  description: string;
  children?: React.ReactNode;
}) {
  return (
    <Box className="smart-empty">
      <Box className="smart-empty-icon">
        <Icon name={icon} size={28} />
      </Box>
      <Text as="h3">{title}</Text>
      <Text>{description}</Text>
      {children}
    </Box>
  );
}
export function ErrorState({
  title = "Un petit contretemps",
  message,
  onRetry,
}: {
  title?: string;
  message: string;
  onRetry?: () => void;
}) {
  return (
    <Box className="smart-error" role="alert">
      <Icon name="info" size={19} />
      <Box>
        <Text as="strong">{title}</Text>
        <Text>{message}</Text>
        {onRetry && (
          <Button variant="plain" className="text-link" onClick={onRetry}>
            <Icon name="refresh" size={13} />
            Réessayer
          </Button>
        )}
      </Box>
    </Box>
  );
}
export function LoadingState({ message }: { message: string }) {
  return (
    <Box className="smart-loading" role="status">
      <Box className="smart-loader" />
      <Text>{message}</Text>
    </Box>
  );
}
export function ProgressIndicator({
  steps,
  current,
  title,
}: {
  steps: readonly string[];
  current: number;
  title: string;
}) {
  return (
    <Panel className="smart-progress-panel">
      <Box className="smart-row">
        <Text as="h3">{title}</Text>
        <StatusBadge tone="lilac">
          {Math.min(current, steps.length)} / {steps.length}
        </StatusBadge>
      </Box>
      <Progress max={steps.length} value={current} aria-label={title} />
      <Box className="smart-progress-steps">
        {steps.map((step, index) => (
          <Box
            key={step}
            className={`smart-progress-step ${index < current ? "done" : ""} ${index === current ? "now" : ""}`}
          >
            <Box as="span">{index < current ? <Icon name="check" size={13} /> : index + 1}</Box>
            <Text>{step}</Text>
          </Box>
        ))}
      </Box>
    </Panel>
  );
}
