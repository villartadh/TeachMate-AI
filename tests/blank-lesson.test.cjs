const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs'),vm=require('node:vm'),ts=require('typescript');
function load(path,deps={}){
 const exports={};
 vm.runInNewContext(ts.transpileModule(fs.readFileSync(path,'utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText,{exports,structuredClone,require:id=>{if(!(id in deps))throw Error(id);return deps[id]}});
 return exports;
}
const plan=load('lib/lesson-plan.ts');
const library=load('lib/lesson-library.ts',{'./lesson-plan':plan});
const manual=load('lib/blank-lesson.ts',{'./lesson-plan':plan});
const input={gradeLevel:'Grade 5',subject:'Filipino',topic:' Pangngalan ',competency:' Identify nouns ',format:'ILAW'};
const complete=(format='ILAW')=>{
 const lesson=manual.createBlankLesson({...input,format});
 for(const [key] of manual.lessonSections)lesson.plan[key]=Array.isArray(lesson.plan[key])?[' Completed item ']:key==='learningCompetency'?lesson.plan[key]:' Completed '+key+' ';
 return lesson;
};
test('blank ILAW and DLL drafts preserve validated teacher context without inventing content',()=>{
 for(const format of ['ILAW','DLL']){
  const result=manual.createBlankLesson({...input,format});
  assert.equal(result.format,format);assert.equal(result.topic,'Pangngalan');assert.equal(result.plan.learningCompetency,'Identify nouns');
  assert.equal(Object.keys(result.plan).length,12);assert.equal(result.plan.learningExperience,'');assert.equal(result.plan.objectives.length,1);assert.equal(result.plan.objectives[0],'');
  assert.ok(plan.isLessonPlan(result.plan));assert.match(manual.validateLessonEdits(result.plan),/Learning Objectives/);
  assert.notEqual(result.plan,manual.createBlankLesson({...input,format}).plan);
  assert.notEqual(result.plan.objectives,result.plan.materials);
 }
});
test('manual lesson rejects invalid context, missing metadata and overlong input',()=>{
 for(const raw of [null,{},...([{gradeLevel:'Grade 3'},{subject:'Other'},{format:'XML'},{topic:' '},{competency:5},{topic:'x'.repeat(2001)},{competency:'x'.repeat(2001)}].map(c=>({...input,...c})))])assert.equal(manual.createBlankLesson(raw),null);
 assert.ok(manual.createBlankLesson({...input,topic:'x'.repeat(2000),competency:'x'.repeat(2000)}));
});
test('every teacher-authored section must be complete before edits can be committed',()=>{
 assert.match(manual.validateLessonEdits(null),/structure/);
 for(const [key,label] of manual.lessonSections){
  const edited=complete().plan;edited[key]=Array.isArray(edited[key])?['  ']: '  ';
  assert.ok(manual.validateLessonEdits(edited).startsWith(label+':'));assert.throws(()=>manual.normalizeLessonEdits(edited));
 }
 const p=complete().plan;p.objectives=[];assert.match(manual.validateLessonEdits(p),/Objectives/);
 p.objectives=['one'];p.materials=Array(21).fill('item');assert.match(manual.validateLessonEdits(p),/Materials/);
 p.materials=['x'.repeat(2001)];assert.match(manual.validateLessonEdits(p),/Materials/);
 p.materials=Array(20).fill('x'.repeat(2000));p.assessment='x'.repeat(8000);assert.equal(manual.validateLessonEdits(p),null);
 p.assessment+='x';assert.match(manual.validateLessonEdits(p),/Assessment/);
});
test('complete edits trim outer whitespace, preserve structure and do not mutate prior draft',()=>{
 const p=complete().plan;p.objectives=[' First ',' Second '];p.learningExperience='  Line one\nLine two  ';
 const c=manual.normalizeLessonEdits(p);
 assert.equal(c.objectives.join('|'),'First|Second');assert.equal(c.learningExperience,'Line one\nLine two');assert.equal(p.objectives[0],' First ');assert.notEqual(c.objectives,p.objectives);
});
test('manual lessons remain schema 1 records through save, update, backup and restore',()=>{
 let raw=null;const storage={getItem(){return raw},setItem(k,v){raw=v}};
 let ticks=0;const lib=library.createLessonLibrary(storage,()=>String(++ticks),()=>new Date(1700000000000+ticks*1000).toISOString());
 const draft=complete('DLL');draft.plan=manual.normalizeLessonEdits(draft.plan);
 const saved=lib.save(draft);const before=lib.exportBackup();
 const updated=lib.save({...draft,plan:{...draft.plan,assessment:'Revised assessment'}},saved.id);
 assert.equal(updated.id,saved.id);assert.equal(updated.createdAt,saved.createdAt);assert.equal(lib.list().length,1);
 assert.equal(lib.previewBackup(before).existing,1);assert.equal(lib.importBackup(before),0);assert.equal(lib.list()[0].plan.assessment,'Revised assessment');
 let restored=null;const other=library.createLessonLibrary({getItem(){return restored},setItem(k,v){restored=v}});
 assert.equal(JSON.parse(lib.exportBackup()).schemaVersion,1);assert.equal(other.importBackup(lib.exportBackup()),1);assert.equal(other.list()[0].plan.assessment,'Revised assessment');
 // Previous schema-1 incomplete records stay readable and recoverable.
 const legacy=manual.createBlankLesson(input);lib.save(legacy);assert.equal(lib.list().length,2);assert.equal(other.importBackup(lib.exportBackup()),1);
});
