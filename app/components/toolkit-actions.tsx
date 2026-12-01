"use client";

import Link from "next/link";
import {useBeforeUnloadWarning} from "@/app/components/use-before-unload-warning";

export function ToolkitNavigation({hasWork}:{hasWork:boolean}){
 useBeforeUnloadWarning(hasWork);
 return <Link href="/" prefetch={false} onClick={e=>{
  if(hasWork&&!window.confirm("Leave this teaching tool? Drafts are not saved in the Lesson Library. Export anything you need before leaving."))e.preventDefault();
 }} className="inline-flex min-h-11 items-center text-blue-700 underline">Dashboard</Link>;
}

// Call only from a user-initiated replacement action. No draft is changed here.
export function confirmDraftReplacement(hasDraft:boolean):boolean{
 return !hasDraft||window.confirm("Replace the current draft? Export anything you need before starting a new one.");
}

type ActionsProps={busy:boolean;manualLabel:string;generateLabel:string;onManual:()=>void};
export function AuthoringActions({busy,manualLabel,generateLabel,onManual}:ActionsProps){
 return <div className="space-y-3">
  <h2 className="text-base font-semibold text-slate-900">Choose how to start</h2>
  <div className="grid gap-3 sm:grid-cols-2">
   <div className="flex min-w-0 flex-col rounded-xl border border-blue-200 bg-blue-50 p-3">
    <p id="manual-authoring-help" className="mb-3 flex-1 text-sm leading-5 text-slate-700">Write your own content. No AI key required.</p>
    <button type="button" aria-describedby="manual-authoring-help" className="min-h-11 rounded-lg border border-blue-700 bg-white p-3 font-semibold text-blue-800 hover:bg-blue-50 disabled:opacity-50" onClick={onManual}>{manualLabel}</button>
   </div>
   <div className="flex min-w-0 flex-col rounded-xl border border-slate-200 bg-white p-3">
    <p id="ai-authoring-help" className="mb-3 flex-1 text-sm leading-5 text-slate-700">Use a configured AI provider. Usage may incur charges.</p>
    <button type="submit" aria-describedby="ai-authoring-help" className="min-h-11 rounded-lg bg-blue-700 p-3 font-semibold text-white hover:bg-blue-800 disabled:opacity-50">{busy?"Generating…":generateLabel}</button>
   </div>
  </div>
 </div>;
}
