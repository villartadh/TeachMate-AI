import Link from "next/link";

const tools = [
 {name:"Lesson Planner",description:"Prepare structured lesson plans for your classes.",href:"/lesson-planner",action:"Create Lesson",symbol:"01"},
 {name:"Worksheet Maker",description:"Build classroom activities with expected answers.",href:"/worksheet",action:"Create Worksheet",symbol:"02"},
 {name:"Quiz Maker",description:"Create multiple-choice assessments and answer keys.",href:"/assessment",action:"Create Quiz",symbol:"03"},
 {name:"Reviewer Maker",description:"Prepare study guides with key concepts and explanations.",href:"/reviewer",action:"Create Reviewer",symbol:"04"},
 {name:"Rubric Creator",description:"Create editable performance criteria and four-level scoring guides.",href:"/rubric",action:"Create Rubric",symbol:"05"},
];
export default function Home(){
 return <main className="min-h-screen bg-slate-50 text-slate-900">
 <header className="border-b border-slate-200 bg-white"><div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-4 sm:px-8"><div><h1 className="text-xl font-bold tracking-tight text-blue-800">TeachMate AI</h1><p className="text-sm text-slate-600">Your AI teaching assistant</p></div><Link href="/lesson-library" className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold hover:bg-slate-100">Lesson Library</Link></div></header>
 <section className="mx-auto max-w-6xl px-4 py-8 sm:px-8 sm:py-12"><p className="text-sm font-semibold text-blue-800">Teacher workspace</p><h2 className="mt-2 text-3xl font-bold tracking-tight sm:text-4xl">What would you like to create?</h2><p className="mt-3 max-w-2xl text-slate-600">Create classroom materials manually or with AI assistance, review the content, and export editable Word documents.</p>
 <div className="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">{tools.map(tool=><article key={tool.href} className="flex flex-col rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><span aria-hidden="true" className="mb-4 w-fit rounded-lg bg-blue-50 px-3 py-2 text-sm font-bold text-blue-800">{tool.symbol}</span><h3 className="text-lg font-semibold">{tool.name}</h3><p className="mt-2 flex-1 text-sm leading-6 text-slate-600">{tool.description}</p><Link href={tool.href} className="mt-5 rounded-lg bg-blue-700 px-4 py-3 text-center text-sm font-semibold text-white hover:bg-blue-800">{tool.action}</Link></article>)}</div>
 <section className="mt-8 rounded-xl border border-slate-200 bg-white p-5"><h2 className="font-semibold">Your saved lessons</h2><p className="mt-2 text-sm text-slate-600">Lessons are stored in this browser. Download backups regularly to keep a separate copy.</p><Link href="/lesson-library" className="mt-3 inline-block font-semibold text-blue-800 underline">Open saved lessons</Link></section>
 <p className="mt-6 text-sm text-slate-600">Review all materials for accuracy and curriculum suitability before classroom use.</p></section></main>;
}
