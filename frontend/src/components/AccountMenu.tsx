import { useEffect, useRef, useState } from "react";
import Icon from "../Icon";
export default function AccountMenu({name, onProfile, onLogout}: {name:string;onProfile:()=>void;onLogout:()=>void}) {
  const [open,setOpen]=useState(false);
  const root=useRef<HTMLDivElement>(null);
  useEffect(()=>{
    if(!open)return;
    const close=(event:PointerEvent)=>{if(event.target instanceof Node && !root.current?.contains(event.target))setOpen(false);};
    const key=(event:KeyboardEvent)=>{if(event.key==="Escape")setOpen(false);};
    document.addEventListener("pointerdown",close);document.addEventListener("keydown",key);
    return ()=>{document.removeEventListener("pointerdown",close);document.removeEventListener("keydown",key);};
  },[open]);
  return <div className="glow-account-menu" ref={root}>
    <button type="button" className="glow-account-trigger" onClick={()=>setOpen(v=>!v)} aria-label={`Compte de ${name}`} aria-expanded={open}>
      <span className="avatar small-avatar">{name[0]?.toUpperCase()||"G"}</span><span className="glow-account-name">{name}</span><Icon name="down" size={14}/>
    </button>
    {open&&<div className="glow-account-dropdown"><button type="button" onClick={()=>{setOpen(false);onProfile();}}><Icon name="user" size={16}/> Profil</button><button type="button" onClick={()=>{setOpen(false);onLogout();}}><Icon name="logout" size={16}/> Déconnexion</button></div>}
  </div>;
}
