"use client";
type Props={gradeLevel:string;setGrade:(v:string)=>void;subject:string;setSubject:(v:string)=>void;topic:string;setTopic:(v:string)=>void;competency:string;setCompetency:(v:string)=>void;count:number;setCount:(v:number)=>void;language:string;setLanguage:(v:string)=>void;countLabel:string;countMin?:number;countMax?:number};
export const teacherField="mt-1 block min-h-11 w-full min-w-0 rounded-lg border border-gray-300 bg-white p-3 disabled:bg-slate-100";
export function TeacherFields({gradeLevel,setGrade,subject,setSubject,topic,setTopic,competency,setCompetency,count,setCount,language,setLanguage,countLabel,countMin=1,countMax=50}:Props){
 const field=teacherField;
 return <div className="grid min-w-0 gap-4 sm:grid-cols-2">
 <h2 className="text-base font-semibold sm:col-span-2">Class and content details</h2>
 <label className="block">Grade level<select className={field} value={gradeLevel} onChange={e=>setGrade(e.target.value)}>{["Grade 4","Grade 5","Grade 6"].map(v=><option key={v}>{v}</option>)}</select></label>
 <label className="block">Subject<select className={field} value={subject} onChange={e=>setSubject(e.target.value)}>{["English","Filipino","Mathematics","Science","Araling Panlipunan","GMRC"].map(v=><option key={v}>{v}</option>)}</select></label>
 <label className="block sm:col-span-2">Topic<input required maxLength={2000} placeholder="e.g. Pangngalan" className={field} value={topic} onChange={e=>setTopic(e.target.value)}/></label>
 <label className="block sm:col-span-2">Learning competency<textarea required rows={3} maxLength={2000} placeholder="What should learners be able to do?" className={field} value={competency} onChange={e=>setCompetency(e.target.value)}/></label>
 <label className="block">{countLabel}<input required type="number" min={countMin} max={countMax} step={1} className={field} value={count} onChange={e=>setCount(Number(e.target.value))}/></label>
 <label className="block">Language<select aria-label="Language" className={field} value={language} onChange={e=>setLanguage(e.target.value)}><option>English</option><option>Filipino</option></select></label>

 </div>;
}
