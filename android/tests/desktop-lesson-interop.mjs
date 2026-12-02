import assert from "node:assert/strict";
import {register} from "node:module";
import {spawnSync} from "node:child_process";
import {mkdtempSync,writeFileSync,rmSync} from "node:fs";
import {tmpdir} from "node:os";
import {join} from "node:path";
register(new URL("./resolve-desktop-ts.mjs",import.meta.url));
const {createBlankLesson,validateLessonEdits,lessonSections}=await import("../../lib/blank-lesson.ts");
const {createLessonLibrary}=await import("../../lib/lesson-library.ts");
const classes=process.argv[2],dir=mkdtempSync(join(tmpdir(),"teachmate-lesson-"));
const file=join(dir,"lesson.json");
function call(action,data,valid=true){
  writeFileSync(file,JSON.stringify(data));
  const r=spawnSync("java",["-cp",classes,"org.teachmate.offline.LessonContract",action,file],{encoding:"utf8",maxBuffer:8*1024*1024});
  if(!valid){assert.notEqual(r.status,0);return;}
  assert.equal(r.status,0,r.stderr);return r.stdout;
}
function library(){
 const data=new Map();return createLessonLibrary({getItem:k=>data.get(k)??null,setItem:(k,v)=>data.set(k,v)},()=>"desktop-fixture",()=>"2026-12-01T00:00:00.000Z");
}
try{
 let tests=0;
 for(const format of ["ILAW","DLL"]){
  const blank=createBlankLesson({gradeLevel:"Grade 5",subject:"Filipino",topic:"Pagsasanay 🌟",competency:"Kompetensi",format});
  assert.ok(blank);
  const complete=structuredClone(blank);
  for(const [key] of lessonSections) complete.plan[key]=Array.isArray(complete.plan[key])?["Isa","Dalawa\n<literal> & tab\t"]:"Section "+key+" 🌟";
  const max=structuredClone(complete);max.plan.learningExperience="é".repeat(8000);max.plan.materials=Array.from({length:20},(_,i)=>"Item "+i);
  for(const draft of [blank,complete,max]){
   const source=library();source.save(draft);const desktop=JSON.parse(source.exportBackup());
   const native=JSON.parse(call("import",desktop));assert.equal(native.language,"Filipino");assert.deepEqual(native.draft,draft);
   assert.deepEqual(JSON.parse(call("roundtrip",native)),native);
   assert.equal(call("validate",native),validateLessonEdits(draft.plan)?"invalid":"valid");
   const back=JSON.parse(call("export",native)),backAgain=JSON.parse(call("export",native));
   const dest=library();assert.deepEqual(dest.previewBackup(JSON.stringify(back)),{total:1,additions:1,existing:0});
   assert.equal(dest.importBackup(JSON.stringify(back)),1);
   const {id,createdAt,updatedAt,...rest}=dest.list()[0];assert.deepEqual(rest,draft);assert.equal(id,backAgain.lessons[0].id);
   assert.equal(dest.importBackup(JSON.stringify(backAgain)),0);
   const edit=structuredClone(native);edit.draft.plan.assignment+=" revised";
   assert.equal(dest.importBackup(call("export",edit)),1);
   tests++;
  }
  const source=library();source.save(complete);const backup=JSON.parse(source.exportBackup());
  const long=structuredClone(backup);long.lessons[0].plan.learningExperience="x".repeat(8001);call("import",long,false);
  const extra=structuredClone(backup);extra.lessons[0].plan.reviewed=true;call("import",extra,false);
  const multi=structuredClone(backup);multi.lessons.push({...multi.lessons[0],id:"other"});call("import",multi,false);
  const two=structuredClone(multi);two.lessons[1].topic+=" revised";
  const transferred=JSON.parse(call("bulk-import",two));
  assert.equal(transferred.lessons.length,2);
  const dest=library();
  assert.equal(dest.importBackup(JSON.stringify(transferred)),2);
  assert.equal(dest.importBackup(JSON.stringify(transferred)),0);
  assert.equal(source.importBackup(JSON.stringify(transferred)),1);
  assert.equal(source.list().length,2);
  assert.equal(source.importBackup(JSON.stringify(transferred)),0);
  assert.equal(JSON.parse(call("bulk-import",multi)).lessons.length,1);
  const invalid=structuredClone(two);invalid.lessons[1].id=invalid.lessons[0].id;call("bulk-import",invalid,false);
 }
 console.log("PASS "+tests+" actual desktop lesson-library round trips, native/desktop review parity, duplicate and changed-copy imports, six unsupported-file refusals");
}finally{rmSync(dir,{recursive:true,force:true});}
