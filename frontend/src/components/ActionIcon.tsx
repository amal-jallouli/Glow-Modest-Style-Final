import type { MouseEventHandler } from "react";
import Icon from "../Icon";
export default function ActionIcon({icon,label,onClick,disabled=false,danger=false}: {icon:string;label:string;onClick:MouseEventHandler<HTMLButtonElement>;disabled?:boolean;danger?:boolean}) {
  return <button type="button" className={`glow-action-icon${danger?" danger":""}`} title={label} aria-label={label} onClick={onClick} disabled={disabled}><Icon name={icon} size={17}/></button>;
}
