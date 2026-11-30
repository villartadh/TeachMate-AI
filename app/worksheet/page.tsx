"use client";
import {useState} from "react";
import Link from "next/link";
import {parseWorksheet,type Worksheet} from "@/lib/worksheet";
import {documentPackage,paragraph} from "@/lib/lesson-docx";
export default function WorksheetPage(){
 const [gradeLevel,setGrade]=useState("Grade 5"),[subject,setSubject]=useState("Filipino"),[topic,setTopic]=useState(""),[competency,setCompetency]=useState(""),[count,setCount]=useState(10),[language,setLanguage]=useState("Filipino");
 const [busy,setBusy]=useState(false),[error,setError]=useState(""),[draft,setDraft]=useState<Worksheet|null>(null),[reviewed,setReviewed]=useState(false);
 const valid=draft?parseWorksheet(draft,draft.items.length):null;
 function edit(value:Worksheet){setDraft(value);setReviewed(false);}
 async function generate(e:React.SubmitEvent<HTMLFormElement>){
 e.preventDefault();if(busy)return;setBusy(true);setError("");setReviewed(false);
 try{const r=await fetch("/api/generate-worksheet",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({gradeLevel,subject,topic,competency,count,language})});const data=await r.json();if(!r.ok||!data.success)throw Error(data.error||"Generation failed.");const w=parseWorksheet(data.worksheet,count);if(!w)throw Error("Invalid worksheet.");edit(w);}catch(e){setError(e instanceof Error?e.message:"Generation failed.");}finally{setBusy(false);}
 }
 function download(key:boolean){
 if(!valid||!reviewed||busy)return;
 const body=[paragraph(valid.title,true),paragraph("Name: ____________________    Score: ______"),paragraph(valid.instructions),...valid.items.flatMap((v,i)=>[paragraph((i+1)+". "+v.activity),paragraph("________________________________________")])];
 if(key)body.push(paragraph("Answer Key",true),...valid.items.map((v,i)=>paragraph((i+1)+". "+v.answer)));
 const url=URL.createObjectURL(new Blob([new Uint8Array(documentPackage(body.join(""))).buffer],{type:"application/vnd.openxmlformats-officedocument.wordprocessingml.document"}));const a=document.createElement("a");a.href=url;a.download=key?"worksheet-teacher.docx":"worksheet-student.docx";try{document.body.appendChild(a);a.click();}finally{a.remove();window.setTimeout(()=>URL.revokeObjectURL(url),1000);}
 }
 const field="mt-1 block w-full rounded-lg border border-gray-300 p-3";
 return <main className="min-h-screen bg-slate-50 p-4 text-gray-900 sm:p-8"><div className="mx-auto max-w-3xl"><Link href="/" className="text-blue-700 underline">Dashboard</Link><h1 className="mt-4 text-3xl font-bold">Worksheet Maker</h1><p>Create short-answer classroom activities.</p>
 <form onSubmit={generate} className="mt-6 rounded-xl bg-white p-5 shadow"><fieldset disabled={busy} className="space-y-4">
 <label className="block">Grade level<select className={field} value={gradeLevel} onChange={e=>setGrade(e.target.value)}>{["Grade 4","Grade 5","Grade 6"].map(v=><option key={v}>{v}</option>)}</select></label>
 <label className="block">Subject<select className={field} value={subject} onChange={e=>setSubject(e.target.value)}>{["English","Filipino","Mathematics","Science","Araling Panlipunan","GMRC"].map(v=><option key={v}>{v}</option>)}</select></label>
 <label className="block">Topic<input className={field} required maxLength={2000} value={topic} onChange={e=>setTopic(e.target.value)}/></label>
 <label className="block">Learning competency<textarea className={field} required maxLength={2000} value={competency} onChange={e=>setCompetency(e.target.value)}/></label>
 <label className="block">Activity count<input className={field} required type="number" min={1} max={50} value={count} onChange={e=>setCount(Number(e.target.value))}/></label>
 <label className="block">Language<select className={field} value={language} onChange={e=>setLanguage(e.target.value)}><option>English</option><option>Filipino</option></select></label>
 <button className="w-full rounded-lg bg-blue-700 p-3 text-white" type="submit">{busy?"Generating…":"Generate worksheet"}</button></fieldset>{error&&<p role="alert" className="text-red-700">{error}</p>}</form>
 {draft&&<section className="mt-6 rounded-xl bg-white p-5 shadow"><h2 className="text-xl font-bold">Review worksheet</h2><fieldset disabled={busy} className="space-y-4"><label className="block">Worksheet title<input className={field} value={draft.title} onChange={e=>edit({...draft,title:e.target.value})}/></label><label className="block">Instructions<textarea className={field} value={draft.instructions} onChange={e=>edit({...draft,instructions:e.target.value})}/></label>{draft.items.map((item,i)=><fieldset key={i} className="rounded border p-3"><legend>Activity {i+1}</legend><label className="block">Activity text<textarea className={field} value={item.activity} onChange={e=>edit({...draft,items:draft.items.map((v,j)=>j===i?{...v,activity:e.target.value}:v)})}/></label><label className="block">Expected answer<textarea className={field} value={item.answer} onChange={e=>edit({...draft,items:draft.items.map((v,j)=>j===i?{...v,answer:e.target.value}:v)})}/></label></fieldset>)}</fieldset>
 {!valid&&<p role="alert" className="text-red-700">Complete all fields and remove duplicate activities.</p>}<label className="mt-4 flex gap-2"><input type="checkbox" checked={reviewed} disabled={!valid||busy} onChange={e=>setReviewed(e.target.checked)}/>I have reviewed the activities and answers.</label><div className="mt-4 flex flex-wrap gap-3"><button disabled={!valid||!reviewed||busy} onClick={()=>download(false)} className="rounded bg-blue-700 p-3 text-white disabled:opacity-50">Download student Word</button><button disabled={!valid||!reviewed||busy} onClick={()=>download(true)} className="rounded border p-3 disabled:opacity-50">Download teacher Word</button></div></section>}
 </div></main>;
}
