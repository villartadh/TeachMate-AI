const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
const ts=require('typescript');
function load(path,deps={}){const exports={};vm.runInNewContext(ts.transpileModule(fs.readFileSync(path,'utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText,{exports,Response,require:id=>deps[id]});return exports;}
const generation=load('lib/assessment-generation.ts',{'./assessment':load('lib/assessment.ts')});
const {parseReviewer,handleReviewerRequest}=load('lib/reviewer.ts',{'./assessment-generation':generation});
const input={gradeLevel:'Grade 5',subject:'Filipino',topic:'Pangngalan',competency:'Identify nouns',count:1,language:'Filipino'};
const fixture={title:'Pangngalan',overview:'Sagutin.',items:[{concept:'Magbigay ng pangngalan.',explanation:'Bata'}]};
const req=(body=input)=>new Request('http://localhost/api/generate-reviewer',{method:'POST',body:JSON.stringify(body)});
test('reviewer rejects invalid count and blank explanation',()=>{assert.equal(parseReviewer(fixture,2),null);assert.equal(parseReviewer({...fixture,items:[{concept:'A',explanation:' '}]},1),null)});
test('reviewer rejects normalized duplicate activities',()=>{assert.equal(parseReviewer({...fixture,items:[{concept:'A B',explanation:'x'},{concept:'a  b',explanation:'y'}]},2),null)});
test('reviewer rejects invalid input before provider',async()=>{assert.equal((await handleReviewerRequest(req({...input,count:0}),async()=>{throw Error('unexpected')})).status,400)});
test('reviewer missing provider',async()=>{assert.equal((await handleReviewerRequest(req())).status,503)});
test('reviewer valid output',async()=>{const r=await handleReviewerRequest(req(),async()=>JSON.stringify(fixture));assert.equal(r.status,200);assert.deepEqual((await r.json()).reviewer,fixture)});
test('reviewer malformed output',async()=>{assert.equal((await handleReviewerRequest(req(),async()=>'{')).status,502)});
test('reviewer provider error hides secrets',async()=>{const r=await handleReviewerRequest(req(),async()=>{throw Error('secret-token')});assert.equal(r.status,500);assert.ok(!(await r.text()).includes('secret-token'))});
