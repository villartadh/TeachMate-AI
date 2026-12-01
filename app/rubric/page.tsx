"use client";
import {useState} from "react";
import {DraftTransfer} from "@/app/components/draft-transfer";
import {AuthoringActions,ToolkitNavigation,confirmDraftReplacement} from "@/app/components/toolkit-actions";
import {TeacherFields,teacherField} from "@/app/components/teacher-fields";
import {blankRubric,parseRubric,parseRubricRequest,RUBRIC_MIN_CRITERIA,RUBRIC_MAX_CRITERIA,RUBRIC_SCORES,rubricMaximum,type Rubric} from "@/lib/rubric";
import {rubricDocx} from "@/lib/rubric-docx";

export default function RubricPage(){
 const [gradeLevel,setGrade]=useState("Grade 5"),[subject,setSubject]=useState("English"),[topic,setTopic]=useState(""),[competency,setCompetency]=useState(""),[task,setTask]=useState(""),[count,setCount]=useState(4),[language,setLanguage]=useState("English");
 const [busy,setBusy]=useState(false),[error,setError]=useState(""),[draft,setDraft]=useState<Rubric|null>(null),[reviewed,setReviewed]=useState(false),[draftLanguage,setDraftLanguage]=useState<"English"|"Filipino">("English");
 const valid=draft?parseRubric(draft,draft.criteria.length):null;
 const field=teacherField;
 function input(){return parseRubricRequest({gradeLevel,subject,topic,competency,task,count,language});}
 function edit(value:Rubric){setDraft(value);setReviewed(false);}
 function createBlank(){
  if(busy)return;
  const parsed=input();
  if(!parsed){setError("Enter valid rubric details, a performance task and 2–8 criteria.");return;}
  if(!confirmDraftReplacement(!!draft))return;
  setError("");setDraftLanguage(parsed.language);edit(blankRubric(parsed));
 }
 async function generate(e:React.SubmitEvent<HTMLFormElement>){
  e.preventDefault();if(busy)return;
  const parsed=input();
  if(!parsed){setError("Enter valid rubric details, a performance task and 2–8 criteria.");return;}
  if(!confirmDraftReplacement(!!draft))return;
  setBusy(true);setError("");
  try{
   const response=await fetch("/api/generate-rubric",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify(parsed)});
   const data=await response.json();
   if(!response.ok||!data.success)throw Error(data.error||"Generation failed.");
   const rubric=parseRubric(data.rubric,parsed.count);if(!rubric)throw Error("Invalid rubric.");
   setDraftLanguage(parsed.language);edit(rubric);
  }catch(e){setError(e instanceof Error?e.message:"Generation failed.");}
  finally{setBusy(false);}
 }
 function download(){
  if(!valid||!reviewed||busy)return;
  const url=URL.createObjectURL(new Blob([new Uint8Array(rubricDocx(valid,draftLanguage))],{type:"application/vnd.openxmlformats-officedocument.wordprocessingml.document"}));
  const a=document.createElement("a");a.href=url;a.download="rubric.docx";
  try{document.body.appendChild(a);a.click();}finally{a.remove();window.setTimeout(()=>URL.revokeObjectURL(url),1000);}
 }
 return <main className="min-h-screen bg-slate-50 p-4 text-gray-900 sm:p-8"><div className="mx-auto max-w-4xl">
  <ToolkitNavigation hasWork={busy||!!draft}/>
  <h1 className="mt-4 text-3xl font-bold">Rubric Creator</h1>
  <p className="mt-2 text-slate-600">Create a four-level scoring guide for a classroom performance task. Use AI or start with a blank rubric. Export your draft before leaving this page.</p>
  <form onSubmit={generate} className="mt-6 rounded-xl bg-white p-5 shadow">
   <fieldset disabled={busy} className="min-w-0 space-y-4">
    <TeacherFields gradeLevel={gradeLevel} setGrade={setGrade} subject={subject} setSubject={setSubject} topic={topic} setTopic={setTopic} competency={competency} setCompetency={setCompetency} count={count} setCount={setCount} language={language} setLanguage={setLanguage} countLabel="Criterion count" countMin={RUBRIC_MIN_CRITERIA} countMax={RUBRIC_MAX_CRITERIA}/>
    <label className="block">Performance task<textarea required maxLength={2000} className={field} value={task} onChange={e=>setTask(e.target.value)} placeholder="Describe what learners will produce or demonstrate."/></label>
    <AuthoringActions busy={busy} manualLabel="Create blank rubric" generateLabel="Generate rubric" onManual={createBlank}/>
   </fieldset>{error&&<p role="alert" className="mt-3 text-red-700">{error}</p>}
  </form>
 <DraftTransfer kind="rubric" draft={draft} language={draftLanguage} busy={busy} onRestore={file=>{if(file.kind!=="rubric")return;setDraftLanguage(file.language);edit(file.draft);setError("");}}/>
  {draft&&<section className="mt-6 rounded-xl bg-white p-5 shadow">
   <div className="flex flex-wrap items-center justify-between gap-2">
    <h2 className="text-xl font-bold">Review rubric</h2>
    <div className="rounded-lg bg-blue-50 px-3 py-2 font-semibold text-blue-900">Maximum score: {rubricMaximum(draft.criteria.length)} points</div>
   </div>
   <p className="my-3 text-sm text-slate-600">Four points is the highest level and one point is the lowest. Each criterion has equal weight. Edit the labels and descriptions below; Word export includes blank scoring fields.</p>
   <fieldset disabled={busy} className="min-w-0 space-y-4">
    <label className="block">Rubric title<input maxLength={160} className={field} value={draft.title} onChange={e=>edit({...draft,title:e.target.value})}/></label>
    <label className="block">Scoring instructions<textarea aria-label="Scoring instructions" maxLength={600} className={field} value={draft.instructions} onChange={e=>edit({...draft,instructions:e.target.value})}/></label>
    <fieldset className="grid min-w-0 gap-3 rounded-lg border p-3 sm:grid-cols-2"><legend className="font-semibold">Performance levels</legend>
     {RUBRIC_SCORES.map((score,j)=><label className="block" key={score}>Level {score} label<input maxLength={40} className={field} value={draft.levels[j]} onChange={e=>edit({...draft,levels:draft.levels.map((value,k)=>k===j?e.target.value:value)})}/></label>)}
    </fieldset>
    {draft.criteria.map((row,i)=><fieldset key={i} className="min-w-0 space-y-3 rounded-lg border border-slate-300 p-3"><legend className="px-1 font-semibold">Criterion {i+1}</legend>
     <label className="block">Criterion {i+1} name<input maxLength={120} className={field} value={row.name} onChange={e=>edit({...draft,criteria:draft.criteria.map((v,k)=>k===i?{...v,name:e.target.value}:v)})}/></label>
     <div className="grid min-w-0 gap-3 sm:grid-cols-2">{RUBRIC_SCORES.map((score,j)=><label className="block" key={score}>Criterion {i+1} descriptor ({score} points)<textarea aria-label={`Criterion ${i+1} descriptor (${score} points)`} maxLength={300} rows={3} className={field} value={row.descriptors[j]} onChange={e=>edit({...draft,criteria:draft.criteria.map((v,k)=>k===i?{...v,descriptors:v.descriptors.map((d,l)=>l===j?e.target.value:d)}:v)})}/></label>)}</div>
    </fieldset>)}
   </fieldset>
   {!valid&&<p role="alert" className="mt-3 text-red-700">Complete every field. Criteria, level labels and each criterion’s four descriptors must be distinct.</p>}
   <label className="mt-4 flex gap-2"><input type="checkbox" checked={reviewed} disabled={!valid||busy} onChange={e=>setReviewed(e.target.checked)}/>I have reviewed the criteria, descriptors and scoring scale for classroom use.</label>
   <button disabled={!valid||!reviewed||busy} onClick={download} className="mt-4 rounded bg-blue-700 p-3 text-white disabled:opacity-50">Download rubric Word</button>
  </section>}
 </div></main>;
}
