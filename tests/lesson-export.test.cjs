const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
const ts=require('typescript');
function load(path,deps={}) {
 const exports={};
 const js=ts.transpileModule(fs.readFileSync(path,'utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText;
 vm.runInNewContext(js,{exports,require:id=>{if(!(id in deps))throw Error(id);return deps[id]}});
 return exports;
}
const {lessonExportHtml}=load('lib/lesson-export.ts',{'./lesson-plan':load('lib/lesson-plan.ts')});
function fixture(){const plan=Object.fromEntries(['learningCompetency','learnerContext','preLesson','learningExperience','guidedPractice','independentPractice','assessment','assignment','remediation','enrichment'].map(k=>[k,'value-'+k]));plan.objectives=['objective-marker'];plan.materials=['material-marker'];return {gradeLevel:'Grade 5',subject:'Mathematics',topic:'Fractions',format:'DLL',plan};}
test('export preserves all fields and metadata',()=>{const f=fixture(),html=lessonExportHtml(f);for(const v of Object.values(f.plan).flat())assert.ok(html.includes(v));for(const k of ['gradeLevel','subject','topic','format'])assert.ok(html.includes(f[k]));assert.ok(html.includes('size:A4'))});
test('export escapes untrusted text',()=>{const f=fixture();f.topic='<script>alert(1)</script>';f.plan.objectives=['<img src=x onerror=alert(1)> & "'];const html=lessonExportHtml(f);assert.ok(!html.includes('<script>'));assert.ok(!html.includes('<img'));assert.ok(html.includes('&lt;script&gt;'));assert.ok(html.includes('&amp; &quot;'))});
test('invalid lesson is rejected',()=>{assert.throws(()=>lessonExportHtml({...fixture(),plan:{}}));assert.throws(()=>lessonExportHtml({...fixture(),topic:''}))});
