const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
const ts=require('typescript');
function load(path,deps={}){const exports={};vm.runInNewContext(ts.transpileModule(fs.readFileSync(path,'utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText,{exports,Response,require:id=>deps[id]});return exports;}
const generation=load('lib/assessment-generation.ts',{'./assessment':load('lib/assessment.ts')});
const {handleAssessmentRequest}=load('lib/assessment-handler.ts',{'./assessment-generation':generation});
const input={gradeLevel:'Grade 5',subject:'Filipino',topic:'Pangngalan',competency:'Identify nouns',count:1,language:'Filipino'};
const req=(body=input)=>new Request('http://localhost/api/generate-assessment',{method:'POST',body:JSON.stringify(body)});
test('invalid assessment request returns 400 without provider',async()=>{assert.equal((await handleAssessmentRequest(req({...input,count:0}),async()=>{throw Error('unexpected')})).status,400)});
test('missing provider returns 503',async()=>{assert.equal((await handleAssessmentRequest(req())).status,503)});
test('valid provider output returns assessment',async()=>{const r=await handleAssessmentRequest(req(),async()=>JSON.stringify({title:'Quiz',items:[{question:'Alin?',choices:['A','B','C','D'],answer:0}]}));assert.equal(r.status,200);assert.equal((await r.json()).assessment.items.length,1)});
test('invalid provider output returns 502',async()=>{assert.equal((await handleAssessmentRequest(req(),async()=>'{')).status,502)});
test('provider failure does not disclose secret',async()=>{const r=await handleAssessmentRequest(req(),async()=>{throw Error('secret-token')});assert.equal(r.status,500);assert.ok(!(await r.text()).includes('secret-token'))});
