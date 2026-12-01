"use client";
import {useState} from "react";
import {DraftTransfer} from "@/app/components/draft-transfer";
import {AuthoringActions,ToolkitNavigation,confirmDraftReplacement} from "@/app/components/toolkit-actions";
import {TeacherFields,teacherField} from "@/app/components/teacher-fields";
import {createBlankAssessment} from "@/lib/blank-toolkit";
import {assessmentDocx} from "@/lib/assessment-docx";
import {parseAssessment,assessmentText,type Assessment} from "@/lib/assessment";
export default function AssessmentPage(){
 const [gradeLevel,setGrade]=useState("Grade 5");
 const [subject,setSubject]=useState("Filipino");
 const [topic,setTopic]=useState("");
 const [competency,setCompetency]=useState("");
 const [count,setCount]=useState(10);
 const [language,setLanguage]=useState("Filipino");
 const [generatedLanguage,setGeneratedLanguage]=useState("Filipino");
 const [busy,setBusy]=useState(false);
 const [error,setError]=useState("");
 const [assessment,setAssessment]=useState<Assessment|null>(null);
 const [reviewed,setReviewed]=useState(false);
 const [draft,setDraft]=useState<Assessment|null>(null);
 const [editError,setEditError]=useState("");
 function createBlank(){
  if(busy||draft)return;
  const blank=createBlankAssessment({gradeLevel,subject,topic,competency,count,language});
  if(!blank){setError("Enter valid quiz details and a question count of 1–50.");return;}
  if(!confirmDraftReplacement(!!assessment))return;
  setError("");setEditError("");setGeneratedLanguage(blank.language);setAssessment(null);setDraft(blank.draft);setReviewed(false);
 }
 async function generate(e:React.SubmitEvent<HTMLFormElement>){
  e.preventDefault();if(busy||draft)return;
  if(!confirmDraftReplacement(!!assessment))return;
  setBusy(true);setError("");
  try{
   const response=await fetch("/api/generate-assessment",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({gradeLevel,subject,topic,competency,count,language})});
   const data=await response.json();
   if(!response.ok||!data.success)throw Error(typeof data.error==="string"?data.error:"Generation failed.");
   const result=parseAssessment(data.assessment,count);
   if(!result)throw Error("Invalid assessment received.");
   setGeneratedLanguage(language);setAssessment(result);setReviewed(false);setDraft(null);setEditError("");
  }catch(e){setError(e instanceof Error?e.message:"Generation failed.");}finally{setBusy(false);}
 }
 function download(key:boolean,word=false){
  if(!assessment||!reviewed||draft||busy)return;
  const url=URL.createObjectURL(new Blob([word?new Uint8Array(assessmentDocx(assessment,key,generatedLanguage)).buffer:assessmentText(assessment,key,generatedLanguage)],{type:word?"application/vnd.openxmlformats-officedocument.wordprocessingml.document":"text/plain;charset=utf-8"}));
  const link=document.createElement("a");link.href=url;link.download=(key?"assessment-teacher":"assessment-student")+(word?".docx":".txt");
  try{document.body.appendChild(link);link.click();}finally{link.remove();window.setTimeout(()=>URL.revokeObjectURL(url),1000);}
 }
 const field=teacherField;
 return <main className="min-h-screen bg-slate-50 p-4 text-gray-900 sm:p-8"><div className="mx-auto max-w-3xl">
 <ToolkitNavigation hasWork={busy||!!draft||!!assessment}/>
 <h1 className="mt-4 text-3xl font-bold">Assessment Generator</h1><p className="mt-2 text-gray-600">Create multiple-choice quizzes for your class with AI or a blank draft. Export your draft before leaving this page.</p>
 <form onSubmit={generate} className="mt-6 space-y-4 rounded-xl bg-white p-5 shadow">
 <fieldset disabled={busy||!!draft} className="min-w-0 space-y-4">
 <TeacherFields gradeLevel={gradeLevel} setGrade={setGrade} subject={subject} setSubject={setSubject} topic={topic} setTopic={setTopic} competency={competency} setCompetency={setCompetency} count={count} setCount={setCount} language={language} setLanguage={setLanguage} countLabel="Question count"/>
 <AuthoringActions busy={busy} manualLabel="Create blank quiz" generateLabel="Generate assessment" onManual={createBlank}/>
 </fieldset>{error&&<p role="alert" className="text-red-700">{error}</p>}</form>
 <DraftTransfer kind="assessment" draft={draft??assessment} language={generatedLanguage} busy={busy} onRestore={file=>{if(file.kind!=="assessment")return;setGeneratedLanguage(file.language);setAssessment(null);setDraft(file.draft);setReviewed(false);setEditError("");setError("");}}/>
 {(assessment||draft)&&<section className="mt-6 rounded-xl bg-white p-5 shadow"><h2 className="text-2xl font-bold">{assessment?.title??"Review blank assessment"}</h2><p className="mt-2">Review every question and answer before classroom use.</p>
 {assessment&&!draft&&<button disabled={busy} className="mt-3 rounded border p-2" onClick={()=>{setDraft(structuredClone(assessment));setEditError("");}}>Edit assessment</button>}
 {draft&&<div className="mt-4 space-y-4"><label className="block">Assessment title<input maxLength={4000} className={field} value={draft.title} onChange={e=>setDraft({...draft,title:e.target.value})}/></label>{draft.items.map((item,i)=><fieldset key={i} className="min-w-0 space-y-2 rounded border p-3"><legend>Question {i+1}</legend><label className="block">Question text<textarea aria-label="Question text" maxLength={4000} className={field} value={item.question} onChange={e=>setDraft({...draft,items:draft.items.map((v,k)=>k===i?{...v,question:e.target.value}:v)})}/></label>{item.choices.map((choice,j)=><label key={j} className="block">Choice {"ABCD"[j]}<input maxLength={4000} className={field} value={choice} onChange={e=>{const choices=[...item.choices] as typeof item.choices;choices[j]=e.target.value;setDraft({...draft,items:draft.items.map((v,k)=>k===i?{...v,choices}:v)});}}/></label>)}<label className="block">Correct answer<select aria-label="Correct answer" className={field} value={item.answer} onChange={e=>setDraft({...draft,items:draft.items.map((v,k)=>k===i?{...v,answer:Number(e.target.value)}:v)})}><option value={-1} disabled>Select correct answer</option>{["A","B","C","D"].map((v,j)=><option key={v} value={j}>{v}</option>)}</select></label></fieldset>)}{editError&&<p role="alert" className="text-red-700">{editError}</p>}<div className="flex gap-3"><button className="rounded bg-blue-700 p-3 text-white" onClick={()=>{const valid=parseAssessment(draft,draft.items.length);if(!valid){setEditError("Complete all fields, select every correct answer and remove duplicate questions or choices.");return;}setAssessment(valid);setDraft(null);setReviewed(false);setEditError("");}}>Save edits</button><button className="rounded border p-3" onClick={()=>{setDraft(null);setEditError("");}}>Cancel edits</button></div></div>}
 {assessment&&!draft&&<ol className="mt-4 list-decimal space-y-4 pl-6">{assessment.items.map((item,i)=><li key={i}><p className="font-medium">{item.question}</p><ol className="list-[upper-alpha] pl-6">{item.choices.map((choice,j)=><li key={j}>{choice}</li>)}</ol><p className="text-green-800">Answer: {"ABCD"[item.answer]}</p></li>)}</ol>}
 <label className="mt-5 flex gap-2"><input type="checkbox" disabled={!assessment||!!draft||busy} checked={reviewed} onChange={e=>setReviewed(e.target.checked)}/>I have reviewed the questions and answers.</label>
 <div className="mt-4 flex flex-wrap gap-3"><button disabled={!assessment||!reviewed||busy||!!draft} onClick={()=>download(false)} className="rounded bg-blue-700 p-3 text-white disabled:opacity-50">Download student copy</button><button disabled={!assessment||!reviewed||busy||!!draft} onClick={()=>download(true)} className="rounded bg-blue-700 p-3 text-white disabled:opacity-50">Download teacher copy</button><button disabled={!assessment||!reviewed||busy||!!draft} onClick={()=>download(false,true)} className="rounded border p-3 disabled:opacity-50">Download student Word</button><button disabled={!assessment||!reviewed||busy||!!draft} onClick={()=>download(true,true)} className="rounded border p-3 disabled:opacity-50">Download teacher Word</button></div></section>}
 </div></main>;
}
