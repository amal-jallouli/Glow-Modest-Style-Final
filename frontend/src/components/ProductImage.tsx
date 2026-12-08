import { useEffect, useState, type ImgHTMLAttributes } from "react";
import type { Product } from "../data";
import { fallbackImage } from "../api/catalog";

type Props = Omit<ImgHTMLAttributes<HTMLImageElement>, "src"> & {
  product?: Product;
  src?: string | null;
  category?: string;
  fallback?: string;
};

/**
 * Image avec solution de remplacement : si l'image (catalogue, API externe) est absente
 * ou ne se charge pas, une image locale adaptée à la catégorie est affichée.
 */
export default function ProductImage({ product, src, category, fallback, alt, ...props }: Props) {
  const replacement = fallback || fallbackImage(category || product?.category || "");
  const initial = src ?? product?.image ?? replacement;
  const [current, setCurrent] = useState(initial || replacement);
  useEffect(() => setCurrent(initial || replacement), [initial, replacement]);
  return (
    <img
      {...props}
      src={current}
      alt={alt ?? product?.name ?? ""}
      onError={() => {
        if (current !== replacement) setCurrent(replacement);
      }}
    />
  );
}
