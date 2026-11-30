"use client";
import { useState } from "react";
import Link from "next/link";
import { lessonExportHtml } from "@/lib/lesson-export";
import { lessonExportDocx } from "@/lib/lesson-docx";
import { createLessonLibrary, UnsupportedBackupVersionError, type SavedLesson } from "@/lib/lesson-library";

export default function LessonLibraryPage() {
  const [records,setRecords]=useState<SavedLesson[]>([]);
  const [loaded,setLoaded]=useState(false);
  const [query,setQuery]=useState("");
  const [grade,setGrade]=useState("");
  const [subject,setSubject]=useState("");
  const [format,setFormat]=useState("");
  const [message,setMessage]=useState("");
  function downloadWord(record:SavedLesson) {
    try {
      const bytes=lessonExportDocx(record);
      const url=URL.createObjectURL(new Blob([new Uint8Array(bytes)],{type:"application/vnd.openxmlformats-officedocument.wordprocessingml.document"}));
      const link=document.createElement("a");
      link.href=url;
      link.download="teachmate-lesson.docx";
      try {document.body.appendChild(link);link.click();setMessage("Word document download requested.");}
      finally {link.remove();window.setTimeout(()=>URL.revokeObjectURL(url),1000);}
    } catch {setMessage("Unable to export Word document.");}
  }
  function downloadLesson(record:SavedLesson) {
    try {
      const url=URL.createObjectURL(new Blob([lessonExportHtml(record)],{type:"text/html;charset=utf-8"}));
      const link=document.createElement("a");
      link.href=url;
      link.download="teachmate-lesson.html";
      try {document.body.appendChild(link);link.click();setMessage("Document download requested. Open the HTML file and use Print to save as PDF.");}
      finally {link.remove();window.setTimeout(()=>URL.revokeObjectURL(url),1000);}
    } catch {setMessage("Unable to export lesson.");}
  }
  function downloadBackup() {
    try {
      const raw=createLessonLibrary(window.localStorage).exportBackup();
      const url=URL.createObjectURL(new Blob([raw],{type:"application/json"}));
      const link=document.createElement("a");
      link.href=url;
      link.download="teachmate-lessons-"+new Date().toISOString().slice(0,10)+".json";
      try {document.body.appendChild(link);link.click();setMessage("Backup download requested. Keep the file somewhere safe.");}
      finally {link.remove();window.setTimeout(()=>URL.revokeObjectURL(url),1000);}
    } catch {setMessage("Unable to export backup.");}
  }
  async function restoreBackup(file:File) {
    try {
      if(file.size>10_000_000) throw new Error("File too large");
      const raw=await file.text();
      const library=createLessonLibrary(window.localStorage);
      const preview=library.previewBackup(raw);
      const summary=`Backup contains ${preview.total} lesson(s). ${preview.additions} new; ${preview.existing} already saved (same ID, kept unchanged). Import missing lessons?`;
      if(!window.confirm(summary)) {setMessage("Import canceled. Existing lessons preserved.");return;}
      const count=library.importBackup(raw);
      refresh();
      setMessage(count+" lesson(s) imported. Existing lessons preserved.");
    } catch (error) {
      setMessage(error instanceof UnsupportedBackupVersionError
        ? "Unable to import backup. This backup format is newer than this TeachMate version supports. Existing lessons preserved."
        : "Unable to import backup. Check the file and available browser storage.");
    }
  }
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
    <nav aria-label="Workspace navigation" className="flex flex-wrap items-center gap-x-5 gap-y-1">
      <Link href="/" prefetch={false} className="inline-flex min-h-11 items-center text-blue-700 underline">Dashboard</Link>
      <a href="/lesson-planner" className="inline-flex min-h-11 items-center text-blue-700 underline">Lesson Planner</a>
    </nav>
    <h1 className="mt-4 text-3xl font-bold">Lesson Library</h1>
    <p className="mt-2">Lessons are stored in this browser only. Clearing browser data may remove them.</p>
    <button type="button" onClick={refresh} className="my-4 rounded-lg bg-blue-700 px-4 py-2 text-white">{loaded?"Refresh lessons":"Load saved lessons"}</button>
    <section className="my-4 rounded-xl bg-white p-4">
      <h2 className="font-semibold">Backup and recovery</h2>
      <p className="text-sm">Backups contain lesson content in readable JSON. Keep them private. Import previews new and already-saved lessons, then adds missing lessons only.</p>
      <div className="mt-3 flex flex-wrap items-center gap-3">
        <button type="button" onClick={downloadBackup} className="rounded-lg bg-blue-700 px-4 py-2 text-white">Download backup</button>
        <label className="block">Import backup<input type="file" accept=".json,application/json" className="block max-w-full" onChange={e=>{const file=e.currentTarget.files?.[0];e.currentTarget.value="";if(file)void restoreBackup(file);}}/></label>
      </div>
    </section>
    {message&&<p role="alert">{message}</p>}
    <div className="grid gap-3 sm:grid-cols-2">
      <label>Search topic<input className="block w-full rounded border bg-white p-2" value={query} onChange={e=>setQuery(e.target.value)}/></label>
      {([{label:"Grade",key:"gradeLevel",value:grade,set:setGrade},{label:"Subject",key:"subject",value:subject,set:setSubject},{label:"Format",key:"format",value:format,set:setFormat}] as const).map(f=><label key={f.key}>{f.label}<select className="block w-full rounded border bg-white p-2" value={f.value} onChange={e=>f.set(e.target.value)}><option value="">All</option>{Array.from(new Set(records.map(r=>r[f.key]))).sort().map(v=><option key={v}>{v}</option>)}</select></label>)}
    </div>
    {loaded&&visible.length===0&&<p className="mt-4">No matching lessons.</p>}
    <div className="mt-4 space-y-3">{visible.map(r=><article key={r.id} className="rounded-xl bg-white p-4 shadow"><h2 className="font-bold">{r.topic}</h2><p>{r.gradeLevel} · {r.subject} · {r.format}</p><div className="mt-3 flex flex-wrap gap-4"><a className="text-blue-700 underline" href={"/lesson-planner?lesson="+encodeURIComponent(r.id)}>Open in planner</a><button type="button" onClick={()=>downloadLesson(r)}>Download printable HTML</button><button type="button" onClick={()=>downloadWord(r)}>Download Word</button><button type="button" onClick={()=>change(r.id,"duplicate")}>Duplicate</button><button type="button" className="text-red-700" onClick={()=>change(r.id,"delete")}>Delete</button></div></article>)}</div>
  </div></main>;
}
