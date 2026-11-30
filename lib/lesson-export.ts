import type { LessonInput } from "./lesson-library";
import { isLessonPlan } from "./lesson-plan";

const sections = [
 ["learningCompetency","Learning Competency"],["objectives","Learning Objectives"],["learnerContext","Learner Context"],["materials","Learning Materials"],["preLesson","Pre-Lesson"],["learningExperience","Learning Experience"],["guidedPractice","Guided Practice"],["independentPractice","Independent Practice"],["assessment","Assessment"],["assignment","Assignment"],["remediation","Remediation"],["enrichment","Enrichment"]
] as const;
const escape = (s:string) => s.replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c] ?? c));
export function lessonExportHtml(input:LessonInput):string {
 if(!isLessonPlan(input.plan) || ![input.gradeLevel,input.subject,input.topic,input.format].every(v=>typeof v==="string"&&v.trim())) throw new Error("Invalid lesson export.");
 const body=sections.map(([key,label])=>{
 const value=input.plan[key];
 return "<section><h2>"+label+"</h2>"+(Array.isArray(value)?"<ul>"+value.map(v=>"<li>"+escape(v)+"</li>").join("")+"</ul>":"<p>"+escape(value)+"</p>")+"</section>";
 }).join("");
 return '<!doctype html><html lang="en"><head><meta charset="utf-8"><title>'+escape(input.topic)+'</title><style>@page{size:A4;margin:18mm}body{font:12pt Arial,sans-serif;color:#111;max-width:180mm;margin:auto}h1{font-size:20pt}h2{font-size:13pt;break-after:avoid}p,li{white-space:pre-wrap;overflow-wrap:anywhere}section{margin:12pt 0}li{margin:3pt 0}</style></head><body><h1>'+escape(input.topic)+'</h1><p>'+[input.gradeLevel,input.subject,input.format].map(escape).join(" · ")+'</p>'+body+'</body></html>';
}
