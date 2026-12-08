import { useEffect, useMemo, useState } from "react";
import Pagination from "../components/Pagination";
import ActionIcon from "../components/ActionIcon";
import type { ManagedUser } from "../api/backoffice";

type Participation = { userId: string; displayName: string | null; challengeId: string; title: string;
  category: string; progress: number; target: number; completed: boolean; startDate: string;
  endDate: string; updatedAt: string | null; photoCount: number };
const endpoint = "/api/v1/admin/challenges/participations";
const pageSize = 15;
export default function AdminChallengeParticipations({token,users,search}: {token:string;users:ManagedUser[];search:string}) {
  const [rows,setRows] = useState<Participation[]>([]);
  const [loading,setLoading] = useState(true);
  const [error,setError] = useState("");
  const [notice,setNotice] = useState("");
  const [version,setVersion] = useState(0);
  const [query,setQuery] = useState("");
  const [challenge,setChallenge] = useState("");
  const [status,setStatus] = useState("");
  const [from,setFrom] = useState("");
  const [to,setTo] = useState("");
  const [page,setPage] = useState(1);
  const [deleting,setDeleting] = useState(false);
  const clients = useMemo(() => new Map<string, ManagedUser>(users.filter(u=>u.role==="CLIENT").map(u=>[`profile-${u.id}`,u] as const)),[users]);
  useEffect(()=>{
    const controller = new AbortController();
    setLoading(true);setError("");
    fetch(endpoint,{headers:{Authorization:`Bearer ${token}`,Accept:"application/json"},signal:controller.signal})
      .then(async response=>{if(!response.ok) throw new Error(`Impossible de charger les participations (HTTP ${response.status}).`);return response.json() as Promise<Participation[]>;})
      .then(data=>{if(!controller.signal.aborted)setRows(data);})
      .catch((e:unknown)=>{if(!controller.signal.aborted){setRows([]);setError(e instanceof Error?e.message:"Chargement impossible.");}})
      .finally(()=>{if(!controller.signal.aborted)setLoading(false);});
    return ()=>controller.abort();
  },[token,version]);
  const options=useMemo(()=>Array.from(new Set(rows.map(r=>r.title))).sort(),[rows]);
  const nameOf=(r:Participation)=>clients.get(r.userId)?.fullName||r.displayName||(r.userId.startsWith("guest-")?"Visiteuse (sans compte)":r.userId);
  const filtered=rows.filter(r=>{
    const text=[nameOf(r),clients.get(r.userId)?.email||"",r.userId,r.title,r.category,r.challengeId].join(" ").toLowerCase();
    const date=r.updatedAt?.slice(0,10)||"";
    return [query,search].every(q=>text.includes(q.trim().toLowerCase())) && (!challenge||r.title===challenge)
      && (!status||(status==="done"?r.completed:!r.completed)) && (!from||(date!==""&&date>=from)) && (!to||(date!==""&&date<=to));
  });
  useEffect(()=>setPage(1),[query,search,challenge,status,from,to]);
  const currentPage=Math.min(page,Math.max(1,Math.ceil(filtered.length/pageSize)));
  async function remove(r:Participation) {
    if(!window.confirm(`Supprimer la participation de ${nameOf(r)} au challenge « ${r.title} » ? Les photos et les récompenses liées seront retirées. Les commandes déjà payées seront conservées.`))return;
    setDeleting(true);setError("");setNotice("");
    try {
      const params=new URLSearchParams({userId:r.userId,challengeId:r.challengeId});
      const response=await fetch(`${endpoint}?${params}`,{method:"DELETE",headers:{Authorization:`Bearer ${token}`}});
      if(!response.ok) throw new Error(`Suppression impossible (HTTP ${response.status}).`);
      setRows(previous=>previous.filter(x=>x.userId!==r.userId||x.challengeId!==r.challengeId));
      setNotice("Participation supprimée.");setVersion(v=>v+1);
    } catch(e:unknown){setError(e instanceof Error?e.message:"Suppression impossible.");} finally{setDeleting(false);}
  }
  return <section className="panel backoffice-section">
    <div className="backoffice-section-head"><div><span className="eyebrow">DÉFIS GLOW</span><h2>Suivi des challenges</h2><p>Participations de toutes les semaines, progression, dates et preuves enregistrées.</p></div><button className="button soft" disabled={loading||deleting} onClick={()=>setVersion(v=>v+1)}>Actualiser</button></div>
    <div className="backoffice-overview-grid">
      {[ ["Participations",rows.length],["Clientes identifiées",new Set(rows.filter(r=>clients.has(r.userId)).map(r=>r.userId)).size],["En cours",rows.filter(r=>!r.completed).length],["Terminées",rows.filter(r=>r.completed).length] ].map(([label,count])=><div className="panel-soft backoffice-overview-card" key={label}><span>{label}</span><strong>{count}</strong></div>)}
    </div>
    <div className="backoffice-form panel-soft"><div className="backoffice-form-grid">
      <label className="wide">Rechercher<input placeholder="Nom, e-mail, défi ou identifiant…" value={query} onChange={e=>setQuery(e.target.value)}/></label>
      <label>Challenge<select value={challenge} onChange={e=>setChallenge(e.target.value)}><option value="">Tous les challenges</option>{options.map(title=><option key={title}>{title}</option>)}</select></label>
      <label>Statut<select value={status} onChange={e=>setStatus(e.target.value)}><option value="">Tous les statuts</option><option value="ongoing">En cours</option><option value="done">Terminé</option></select></label>
      <label>Dernière activité depuis<input type="date" value={from} onChange={e=>setFrom(e.target.value)}/></label>
      <label>Dernière activité jusqu'au<input type="date" value={to} onChange={e=>setTo(e.target.value)}/></label>
    </div><div className="backoffice-form-actions"><button className="button soft" onClick={()=>{setQuery("");setChallenge("");setStatus("");setFrom("");setTo("");setPage(1);}}>Réinitialiser les filtres locaux</button></div></div>
    {error&&<p className="backoffice-error" role="alert">{error}</p>}{notice&&<p role="status">{notice}</p>}
    {from&&to&&from>to&&<p className="backoffice-error">La date de début doit précéder la date de fin.</p>}
    {loading?<p>Chargement des participations…</p>:<><p>{filtered.length} participation(s) sur {rows.length}</p>{!filtered.length?<div className="backoffice-empty">Aucune participation correspondant aux filtres.</div>:<div className="backoffice-table-wrap"><table className="backoffice-table"><thead><tr><th>Cliente</th><th>Challenge / semaine</th><th>Progression</th><th>Statut</th><th>Photos</th><th>Dernière activité</th><th>Actions</th></tr></thead><tbody>
    {filtered.slice((currentPage-1)*pageSize,currentPage*pageSize).map(r=><tr key={JSON.stringify([r.userId,r.challengeId])}><td><strong>{nameOf(r)}</strong><small style={{display:"block"}}>{clients.get(r.userId)?.email||r.userId}</small></td><td><strong>{r.title}</strong><small style={{display:"block"}}>{r.startDate} – {r.endDate}</small></td><td>{r.progress} / {r.target}</td><td><span className={r.completed?"status-active":"status-low"}>{r.completed?"Terminé":"En cours"}</span></td><td>{r.photoCount}</td><td>{r.updatedAt?new Date(r.updatedAt).toLocaleString("fr-TN"):"—"}</td><td><div className="backoffice-actions"><ActionIcon icon="trash" label="Supprimer la participation" danger disabled={deleting} onClick={()=>void remove(r)}/></div></td></tr>)}
    </tbody></table></div>}<Pagination page={currentPage} total={filtered.length} pageSize={pageSize} onChange={setPage}/></>}
  </section>;
}
