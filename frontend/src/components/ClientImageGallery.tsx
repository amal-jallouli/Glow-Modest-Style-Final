import { useEffect, useMemo, useState } from "react";
import Pagination from "./Pagination";
import catalogImageAssets from "../data/catalog-image-library.json";

type ImageAsset = {
  asset_key: string;
  partner_slug: string;
  category: string;
  label: string;
  original_name: string;
  image_url: string;
};

const initialAssets = catalogImageAssets as ImageAsset[];
const partnerNames: Record<string, string> = {
  "lune-modeste": "Lune Modeste",
  "atelier-nova": "Atelier Nova",
  "maison-eclat": "Maison Éclat",
};
const categoryNames: Record<string, string> = {
  HIJAB: "Hijabs",
  BOTTOM: "Pantalons",
  TOP: "Pulls et hauts",
  BAG: "Sacs",
  DRESS: "Total looks",
  MAKEUP: "Makeup",
  SKINCARE: "Skincare",
};

/** Galerie publique des 136 images importées de soa.zip.
 * Le manifeste est intégré au frontend : la galerie reste disponible même si l'API est indisponible.
 */
export default function ClientImageGallery({ query = "" }: { query?: string }) {
  const [page, setPage] = useState(1);
  const [assets, setAssets] = useState<ImageAsset[]>(initialAssets);
  useEffect(() => {
    let cancelled = false;
    fetch("/api/v1/catalog/media-assets").then(r => { if (!r.ok) throw new Error("Images indisponibles"); return r.json(); }).then((rows: import("../api/backoffice").CatalogMediaAsset[]) => {
      if (!cancelled) setAssets(rows.map(a => ({asset_key:a.assetKey,partner_slug:a.partnerSlug,category:a.category,label:a.label,original_name:a.originalName,image_url:a.imageUrl})));
    }).catch(()=>{});
    return () => { cancelled=true; };
  }, []);
  const PAGE_SIZE = 24;
  const visibleAssets = useMemo(() => {
    const term = query.trim().toLocaleLowerCase("fr");
    if (!term) return assets;
    return assets.filter((asset) => [
      asset.label,
      asset.original_name,
      asset.category,
      categoryNames[asset.category] || "",
      asset.partner_slug,
      partnerNames[asset.partner_slug] || "",
    ].some((value) => value.toLocaleLowerCase("fr").includes(term)));
  }, [query, assets]);

  const pageCount = Math.max(1, Math.ceil(visibleAssets.length / PAGE_SIZE));
  const currentPage = Math.min(page, pageCount);
  const pagedAssets = visibleAssets.slice((currentPage - 1) * PAGE_SIZE, currentPage * PAGE_SIZE);
  return (
    <section className="client-image-library" aria-labelledby="client-image-library-title">
      <div className="client-image-library-heading">
        <div>
          <span className="eyebrow">INSPIRATION DES BOUTIQUES</span>
          <h2 id="client-image-library-title">Toutes les photos des partenaires</h2>
          <p>Retrouve les images de toutes les boutiques partenaires, avec navigation par pages.</p>
        </div>
        <span className="client-image-library-count">{visibleAssets.length} / {assets.length} images</span>
      </div>
      {visibleAssets.length === 0 ? (
        <div className="client-image-library-empty">Aucune image ne correspond à ta recherche.</div>
      ) : (
        <div className="client-image-library-grid">
          {pagedAssets.map((asset) => (
            <article className="client-image-library-card" key={asset.asset_key}>
              <a className="client-image-library-photo" href={asset.image_url} target="_blank" rel="noreferrer" aria-label={`Afficher ${asset.label}`}>
                <img src={asset.image_url} alt={asset.label} loading="lazy" decoding="async" />
              </a>
              <div className="client-image-library-meta">
                <strong>{asset.label}</strong>
                <span>{partnerNames[asset.partner_slug] || asset.partner_slug}</span>
                <small>{categoryNames[asset.category] || asset.category}</small>
              </div>
            </article>
          ))}
        </div>
      )}
      <Pagination page={currentPage} total={visibleAssets.length} pageSize={PAGE_SIZE} onChange={setPage} />
      <p className="client-image-library-note">Ces photos sont une galerie d’inspiration. Pour acheter un article, choisis un produit du catalogue avec son prix et sa disponibilité.</p>
    </section>
  );
}
