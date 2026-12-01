"use client";
import {useState} from "react";
import {decodeDraftFile,encodeDraftFile,MAX_DRAFT_BYTES,type DraftKind,type DraftData,type DraftFile} from "@/lib/draft-file";
import {confirmDraftReplacement} from "@/app/components/toolkit-actions";

type Props={kind:DraftKind;draft:DraftData|null;language:string;busy:boolean;onRestore:(file:DraftFile)=>void};
export function DraftTransfer({kind,draft,language,busy,onRestore}:Props){
 const [reading,setReading]=useState(false),[pending,setPending]=useState<DraftFile|null>(null),[message,setMessage]=useState("");
 const disabled=busy||reading;
 function download(){
  if(!draft||disabled)return;
  const json=encodeDraftFile(kind,language,draft);
  if(json===null){setMessage("Draft file exceeds format limits.");return;}
  const url=URL.createObjectURL(new Blob([json],{type:"application/json"}));
  const a=document.createElement("a");a.href=url;a.download="teachmate-"+kind+"-draft.json";
  try{document.body.appendChild(a);a.click();setMessage("Draft file download requested. Keep it private.");}
  finally{a.remove();window.setTimeout(()=>URL.revokeObjectURL(url),1000);}
 }
 async function choose(file:File){
  setPending(null);setMessage("");
  if(file.size>MAX_DRAFT_BYTES){setMessage("Draft file is too large.");return;}
  setReading(true);
  try{
   const parsed=decodeDraftFile(await file.text(),kind);
   if(!parsed){setMessage("Invalid or incompatible draft file. Current work is unchanged.");return;}
   setPending(parsed);
   setMessage("Draft file validated. Confirm Restore draft to load it.");
  }catch{setMessage("Unable to read draft file. Current work is unchanged.");}
  finally{setReading(false);}
 }
 function restore(){
  if(!pending||disabled||!confirmDraftReplacement(!!draft))return;
  onRestore(pending);setPending(null);setMessage("Draft restored. Complete and review it before Word or text export.");
 }
 return <section aria-label="Private draft files" className="mt-4 rounded-xl border border-slate-200 bg-white p-4">
  <h2 className="font-semibold">Save or reopen a private draft</h2>
  <p className="mt-1 text-sm text-slate-600">Save unfinished content as a readable JSON file, or reopen it later in this same tool. Keep the file private: it may contain answers. Class setup fields are not restored. Review is always required again.</p>
  <div className="mt-3 flex flex-wrap items-center gap-3">
   <button type="button" disabled={disabled||!draft} onClick={download} className="min-h-11 rounded-lg border border-blue-700 p-3 font-medium text-blue-700 disabled:opacity-50">Download draft file</button>
   <label className="block min-w-0 max-w-full text-sm">Choose draft file<input className="block max-w-full" type="file" accept=".json,application/json" disabled={disabled} onChange={e=>{const file=e.currentTarget.files?.[0];e.currentTarget.value="";if(file)void choose(file);}}/></label>
  </div>
  {pending&&<div className="mt-3 flex flex-wrap gap-3"><button type="button" disabled={disabled} onClick={restore} className="min-h-11 rounded-lg bg-blue-700 p-3 text-white disabled:opacity-50">Restore draft</button><button type="button" disabled={disabled} onClick={()=>{setPending(null);setMessage("Import canceled. Current work is unchanged.");}} className="min-h-11 rounded-lg border p-3">Cancel import</button></div>}
  {message&&<p role="status" className="mt-2 text-sm text-slate-700">{message}</p>}
 </section>;
}
