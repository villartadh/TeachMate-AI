"use client";
import {useState} from "react";
import {DraftTransfer} from "@/app/components/draft-transfer";
import {AuthoringActions,ToolkitNavigation,confirmDraftReplacement} from "@/app/components/toolkit-actions";
import {TeacherFields,teacherField} from "@/app/components/teacher-fields";
import {createBlankWorksheet} from "@/lib/blank-toolkit";
import {parseWorksheet,type Worksheet} from "@/lib/worksheet";
import {documentPackage,paragraph} from "@/lib/lesson-docx";
export default function WorksheetPage(){
 const [gradeLevel,setGrade]=useState("Grade 5"),[subject,setSubject]=useState("Filipino"),[topic,setTopic]=useState(""),[competency,setCompetency]=useState(""),[count,setCount]=useState(10),[language,setLanguage]=useState("Filipino");
 const [generatedLanguage,setGeneratedLanguage]=useState("Filipino");
 const [busy,setBusy]=useState(false),[error,setError]=useState(""),[draft,setDraft]=useState<Worksheet|null>(null),[reviewed,setReviewed]=useState(false);
 const valid=draft?parseWorksheet(draft,draft.items.length):null;
 function edit(value:Worksheet){setDraft(value);setReviewed(false);}
 function createBlank(){
  if(busy)return;
  const blank=createBlankWorksheet({gradeLevel,subject,topic,competency,count,language});
  if(!blank){setError("Enter valid worksheet details and a count of 1–50.");return;}
  if(!confirmDraftReplacement(!!draft))return;
  setError("");setGeneratedLanguage(blank.language);edit(blank.draft);
 }
 async function generate(e:React.SubmitEvent<HTMLFormElement>){
 e.preventDefault();if(busy||!confirmDraftReplacement(!!draft))return;setBusy(true);setError("");
 try{const r=await fetch("/api/generate-worksheet",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({gradeLevel,subject,topic,competency,count,language})});const data=await r.json();if(!r.ok||!data.success)throw Error(data.error||"Generation failed.");const w=parseWorksheet(data.worksheet,count);if(!w)throw Error("Invalid worksheet.");setGeneratedLanguage(language);edit(w);}catch(e){setError(e instanceof Error?e.message:"Generation failed.");}finally{setBusy(false);}
 }
 function download(key:boolean){
 if(!valid||!reviewed||busy)return;
 const body=[paragraph(valid.title,true),paragraph(generatedLanguage==="Filipino"?"Pangalan: ____________________    Iskor: ______":"Name: ____________________    Score: ______"),paragraph(valid.instructions),...valid.items.flatMap((v,i)=>[paragraph((i+1)+". "+v.activity),paragraph("________________________________________")])];
 if(key)body.push(paragraph(generatedLanguage==="Filipino"?"Susi sa Pagwawasto":"Answer Key",true),...valid.items.map((v,i)=>paragraph((i+1)+". "+v.answer)));
 const url=URL.createObjectURL(new Blob([new Uint8Array(documentPackage(body.join(""))).buffer],{type:"application/vnd.openxmlformats-officedocument.wordprocessingml.document"}));const a=document.createElement("a");a.href=url;a.download=key?"worksheet-teacher.docx":"worksheet-student.docx";try{document.body.appendChild(a);a.click();}finally{a.remove();window.setTimeout(()=>URL.revokeObjectURL(url),1000);}
 }
 const field=teacherField;
 return <main className="min-h-screen bg-slate-50 p-4 text-gray-900 sm:p-8"><div className="mx-auto max-w-3xl"><ToolkitNavigation hasWork={busy||!!draft}/><h1 className="mt-4 text-3xl font-bold">Worksheet Maker</h1><p>Create short-answer classroom activities with AI or a blank draft. Export your draft before leaving this page.</p>
 <form onSubmit={generate} className="mt-6 rounded-xl bg-white p-5 shadow"><fieldset disabled={busy} className="min-w-0 space-y-4">
 <TeacherFields gradeLevel={gradeLevel} setGrade={setGrade} subject={subject} setSubject={setSubject} topic={topic} setTopic={setTopic} competency={competency} setCompetency={setCompetency} count={count} setCount={setCount} language={language} setLanguage={setLanguage} countLabel="Activity count"/>
 <AuthoringActions busy={busy} manualLabel="Create blank worksheet" generateLabel="Generate worksheet" onManual={createBlank}/></fieldset>{error&&<p role="alert" className="text-red-700">{error}</p>}</form>
 <DraftTransfer kind="worksheet" draft={draft} language={generatedLanguage} busy={busy} onRestore={file=>{if(file.kind!=="worksheet")return;setGeneratedLanguage(file.language);edit(file.draft);setError("");}}/>
 {draft&&<section className="mt-6 rounded-xl bg-white p-5 shadow"><h2 className="text-xl font-bold">Review worksheet</h2><fieldset disabled={busy} className="min-w-0 space-y-4"><label className="block">Worksheet title<input maxLength={4000} className={field} value={draft.title} onChange={e=>edit({...draft,title:e.target.value})}/></label><label className="block">Instructions<textarea aria-label="Instructions" maxLength={4000} className={field} value={draft.instructions} onChange={e=>edit({...draft,instructions:e.target.value})}/></label>{draft.items.map((item,i)=><fieldset key={i} className="min-w-0 rounded border p-3"><legend>Activity {i+1}</legend><label className="block">Activity text<textarea aria-label="Activity text" maxLength={4000} className={field} value={item.activity} onChange={e=>edit({...draft,items:draft.items.map((v,j)=>j===i?{...v,activity:e.target.value}:v)})}/></label><label className="block">Expected answer<textarea aria-label="Expected answer" maxLength={4000} className={field} value={item.answer} onChange={e=>edit({...draft,items:draft.items.map((v,j)=>j===i?{...v,answer:e.target.value}:v)})}/></label></fieldset>)}</fieldset>
 {!valid&&<p role="alert" className="text-red-700">Complete all fields and remove duplicate activities.</p>}<label className="mt-4 flex gap-2"><input type="checkbox" checked={reviewed} disabled={!valid||busy} onChange={e=>setReviewed(e.target.checked)}/>I have reviewed the activities and answers.</label><div className="mt-4 flex flex-wrap gap-3"><button disabled={!valid||!reviewed||busy} onClick={()=>download(false)} className="rounded bg-blue-700 p-3 text-white disabled:opacity-50">Download student Word</button><button disabled={!valid||!reviewed||busy} onClick={()=>download(true)} className="rounded border p-3 disabled:opacity-50">Download teacher Word</button></div></section>}
 </div></main>;
}
