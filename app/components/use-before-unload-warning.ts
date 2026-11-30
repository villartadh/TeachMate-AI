"use client";

import {useEffect} from "react";

// Browser-controlled best-effort protection, not persistence. Register only
// while work is at risk and remove the listener on save or component unmount.
export function useBeforeUnloadWarning(active:boolean){
 useEffect(()=>{
  if(!active)return;
  const warn=(event:BeforeUnloadEvent)=>{
   event.preventDefault();
   event.returnValue=true;
  };
  window.addEventListener("beforeunload",warn);
  return ()=>window.removeEventListener("beforeunload",warn);
 },[active]);
}
