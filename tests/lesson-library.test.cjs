const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
const ts=require('typescript');
function load(path,deps={}) {
 const exports={};
 const js=ts.transpileModule(fs.readFileSync(path,'utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText;
 vm.runInNewContext(js,{exports,structuredClone,require:id=>{if(!(id in deps))throw Error(id);return deps[id]}});
 return exports;
}
const {createLessonLibrary}=load('lib/lesson-library.ts',{'./lesson-plan':load('lib/lesson-plan.ts')});
function fixture(){
 let raw=null,n=0,fail=false;
 const storage={getItem:()=>raw,setItem:(k,v)=>{if(fail)throw Error('quota');raw=v}};
 const open=()=>createLessonLibrary(storage,()=>String(++n),()=>new Date(n*1000).toISOString());
 const plan=Object.fromEntries(['learningCompetency','learnerContext','preLesson','learningExperience','guidedPractice','independentPractice','assessment','assignment','remediation','enrichment'].map(k=>[k,'Sample']));
 plan.objectives=['Objective'];plan.materials=['Paper'];
 return {open,input:{gradeLevel:'Grade 5',subject:'Mathematics',topic:'Fractions',format:'DLL',plan},raw:()=>raw,corrupt:v=>raw=v,fail:()=>fail=true};
}
test('save survives reopening and update preserves identity',()=>{const f=fixture();const a=f.open().save(f.input);const b=f.open().save({...f.input,topic:'Decimals'},a.id);assert.equal(b.id,a.id);assert.equal(b.createdAt,a.createdAt);assert.equal(f.open().list().length,1);assert.equal(f.open().list()[0].topic,'Decimals')});
test('duplicate is independent and deletion is scoped',()=>{const f=fixture(),l=f.open();const a=l.save(f.input),b=l.duplicate(a.id);assert.notEqual(a.id,b.id);b.plan.objectives[0]='Changed';l.save(b,b.id);assert.equal(l.list().find(r=>r.id===a.id).plan.objectives[0],'Objective');l.remove(b.id);assert.equal(l.list().length,1);assert.equal(l.list()[0].id,a.id)});
test('search and filters combine',()=>{const f=fixture(),l=f.open();l.save(f.input);l.save({...f.input,gradeLevel:'Grade 6'});assert.equal(l.search(' FRA ',{gradeLevel:'Grade 5',subject:'Mathematics',format:'DLL'}).length,1);assert.equal(l.search('fra',{format:'ILAW'}).length,0)});
test('invalid input and missing identity cannot overwrite data',()=>{const f=fixture(),l=f.open();l.save(f.input);const before=f.raw();assert.throws(()=>l.save({...f.input,plan:{}}));assert.throws(()=>l.save(f.input,'missing'));assert.throws(()=>l.remove('missing'));assert.throws(()=>l.duplicate('missing'));assert.equal(f.raw(),before)});
test('corrupt storage is preserved',()=>{const f=fixture();for(const raw of ['{','{}','[{}]']){f.corrupt(raw);assert.throws(()=>f.open().save(f.input));assert.equal(f.raw(),raw)}});
test('quota failure preserves prior records',()=>{const f=fixture(),l=f.open();l.save(f.input);const before=f.raw();f.fail();assert.throws(()=>l.save(f.input),/quota/);assert.equal(f.raw(),before)});
test('duplicate stored identities are rejected',()=>{const f=fixture(),l=f.open();l.save(f.input);const a=JSON.parse(f.raw());f.corrupt(JSON.stringify([a[0],a[0]]));assert.throws(()=>l.list())});

test('backup round trip and merge preserve existing records',()=>{const a=fixture(),b=fixture();a.open().save(a.input);const backup=a.open().exportBackup();assert.equal(b.open().importBackup(backup),1);assert.equal(b.open().list()[0].topic,'Fractions');assert.equal(b.open().importBackup(backup),0);assert.equal(b.open().list().length,1)});
test('backup collision never overwrites local lesson',()=>{const a=fixture(),b=fixture();a.open().save(a.input);b.open().save({...b.input,topic:'Local lesson'});assert.equal(b.open().importBackup(a.open().exportBackup()),0);assert.equal(b.open().list()[0].topic,'Local lesson')});
test('invalid backup leaves existing records intact',()=>{const f=fixture(),l=f.open();l.save(f.input);const before=f.raw();for(const raw of ['{','{}','{"schemaVersion":2,"lessons":[]}','{"schemaVersion":1,"lessons":[{}]}']){assert.throws(()=>l.importBackup(raw));assert.equal(f.raw(),before)}const record=JSON.parse(before)[0];assert.throws(()=>l.importBackup(JSON.stringify({schemaVersion:1,lessons:[record,record]})));assert.equal(f.raw(),before)});
