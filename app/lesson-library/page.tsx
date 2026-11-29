"use client";
import { useState } from "react";
import { createLessonLibrary, type SavedLesson } from "@/lib/lesson-library";

export default function LessonLibraryPage() {
  const [records,setRecords]=useState<SavedLesson[]>([]);
  const [loaded,setLoaded]=useState(false);
  const [query,setQuery]=useState("");
  const [grade,setGrade]=useState("");
  const [subject,setSubject]=useState("");
  const [format,setFormat]=useState("");
  const [message,setMessage]=useState("");
  function refresh() {
    try {setRecords(createLessonLibrary(window.localStorage).list());setLoaded(true);setMessage("");}
    catch {setMessage("Unable to read saved lessons. Existing storage was not changed.");}
  }
  function change(id:string, action:"duplicate"|"delete") {
    if(action==="delete"&&!window.confirm("Delete this saved lesson?"))return;
    try {const library=createLessonLibrary(window.localStorage);if(action==="delete")library.remove(id);else library.duplicate(id);refresh();}
    catch {setMessage("Unable to change saved lessons.");}
  }
  const visible=records.filter(r=>r.topic.toLowerCase().includes(query.trim().toLowerCase())&&(!grade||r.gradeLevel===grade)&&(!subject||r.subject===subject)&&(!format||r.format===format));
  return <main className="min-h-screen bg-gray-100 p-6 text-gray-900"><div className="mx-auto max-w-4xl">
    <a href="/lesson-planner" className="text-blue-700 underline">Lesson Planner</a>
    <h1 className="mt-4 text-3xl font-bold">Lesson Library</h1>
    <p className="mt-2">Lessons are stored in this browser only. Clearing browser data may remove them.</p>
    <button type="button" onClick={refresh} className="my-4 rounded-lg bg-blue-700 px-4 py-2 text-white">{loaded?"Refresh lessons":"Load saved lessons"}</button>
    {message&&<p role="alert">{message}</p>}
    <div className="grid gap-3 sm:grid-cols-2">
      <label>Search topic<input className="block w-full rounded border bg-white p-2" value={query} onChange={e=>setQuery(e.target.value)}/></label>
      {([{label:"Grade",key:"gradeLevel",value:grade,set:setGrade},{label:"Subject",key:"subject",value:subject,set:setSubject},{label:"Format",key:"format",value:format,set:setFormat}] as const).map(f=><label key={f.key}>{f.label}<select className="block w-full rounded border bg-white p-2" value={f.value} onChange={e=>f.set(e.target.value)}><option value="">All</option>{Array.from(new Set(records.map(r=>r[f.key]))).sort().map(v=><option key={v}>{v}</option>)}</select></label>)}
    </div>
    {loaded&&visible.length===0&&<p className="mt-4">No matching lessons.</p>}
    <div className="mt-4 space-y-3">{visible.map(r=><article key={r.id} className="rounded-xl bg-white p-4 shadow"><h2 className="font-bold">{r.topic}</h2><p>{r.gradeLevel} · {r.subject} · {r.format}</p><div className="mt-3 flex flex-wrap gap-4"><a className="text-blue-700 underline" href={"/lesson-planner?lesson="+encodeURIComponent(r.id)}>Open in planner</a><button type="button" onClick={()=>change(r.id,"duplicate")}>Duplicate</button><button type="button" className="text-red-700" onClick={()=>change(r.id,"delete")}>Delete</button></div></article>)}</div>
  </div></main>;
}
