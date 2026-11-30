const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
const ts=require('typescript');
function load(path,deps={}){const exports={};vm.runInNewContext(ts.transpileModule(fs.readFileSync(path,'utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText,{exports,require:id=>deps[id]});return exports;}
const {parseAssessmentRequest,generateAssessment}=load('lib/assessment-generation.ts',{'./assessment':load('lib/assessment.ts')});
const input={gradeLevel:'Grade 5',subject:'Filipino',topic:'Pangngalan',competency:'Identify nouns',count:1,language:'Filipino'};
test('request rejects invalid count, language and missing fields',()=>{for(const patch of [{count:0},{count:51},{count:1.5},{language:'Other'},{topic:' '},{competency:null}])assert.equal(parseAssessmentRequest({...input,...patch}),null)});
test('mock provider receives teacher metadata and returns validated assessment',async()=>{const result=await generateAssessment(input,async prompt=>{assert.ok(prompt.includes('Pangngalan'));assert.ok(prompt.includes('Filipino'));return JSON.stringify({title:'Quiz',items:[{question:'Alin?',choices:['A','B','C','D'],answer:0}]})});assert.equal(result.items.length,1)});
test('invalid input never invokes provider',async()=>{assert.equal(await generateAssessment({...input,count:0},async()=>{throw Error('unexpected provider call')}),null)});
test('malformed and wrong-count provider outputs rejected',async()=>{for(const output of ['bad json','{"title":"Quiz","items":[]}'])assert.equal(await generateAssessment(input,async()=>output),null)});
