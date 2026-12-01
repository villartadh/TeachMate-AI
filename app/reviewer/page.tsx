"use client";
import {useState} from "react";
import {DraftTransfer} from "@/app/components/draft-transfer";
import {AuthoringActions,ToolkitNavigation,confirmDraftReplacement} from "@/app/components/toolkit-actions";
import {TeacherFields,teacherField} from "@/app/components/teacher-fields";
import {createBlankReviewer} from "@/lib/blank-toolkit";
import {parseReviewer,type Reviewer} from "@/lib/reviewer";
import {documentPackage,paragraph} from "@/lib/lesson-docx";
export default function ReviewerPage(){
 const [gradeLevel,setGrade]=useState("Grade 5"),[subject,setSubject]=useState("Filipino"),[topic,setTopic]=useState(""),[competency,setCompetency]=useState(""),[count,setCount]=useState(10),[language,setLanguage]=useState("Filipino");
 const [busy,setBusy]=useState(false),[error,setError]=useState(""),[draft,setDraft]=useState<Reviewer|null>(null),[reviewed,setReviewed]=useState(false);
 const [generatedLanguage,setGeneratedLanguage]=useState("Filipino");
 const valid=draft?parseReviewer(draft,draft.items.length):null;
 function edit(value:Reviewer){setDraft(value);setReviewed(false);}
 function createBlank(){
  if(busy)return;
  const blank=createBlankReviewer({gradeLevel,subject,topic,competency,count,language});
  if(!blank){setError("Enter valid reviewer details and a count of 1–50.");return;}
  if(!confirmDraftReplacement(!!draft))return;
  setError("");setGeneratedLanguage(blank.language);edit(blank.draft);
 }
 async function generate(e:React.SubmitEvent<HTMLFormElement>){
 e.preventDefault();if(busy||!confirmDraftReplacement(!!draft))return;setBusy(true);setError("");
 try{const r=await fetch("/api/generate-reviewer",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({gradeLevel,subject,topic,competency,count,language})});const data=await r.json();if(!r.ok||!data.success)throw Error(data.error||"Generation failed.");const w=parseReviewer(data.reviewer,count);if(!w)throw Error("Invalid reviewer.");setGeneratedLanguage(language);edit(w);}catch(e){setError(e instanceof Error?e.message:"Generation failed.");}finally{setBusy(false);}
 }
 function download(){
 if(!valid||!reviewed||busy)return;
 const body=[paragraph(valid.title,true),paragraph(valid.overview),...valid.items.flatMap((v,i)=>[paragraph((i+1)+". "+v.concept),paragraph(v.explanation)])];
 const url=URL.createObjectURL(new Blob([new Uint8Array(documentPackage(body.join(""))).buffer],{type:"application/vnd.openxmlformats-officedocument.wordprocessingml.document"}));const a=document.createElement("a");a.href=url;a.download="reviewer.docx";try{document.body.appendChild(a);a.click();}finally{a.remove();window.setTimeout(()=>URL.revokeObjectURL(url),1000);}
 }
 const field=teacherField;
 return <main className="min-h-screen bg-slate-50 p-4 text-gray-900 sm:p-8"><div className="mx-auto max-w-3xl"><ToolkitNavigation hasWork={busy||!!draft}/><h1 className="mt-4 text-3xl font-bold">Reviewer Maker</h1><p>Create study reviewers with AI or a blank draft. Export your draft before leaving this page.</p>
 <form onSubmit={generate} className="mt-6 rounded-xl bg-white p-5 shadow"><fieldset disabled={busy} className="min-w-0 space-y-4">
 <TeacherFields gradeLevel={gradeLevel} setGrade={setGrade} subject={subject} setSubject={setSubject} topic={topic} setTopic={setTopic} competency={competency} setCompetency={setCompetency} count={count} setCount={setCount} language={language} setLanguage={setLanguage} countLabel="Concept count"/>
 <AuthoringActions busy={busy} manualLabel="Create blank reviewer" generateLabel="Generate reviewer" onManual={createBlank}/></fieldset>{error&&<p role="alert" className="text-red-700">{error}</p>}</form>
 <DraftTransfer kind="reviewer" draft={draft} language={generatedLanguage} busy={busy} onRestore={file=>{if(file.kind!=="reviewer")return;setGeneratedLanguage(file.language);edit(file.draft);setError("");}}/>
 {draft&&<section className="mt-6 rounded-xl bg-white p-5 shadow"><h2 className="text-xl font-bold">Review reviewer</h2><fieldset disabled={busy} className="min-w-0 space-y-4"><label className="block">Reviewer title<input maxLength={4000} className={field} value={draft.title} onChange={e=>edit({...draft,title:e.target.value})}/></label><label className="block">Overview<textarea aria-label="Overview" maxLength={4000} className={field} value={draft.overview} onChange={e=>edit({...draft,overview:e.target.value})}/></label>{draft.items.map((item,i)=><fieldset key={i} className="min-w-0 rounded border p-3"><legend>Concept {i+1}</legend><label className="block">Concept text<textarea aria-label="Concept text" maxLength={4000} className={field} value={item.concept} onChange={e=>edit({...draft,items:draft.items.map((v,j)=>j===i?{...v,concept:e.target.value}:v)})}/></label><label className="block">Explanation<textarea aria-label="Explanation" maxLength={4000} className={field} value={item.explanation} onChange={e=>edit({...draft,items:draft.items.map((v,j)=>j===i?{...v,explanation:e.target.value}:v)})}/></label></fieldset>)}</fieldset>
 {!valid&&<p role="alert" className="text-red-700">Complete all fields and remove duplicate concepts.</p>}<label className="mt-4 flex gap-2"><input type="checkbox" checked={reviewed} disabled={!valid||busy} onChange={e=>setReviewed(e.target.checked)}/>I have reviewed the concepts and explanations.</label><div className="mt-4 flex flex-wrap gap-3"><button disabled={!valid||!reviewed||busy} onClick={download} className="rounded bg-blue-700 p-3 text-white disabled:opacity-50">Download reviewer Word</button></div></section>}
 </div></main>;
}
