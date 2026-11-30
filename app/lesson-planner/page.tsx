"use client";

import { useState } from "react";
import Link from "next/link";
import {useBeforeUnloadWarning} from "@/app/components/use-before-unload-warning";
import { createLessonLibrary, type LessonInput } from "@/lib/lesson-library";
import { createBlankLesson, validateLessonEdits, normalizeLessonEdits, lessonSections,
  LESSON_GRADES, LESSON_SUBJECTS, LESSON_FORMATS, LESSON_CONTEXT_LIMIT, LESSON_SECTION_LIMIT,
  LESSON_LIST_LIMIT, LESSON_ITEM_LIMIT } from "@/lib/blank-lesson";
import { isLessonPlan } from "@/lib/lesson-plan";
import { lessonExportDocx } from "@/lib/lesson-docx";
import { lessonExportHtml } from "@/lib/lesson-export";
import type { LessonPlan } from "@/types/lesson-plan";

type Context = Omit<LessonInput, "plan">;
type Origin = "generated" | "manual" | "saved";
const fieldClass = "mt-2 w-full rounded-lg border p-3 text-gray-700";
const primary = "rounded-lg bg-blue-700 px-4 py-3 font-medium text-white hover:bg-blue-800 disabled:cursor-not-allowed disabled:opacity-60";
const secondary = "rounded-lg border border-blue-700 px-4 py-3 font-medium text-blue-700 disabled:cursor-not-allowed disabled:opacity-60";

