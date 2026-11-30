"use client";
import {useState} from "react";
import Link from "next/link";
import {parseAssessment,assessmentText,type Assessment} from "@/lib/assessment";
export default function AssessmentPage(){
 const [gradeLevel,setGrade]=useState("Grade 5");
 const [subject,setSubject]=useState("Filipino");
 const [topic,setTopic]=useState("");
 const [competency,setCompetency]=useState("");
 const [count,setCount]=useState(10);
 const [language,setLanguage]=useState("Filipino");
 const [busy,setBusy]=useState(false);
 const [error,setError]=useState("");
 const [assessment,setAssessment]=useState<Assessment|null>(null);
 const [reviewed,setReviewed]=useState(false);
 async function generate(e:React.SubmitEvent<HTMLFormElement>){
  e.preventDefault();if(busy)return;
  setBusy(true);setError("");
  try{
   const response=await fetch("/api/generate-assessment",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({gradeLevel,subject,topic,competency,count,language})});
   const data=await response.json();
   if(!response.ok||!data.success)throw Error(typeof data.error==="string"?data.error:"Generation failed.");
   const result=parseAssessment(data.assessment,count);
   if(!result)throw Error("Invalid assessment received.");
   setAssessment(result);setReviewed(false);
  }catch(e){setError(e instanceof Error?e.message:"Generation failed.");}finally{setBusy(false);}
 }
 function download(key:boolean){
  if(!assessment||!reviewed)return;
  const url=URL.createObjectURL(new Blob([assessmentText(assessment,key)],{type:"text/plain;charset=utf-8"}));
  const link=document.createElement("a");link.href=url;link.download=key?"assessment-teacher.txt":"assessment-student.txt";
  try{document.body.appendChild(link);link.click();}finally{link.remove();window.setTimeout(()=>URL.revokeObjectURL(url),1000);}
 }
 const field="mt-1 block w-full rounded-lg border border-gray-300 p-3";
 return <main className="min-h-screen bg-slate-50 p-4 text-gray-900 sm:p-8"><div className="mx-auto max-w-3xl">
 <Link href="/" className="text-blue-700 underline">Dashboard</Link>
 <h1 className="mt-4 text-3xl font-bold">Assessment Generator</h1><p className="mt-2 text-gray-600">Create multiple-choice quizzes for your class.</p>
 <form onSubmit={generate} className="mt-6 space-y-4 rounded-xl bg-white p-5 shadow">
 <fieldset disabled={busy} className="space-y-4">
 <label className="block">Grade level<select className={field} value={gradeLevel} onChange={e=>setGrade(e.target.value)}>{["Grade 4","Grade 5","Grade 6"].map(v=><option key={v}>{v}</option>)}</select></label>
 <label className="block">Subject<select className={field} value={subject} onChange={e=>setSubject(e.target.value)}>{["English","Filipino","Mathematics","Science","Araling Panlipunan","GMRC"].map(v=><option key={v}>{v}</option>)}</select></label>
 <label className="block">Topic<input required maxLength={2000} className={field} value={topic} onChange={e=>setTopic(e.target.value)}/></label>
 <label className="block">Learning competency<textarea required maxLength={2000} className={field} value={competency} onChange={e=>setCompetency(e.target.value)}/></label>
 <label className="block">Question count<input required type="number" min={1} max={50} step={1} className={field} value={count} onChange={e=>setCount(Number(e.target.value))}/></label>
 <label className="block">Language<select className={field} value={language} onChange={e=>setLanguage(e.target.value)}><option>English</option><option>Filipino</option></select></label>
 <button type="submit" className="w-full rounded-lg bg-blue-700 p-3 text-white disabled:opacity-50">{busy?"Generating…":"Generate assessment"}</button>
 </fieldset>{error&&<p role="alert" className="text-red-700">{error}</p>}</form>
 {assessment&&<section className="mt-6 rounded-xl bg-white p-5 shadow"><h2 className="text-2xl font-bold">{assessment.title}</h2><p className="mt-2">Review every question and answer before classroom use.</p>
 <ol className="mt-4 list-decimal space-y-4 pl-6">{assessment.items.map((item,i)=><li key={i}><p className="font-medium">{item.question}</p><ol className="list-[upper-alpha] pl-6">{item.choices.map((choice,j)=><li key={j}>{choice}</li>)}</ol><p className="text-green-800">Answer: {"ABCD"[item.answer]}</p></li>)}</ol>
 <label className="mt-5 flex gap-2"><input type="checkbox" checked={reviewed} onChange={e=>setReviewed(e.target.checked)}/>I have reviewed the questions and answers.</label>
 <div className="mt-4 flex flex-wrap gap-3"><button disabled={!reviewed||busy} onClick={()=>download(false)} className="rounded bg-blue-700 p-3 text-white disabled:opacity-50">Download student copy</button><button disabled={!reviewed||busy} onClick={()=>download(true)} className="rounded bg-blue-700 p-3 text-white disabled:opacity-50">Download teacher copy</button></div></section>}
 </div></main>;
}
