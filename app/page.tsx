import Link from "next/link";

const tools = [
  {name:"Lesson Planner",description:"Prepare editable ILAW and DLL lesson plans.",href:"/lesson-planner",action:"Create Lesson",category:"Planning",detail:"Save to your Lesson Library · Word and printable HTML"},
  {name:"Worksheet Maker",description:"Build short-answer activities with expected answers.",href:"/worksheet",action:"Create Worksheet",category:"Practice",detail:"Separate student and teacher Word copies"},
  {name:"Quiz Maker",description:"Create multiple-choice assessments and answer keys.",href:"/assessment",action:"Create Quiz",category:"Assessment",detail:"Separate student and teacher Word copies"},
  {name:"Reviewer Maker",description:"Prepare study guides with concepts and explanations.",href:"/reviewer",action:"Create Reviewer",category:"Review",detail:"Editable Word study guide"},
  {name:"Rubric Creator",description:"Create performance criteria and four-level scoring guides.",href:"/rubric",action:"Create Rubric",category:"Assessment",detail:"Editable Word scoring sheet"},
];

export default function Home(){
  return <main className="min-h-screen bg-slate-50 text-slate-900">
    <header className="border-b border-slate-200 bg-white">
      <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-4 py-4 sm:px-8">
        <div><h1 className="text-xl font-bold tracking-tight text-blue-800">TeachMate AI</h1><p className="text-sm text-slate-600">Your teaching workspace</p></div>
        <Link href="/lesson-library" className="inline-flex min-h-11 items-center rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold hover:bg-slate-100">Lesson Library</Link>
      </div>
    </header>
    <div className="mx-auto max-w-6xl px-4 py-6 sm:px-8 sm:py-10">
      <section aria-labelledby="welcome" className="rounded-2xl border border-blue-100 bg-blue-50 p-5 sm:p-8">
        <p className="text-sm font-semibold text-blue-800">Teacher workspace</p>
        <h2 id="welcome" className="mt-2 text-2xl font-bold tracking-tight sm:text-4xl">What would you like to create?</h2>
        <p className="mt-3 max-w-2xl leading-relaxed text-slate-700">Start with a blank draft without an API key, or use AI assistance if you have configured it. Review the content before classroom use.</p>
        <div className="mt-5 grid gap-3 sm:grid-cols-2">
          <div className="rounded-xl border border-blue-100 bg-white p-4"><h3 className="font-semibold">Manual authoring</h3><p className="mt-1 text-sm leading-6 text-slate-600">Choose a tool, enter the class details and create a blank draft. No AI key is required.</p></div>
          <div className="rounded-xl border border-blue-100 bg-white p-4"><h3 className="font-semibold">AI-assisted authoring</h3><p className="mt-1 text-sm leading-6 text-slate-600">Generate a draft with your configured provider, then edit and review it. Provider usage may incur charges.</p></div>
        </div>
      </section>
      <section aria-labelledby="tools-heading" className="mt-8">
        <h2 id="tools-heading" className="text-xl font-bold">Teaching tools</h2>
        <p className="mt-1 text-sm text-slate-600">All five tools support manual and AI-assisted authoring.</p>
        <div className="mt-4 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {tools.map(tool=><article key={tool.href} className="flex min-w-0 flex-col rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <p className="text-xs font-semibold uppercase tracking-wide text-blue-800">{tool.category}</p>
            <h3 className="mt-2 text-lg font-semibold">{tool.name}</h3>
            <p className="mt-2 text-sm leading-6 text-slate-600">{tool.description}</p>
            <p className="mb-5 mt-3 flex-1 text-sm leading-6 text-slate-600">{tool.detail}</p>
            <Link href={tool.href} className="flex min-h-11 items-center justify-center rounded-lg bg-blue-700 px-4 py-3 text-center text-sm font-semibold text-white hover:bg-blue-800">{tool.action}</Link>
          </article>)}
          <article className="flex min-w-0 flex-col rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <p className="text-xs font-semibold uppercase tracking-wide text-blue-800">Saved work</p>
            <h3 className="mt-2 text-lg font-semibold">Your saved lessons</h3>
            <p className="mt-2 text-sm leading-6 text-slate-600">Open, edit and export lessons saved in this browser.</p>
            <p className="mb-5 mt-3 flex-1 text-sm leading-6 text-slate-600">Download a private backup regularly.</p>
            <Link href="/lesson-library" className="flex min-h-11 items-center justify-center rounded-lg border border-blue-700 px-4 py-3 text-center text-sm font-semibold text-blue-800 hover:bg-blue-50">Open saved lessons</Link>
          </article>
        </div>
      </section>
      <aside aria-labelledby="save-heading" className="mt-6 rounded-xl border border-slate-200 bg-white p-5">
        <h2 id="save-heading" className="font-semibold">Keep your work safe</h2>
        <p className="mt-2 text-sm leading-6 text-slate-600">The Lesson Library stores lessons in this browser only. Other teaching tool drafts are not saved to the Library; download a private draft file to reopen unfinished work or export the reviewed material before leaving. Keep backups private and review materials for accuracy and curriculum suitability.</p>
      </aside>
      <aside aria-labelledby="mobile-heading" className="mt-4 rounded-xl border border-slate-200 bg-white p-5">
        <h2 id="mobile-heading" className="font-semibold">Using TeachMate on mobile</h2>
        <p className="mt-2 text-sm leading-6 text-slate-600">On a supported browser and trusted secure address, you may be able to add TeachMate to your home screen. The app still needs its authorized server; this is not an Android installer or a fully offline app. The desktop local address only works on that computer. Do not expose the local server to the internet.</p>
      </aside>
    </div>
  </main>;
}
