import assert from "node:assert/strict";
import {register} from "node:module";
import {readFileSync} from "node:fs";
import {join} from "node:path";
import {spawnSync} from "node:child_process";
import {decodeDraftFile,encodeDraftFile} from "../../lib/draft-file.ts";
register(new URL("./resolve-desktop-ts.mjs",import.meta.url));
const {parseAssessment}=await import("../../lib/assessment.ts");
const {parseWorksheet}=await import("../../lib/worksheet.ts");
const {parseReviewer}=await import("../../lib/reviewer.ts");
const {parseRubric}=await import("../../lib/rubric.ts");
const {validateLessonEdits}=await import("../../lib/blank-lesson.ts");
const {createLessonLibrary}=await import("../../lib/lesson-library.ts");
const [classes,dir]=process.argv.slice(2);
function call(contract,action,path){
  const r=spawnSync("java",["-cp",classes,"org.teachmate.offline."+contract,action,path],{encoding:"utf8"});
  assert.equal(r.status,0,r.stderr);return r.stdout;
}
for(const kind of ["assessment","worksheet","reviewer","rubric","lesson"])for(const language of ["English","Filipino"]){
  const path=join(dir,`source-${kind}-${language}.json`),raw=readFileSync(path,"utf8"),data=JSON.parse(raw);
  assert.equal(data.kind,kind);assert.equal(data.language,language);
  const complete=["assessment","worksheet","reviewer"].includes(kind);
  assert.equal(call("ToolkitContract","validate",path),complete?"valid":"invalid");
  assert.deepEqual(JSON.parse(call("ToolkitContract","roundtrip",path)),data);
  if(kind==="lesson"){
    const store=new Map(),library=createLessonLibrary({getItem:k=>store.get(k)??null,setItem:(k,v)=>store.set(k,v)});
    const backup=call("LessonContract","export",path);
    assert.equal(library.importBackup(backup),1);
    const {id,createdAt,updatedAt,...lesson}=library.list()[0];
    assert.deepEqual(lesson,data.draft);assert.ok(validateLessonEdits(lesson.plan));
  }else{
    assert.deepEqual(decodeDraftFile(raw,kind),data);
    assert.deepEqual(JSON.parse(encodeDraftFile(kind,language,data.draft)),data);
    const d=data.draft,parse={assessment:parseAssessment,worksheet:parseWorksheet,reviewer:parseReviewer,rubric:parseRubric}[kind];
    const parsed=parse(d,kind==="rubric"?d.criteria.length:d.items.length);
    assert.equal(parsed!==null,complete);
  }
}
console.log("PASS 10 native teacher-source fixtures: desktop recovery, canonical roundtrip and matching structural review rules");
