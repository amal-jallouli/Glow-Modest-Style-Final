import "./Pagination.css";

type Props = { page: number; total: number; pageSize: number; onChange: (page: number) => void };
export default function Pagination({ page, total, pageSize, onChange }: Props) {
  const pages = Math.max(1, Math.ceil(total / pageSize));
  if (pages <= 1) return null;
  const current = Math.min(page, pages);
  const first = (current - 1) * pageSize + 1;
  const last = Math.min(current * pageSize, total);
  return (
    <nav className="glow-pagination" aria-label="Pagination">
      <span>{first}–{last} sur {total}</span>
      <div className="glow-pagination-actions">
        <button type="button" disabled={current <= 1} onClick={() => onChange(current - 1)}>Précédent</button>
        <span>Page {current} / {pages}</span>
        <button type="button" disabled={current >= pages} onClick={() => onChange(current + 1)}>Suivant</button>
      </div>
    </nav>
  );
}