export default function LessonPlanner() {
  const [gradeLevel, setGradeLevel] = useState("");
  const [subject, setSubject] = useState("");
  const [topic, setTopic] = useState("");
  const [competency, setCompetency] = useState("");
  const [format, setFormat] = useState("");
  const [savedId, setSavedId] = useState<string>();
  const [saveMessage, setSaveMessage] = useState("");
  const [generatedInput, setGeneratedInput] = useState<Context | null>(null);
  const [isGenerating, setIsGenerating] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");
  const [editError, setEditError] = useState("");
  const [lessonPlan, setLessonPlan] = useState<LessonPlan | null>(null);
  const [editedLessonPlan, setEditedLessonPlan] = useState<LessonPlan | null>(null);
  const [origin, setOrigin] = useState<Origin>("generated");
  const [dirty, setDirty] = useState(false);
  const isEditing = editedLessonPlan !== null;
  const hasWorkAtRisk = dirty || isEditing || isGenerating;
  useBeforeUnloadWarning(hasWorkAtRisk);

  const mayReplace = () => !dirty || window.confirm("Replace this unsaved lesson? Saved library records will not be changed.");
  const formContext = () => ({ gradeLevel, subject, topic, competency, format });
  function startBlank() {
    if (isGenerating || isEditing) return;
    const blank = createBlankLesson(formContext());
    if (!blank) {
      setErrorMessage("Choose a grade, subject and format, and enter a topic and learning competency (up to 2000 characters).");
      return;
    }
    if (!mayReplace()) return;
    const { plan, ...metadata } = blank;
    setGeneratedInput(metadata);
    setOrigin("manual");
    setSavedId(undefined);
    setLessonPlan(null);
    setEditedLessonPlan(plan);
    setDirty(true);
    setErrorMessage("");
    setEditError("");
    setSaveMessage("");
  }

  async function handleSubmit(event: React.SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    if (isGenerating || isEditing || !mayReplace()) return;
    const validated = createBlankLesson(formContext());
    if (!validated) {
      setErrorMessage("Choose a grade, subject and format, and enter a topic and learning competency (up to 2000 characters).");
      return;
    }
    const { plan, ...metadata } = validated;
    setErrorMessage("");
    setIsGenerating(true);
    try {
      const response = await fetch("/api/generate-lesson", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ ...metadata, competency: plan.learningCompetency }),
      });
      const data: unknown = await response.json();
      if (!data || typeof data !== "object") throw new Error("Invalid server response.");
      const result = data as { success?: boolean; lessonPlan?: unknown; error?: string };
      if (!response.ok || !result.success || !isLessonPlan(result.lessonPlan)) {
        throw new Error(result.error || "Failed to generate lesson plan.");
      }
      setGeneratedInput(metadata);
      setLessonPlan(result.lessonPlan);
      setOrigin("generated");
      setSavedId(undefined);
      setDirty(true);
      setSaveMessage("");
    } catch (error) {
      setErrorMessage(error instanceof Error ? error.message : "Failed to generate lesson plan.");
    } finally {
      setIsGenerating(false);
    }
  }

  function reopenLesson() {
    if (isGenerating || isEditing) return;
    const id = new URLSearchParams(window.location.search).get("lesson");
    if (!id || !mayReplace()) return;
    try {
      const saved = createLessonLibrary(window.localStorage).list().find(r => r.id === id);
      if (!saved) throw new Error("Missing lesson");
      setGradeLevel(saved.gradeLevel);
      setSubject(saved.subject);
      setTopic(saved.topic);
      setFormat(saved.format);
      setCompetency(saved.plan.learningCompetency);
      setGeneratedInput({gradeLevel:saved.gradeLevel,subject:saved.subject,topic:saved.topic,format:saved.format});
      setLessonPlan(saved.plan);
      setSavedId(saved.id);
      setOrigin("saved");
      setDirty(false);
      setErrorMessage("");
      setSaveMessage("Saved lesson opened.");
    } catch { setSaveMessage("Unable to open saved lesson."); }
  }

  function currentLesson(): LessonInput | null {
    return !isEditing && !isGenerating && lessonPlan && generatedInput ? {...generatedInput,plan:lessonPlan} : null;
  }

  function saveToLibrary() {
    const input = currentLesson();
    if (!input) return;
    try {
      const saved = createLessonLibrary(window.localStorage).save(input, savedId);
      setSavedId(saved.id);
      setDirty(false);
      setSaveMessage("Lesson saved to this browser.");
    } catch {
      setSaveMessage("Unable to save lesson. Your current lesson is still open.");
    }
  }

  function downloadLesson(kind: "word" | "html") {
    const input = currentLesson();
    if (!input) return;
    try {
      const blob = kind === "word"
        ? new Blob([new Uint8Array(lessonExportDocx(input))], {type:"application/vnd.openxmlformats-officedocument.wordprocessingml.document"})
        : new Blob([lessonExportHtml(input)], {type:"text/html;charset=utf-8"});
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = kind === "word" ? "teachmate-lesson.docx" : "teachmate-lesson.html";
      try { document.body.appendChild(link); link.click(); setSaveMessage("Lesson download requested."); }
      finally { link.remove(); window.setTimeout(() => URL.revokeObjectURL(url), 1000); }
    } catch { setSaveMessage("Unable to export lesson."); }
  }

  function startEditing() {
    if (!lessonPlan || isGenerating) return;
    setEditedLessonPlan({...lessonPlan,objectives:[...lessonPlan.objectives],materials:[...lessonPlan.materials]});
    setEditError("");
    setSaveMessage("");
  }

  function saveChanges() {
    if (!editedLessonPlan) return;
    const error = validateLessonEdits(editedLessonPlan);
    if (error) {setEditError(error); return;}
    const plan = normalizeLessonEdits(editedLessonPlan);
    setLessonPlan(plan);
    setEditedLessonPlan(null);
    setDirty(true);
    setEditError("");
    setSaveMessage("Changes saved in the open lesson. Save to Lesson Library to keep them.");
  }

  function cancelEditing() {
    setEditedLessonPlan(null);
    setEditError("");
    if (!lessonPlan) {
      setGeneratedInput(null);
      setDirty(false);
      setSaveMessage("Blank draft discarded.");
    }
  }

  const busy = isGenerating || isEditing;
  const visiblePlan = editedLessonPlan ?? lessonPlan;
  const selectors = [
    ["lesson-grade","Grade Level",gradeLevel,setGradeLevel,LESSON_GRADES,"Select Grade Level"],
    ["lesson-subject","Subject",subject,setSubject,LESSON_SUBJECTS,"Select Subject"],
  ] as const;

  return (
    <main className="min-h-screen bg-gray-100 p-4 text-gray-900 sm:p-8">
      <div className="mx-auto max-w-3xl">
        <Link href="/" prefetch={false} onClick={e=>{if(hasWorkAtRisk && !window.confirm("Leave this lesson? Unsaved changes will be lost."))e.preventDefault();}} className="mb-4 inline-flex min-h-11 items-center text-blue-700 underline">Dashboard</Link>
        <h1 className="text-3xl font-bold">Lesson Planner</h1>
        <p className="mt-2 text-gray-600">Write a lesson manually without an AI key, or generate an AI-assisted draft.</p>
        <div className="mt-4 flex flex-wrap gap-4">
          <Link href="/lesson-library" prefetch={false} onClick={e=>{if(hasWorkAtRisk && !window.confirm("Leave this lesson? Unsaved changes will be lost."))e.preventDefault();}} className="text-blue-700 underline">Lesson Library</Link>
          <button type="button" disabled={busy} onClick={reopenLesson} className="text-blue-700 underline disabled:opacity-50">Open selected saved lesson</button>
        </div>
        {!visiblePlan && saveMessage && <p role="status">{saveMessage}</p>}
        <form onSubmit={handleSubmit} className="mt-8 rounded-xl bg-white p-4 shadow sm:p-6">
          {selectors.map(([id,label,value,set,options,placeholder],index)=><div key={id} className={index?"mt-5":""}><label htmlFor={id} className="block font-medium">{label}</label><select id={id} value={value} onChange={e=>set(e.target.value)} className={fieldClass} required disabled={busy}><option value="">{placeholder}</option>{options.map(option=><option key={option}>{option}</option>)}</select></div>)}
          <label htmlFor="lesson-topic" className="mt-5 block font-medium">Topic</label>
          <input id="lesson-topic" type="text" value={topic} onChange={e=>setTopic(e.target.value)} placeholder="Example: Pang-abay" className={fieldClass} maxLength={LESSON_CONTEXT_LIMIT} required disabled={busy}/>
          <label htmlFor="lesson-competency" className="mt-5 block font-medium">Learning Competency</label>
          <textarea id="lesson-competency" value={competency} onChange={e=>setCompetency(e.target.value)} placeholder="Enter the learning competency..." rows={4} className={fieldClass} maxLength={LESSON_CONTEXT_LIMIT} required disabled={busy}/>
          <label htmlFor="lesson-format" className="mt-5 block font-medium">Lesson Plan Format</label>
          <select id="lesson-format" value={format} onChange={e=>setFormat(e.target.value)} className={fieldClass} required disabled={busy}><option value="">Select Format</option>{LESSON_FORMATS.map(option=><option key={option}>{option}</option>)}</select>
          <div className="mt-6 grid gap-3 sm:grid-cols-2">
            <button type="button" disabled={busy} onClick={startBlank} className={primary}>Create blank lesson</button>
            <button type="submit" disabled={busy} className={secondary}>{isGenerating?"Generating…":"Generate Lesson Plan"}</button>
          </div>
          <p className="mt-3 text-sm text-gray-600">Both formats use editable lesson sections. AI generation is optional. Save completed lessons to keep them in this browser.</p>
          {errorMessage && <p role="alert" className="mt-4 rounded-lg bg-red-50 p-3 text-sm text-red-700">{errorMessage}</p>}
        </form>

        {visiblePlan && generatedInput && <div className="mt-8 rounded-xl bg-white p-4 shadow sm:p-6">
          <h2 className="text-2xl font-bold sm:text-3xl">{origin==="manual"?"Manual Lesson Plan":origin==="saved"?"Saved Lesson Plan":"Generated Lesson Plan"}</h2>
          <p className="mt-2 text-gray-600">{isEditing?"Complete every section before saving changes. For a section that is not applicable, explain why.":"Review every section for accuracy and curriculum suitability before classroom use."}</p>
          <div className="mt-4 flex flex-wrap gap-3">
            {!isEditing ? <>
              <button type="button" disabled={isGenerating} onClick={saveToLibrary} className={primary}>{savedId?"Update saved lesson":"Save to Lesson Library"}</button>
              <button type="button" disabled={isGenerating} onClick={startEditing} className={secondary}>Edit Lesson Plan</button>
              <button type="button" disabled={isGenerating} onClick={()=>downloadLesson("word")} className={secondary}>Download Word</button>
              <button type="button" disabled={isGenerating} onClick={()=>downloadLesson("html")} className={secondary}>Download printable HTML</button>
            </> : <>
              <button type="button" onClick={saveChanges} className={primary}>Save Changes</button>
              <button type="button" onClick={cancelEditing} className={secondary}>Cancel</button>
            </>}
          </div>
          {editError && <p role="alert" className="mt-4 rounded-lg bg-red-50 p-3 text-sm text-red-700">{editError}</p>}
          {saveMessage && <p role="status" className="mt-3 text-sm">{saveMessage}</p>}
          {dirty && <p className="mt-2 text-sm text-amber-800">Unsaved lesson — save to Lesson Library before leaving.</p>}
          <section className="mt-8">
            <h3 className="text-xl font-bold text-blue-700">Lesson Information</h3>
            <div className="mt-3 break-words rounded-lg bg-gray-50 p-4 text-gray-700">
              <p><strong>Grade Level:</strong> {generatedInput.gradeLevel}</p>
              <p className="mt-2"><strong>Subject:</strong> {generatedInput.subject}</p>
              <p className="mt-2"><strong>Topic:</strong> {generatedInput.topic}</p>
              <p className="mt-2"><strong>Format:</strong> {generatedInput.format}</p>
            </div>
          </section>
          {lessonSections.map(([key,label,rows])=>{
            const value=visiblePlan[key];
            return <section key={key} className="mt-8">
              <h3 className="text-xl font-bold text-blue-700">{label}</h3>
              {Array.isArray(value) ? (editedLessonPlan && (key==="objectives" || key==="materials") ?
                <div className="mt-3 space-y-3">
                  {value.map((item,index)=><div key={index} className="space-y-2">
                    <label className="block text-sm font-medium" htmlFor={key+"-"+index}>{key==="objectives"?"Objective":"Material"} {index+1}</label>
                    <textarea id={key+"-"+index} rows={rows} value={item} maxLength={LESSON_ITEM_LIMIT} className={fieldClass} onChange={e=>setEditedLessonPlan({...editedLessonPlan,[key]:value.map((old,i)=>i===index?e.target.value:old)})}/>
                    <button type="button" className="text-sm text-red-700 underline disabled:opacity-40" disabled={value.length<=1} onClick={()=>setEditedLessonPlan({...editedLessonPlan,[key]:value.filter((_,i)=>i!==index)})}>Remove {key==="objectives"?"objective":"material"} {index+1}</button>
                  </div>)}
                  <button type="button" className={secondary} disabled={value.length>=LESSON_LIST_LIMIT} onClick={()=>setEditedLessonPlan({...editedLessonPlan,[key]:[...value,""]})}>Add {key==="objectives"?"objective":"material"}</button>
                </div> : <ul className="mt-3 list-disc space-y-2 break-words pl-6 text-gray-700">{value.map((item,i)=><li key={i}>{item}</li>)}</ul>) :
                editedLessonPlan ? <textarea aria-label={"Edit "+label} value={value} maxLength={key==="learningCompetency"?LESSON_CONTEXT_LIMIT:LESSON_SECTION_LIMIT} rows={rows} className={fieldClass} onChange={e=>setEditedLessonPlan({...editedLessonPlan,[key]:e.target.value})}/> : <p className="mt-3 whitespace-pre-wrap break-words text-gray-700">{value}</p>}
            </section>;
          })}
          {isEditing && <div className="mt-6"><button type="button" onClick={saveChanges} className={primary}>Finish editing</button></div>}
        </div>}
      </div>
    </main>
  );
}
