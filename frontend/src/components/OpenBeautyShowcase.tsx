import { useEffect, useState } from "react";
import Icon from "../Icon";
import ProductImage from "./ProductImage";
import { searchProducts, type OpenBeautyProduct } from "../api/openBeautyFacts";

/**
 * Bandeau de produits issus de l'API Open Beauty Facts (photos et compositions réelles).
 * Si l'API ne répond pas, le bandeau ne s'affiche pas ; si une photo manque, une image locale la remplace.
 */
export default function OpenBeautyShowcase({
  terms,
  title,
  subtitle,
  fallback,
  onAnalyze,
}: {
  terms: string;
  title: string;
  subtitle: string;
  fallback: string;
  onAnalyze?: () => void;
}) {
  const [items, setItems] = useState<OpenBeautyProduct[] | null>(null);
  useEffect(() => {
    const controller = new AbortController();
    searchProducts(terms, { pageSize: 4, withImage: true, signal: controller.signal })
      .then(setItems)
      .catch(() => setItems([]));
    return () => controller.abort();
  }, [terms]);

  if (items !== null && !items.length) return null;
  return (
    <section className="obf-showcase">
      <div className="section-heading">
        <div>
          <div className="section-title-row">
            <h2>{title}</h2>
            <span className="section-badge">OPEN BEAUTY FACTS</span>
          </div>
          <p>{subtitle}</p>
        </div>
        {onAnalyze && (
          <button className="text-link" onClick={onAnalyze}>
            Analyser un produit
            <Icon name="arrow" size={15} />
          </button>
        )}
      </div>
      <div className="product-grid">
        {(items ?? Array.from({ length: 4 }, () => null)).map((item, index) =>
          item ? (
            <article className="product-card obf-card" key={item.code}>
              <a
                className="product-photo"
                href={item.url}
                target="_blank"
                rel="noreferrer"
                aria-label={`Voir ${item.name} sur Open Beauty Facts`}
              >
                <ProductImage src={item.image} alt={item.name} fallback={fallback} loading="lazy" />
              </a>
              <div className="product-info">
                <div className="product-category">{item.brand || "Open Beauty Facts"}</div>
                <a className="product-name" href={item.url} target="_blank" rel="noreferrer">
                  {item.name}
                </a>
                <p>
                  {item.ingredientsText
                    ? `${item.ingredientsText.split(/[,;]/).length} ingrédients référencés`
                    : "Composition non renseignée"}
                </p>
                <span className="obf-code">EAN {item.code}</span>
              </div>
            </article>
          ) : (
            <article className="product-card obf-card obf-skeleton" key={`skeleton-${index}`} aria-hidden="true">
              <div className="product-photo" />
              <div className="product-info">
                <span />
                <span />
              </div>
            </article>
          ),
        )}
      </div>
    </section>
  );
}
