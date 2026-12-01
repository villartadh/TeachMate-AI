const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
const ts=require('typescript');
function load(path,deps={}){const exports={};vm.runInNewContext(ts.transpileModule(fs.readFileSync(path,'utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText,{exports,Response,require:id=>deps[id]});return exports;}
const generation=load('lib/assessment-generation.ts',{'./assessment':load('lib/assessment.ts')});
const {parseWorksheet,handleWorksheetRequest}=load('lib/worksheet.ts',{'./assessment-generation':generation});
const input={gradeLevel:'Grade 5',subject:'Filipino',topic:'Pangngalan',competency:'Identify nouns',count:1,language:'Filipino'};
const fixture={title:'Pangngalan',instructions:'Sagutin.',items:[{activity:'Magbigay ng pangngalan.',answer:'Bata'}]};
const req=(body=input)=>new Request('http://localhost/api/generate-worksheet',{method:'POST',body:JSON.stringify(body)});
test('worksheet rejects invalid count and blank answer',()=>{assert.equal(parseWorksheet(fixture,2),null);assert.equal(parseWorksheet({...fixture,items:[{activity:'A',answer:' '}]},1),null)});
test('worksheet rejects normalized duplicate activities',()=>{assert.equal(parseWorksheet({...fixture,items:[{activity:'A B',answer:'x'},{activity:'a  b',answer:'y'}]},2),null)});
test('worksheet rejects invalid input before provider',async()=>{assert.equal((await handleWorksheetRequest(req({...input,count:0}),async()=>{throw Error('unexpected')})).status,400)});
test('worksheet missing provider',async()=>{assert.equal((await handleWorksheetRequest(req())).status,503)});
test('worksheet valid output',async()=>{const r=await handleWorksheetRequest(req(),async()=>JSON.stringify(fixture));assert.equal(r.status,200);assert.deepEqual((await r.json()).worksheet,fixture)});
test('worksheet malformed output',async()=>{assert.equal((await handleWorksheetRequest(req(),async()=>'{')).status,502)});
test('worksheet provider error hides secrets',async()=>{const r=await handleWorksheetRequest(req(),async()=>{throw Error('secret-token')});assert.equal(r.status,500);assert.ok(!(await r.text()).includes('secret-token'))});
