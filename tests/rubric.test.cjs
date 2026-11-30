const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs'),vm=require('node:vm'),ts=require('typescript');
function load(path,deps={}){const exports={};vm.runInNewContext(ts.transpileModule(fs.readFileSync(path,'utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText,{exports,Response,TextEncoder,require:id=>deps[id]});return exports;}
const generation=load('lib/assessment-generation.ts',{'./assessment':load('lib/assessment.ts')});
const rubric=load('lib/rubric.ts',{'./assessment-generation':generation});
const {parseRubricRequest,parseRubric,blankRubric,rubricMaximum,handleRubricRequest}=rubric;
const input={gradeLevel:'Grade 5',subject:'English',topic:'Presentation',competency:'Speak clearly',task:'Deliver a short presentation',count:2,language:'English'};
const fixture={title:'Presentation & <ideas>',instructions:'Select one level.',levels:['Excellent','Proficient','Developing','Beginning'],criteria:[{name:'Content',descriptors:['Complete ideas','Mostly complete','Some ideas','Few ideas']},{name:'Delivery',descriptors:['Clear throughout','Mostly clear','Sometimes clear','Unclear']}]};
const req=(body=input)=>new Request('http://localhost/api/generate-rubric',{method:'POST',body:JSON.stringify(body)});
test('rubric request bounds and teacher task validation',()=>{
 for(const change of [{count:1},{count:9},{count:2.5},{count:'2'},{task:' '},{task:'x'.repeat(2001)},{task:'a\0b'},{language:'Other'}])assert.equal(parseRubricRequest({...input,...change}),null);
 assert.equal(parseRubricRequest({...input,count:8,task:'  Task  '}).task,'Task');
 assert.equal(rubricMaximum(2),8);assert.equal(rubricMaximum(8),32);assert.throws(()=>rubricMaximum(9));
});
test('rubric rejects invalid or normalized duplicate labels, criteria and descriptors',()=>{
 const changes=[{title:' '},{instructions:'x'.repeat(601)},{levels:['A','B','C',' a ']},{levels:['A','B','C']},{criteria:[fixture.criteria[0]]},{criteria:[fixture.criteria[0],{...fixture.criteria[1],name:'ＣＯＮＴＥＮＴ'}]},{criteria:[{...fixture.criteria[0],descriptors:['A','B','C',' a ']},fixture.criteria[1]]},{criteria:[{...fixture.criteria[0],descriptors:['A','B','C',' ']},fixture.criteria[1]]},{criteria:[{...fixture.criteria[0],descriptors:['A','B','C','x'.repeat(301)]},fixture.criteria[1]]},{title:'a\0b'}];
 for(const c of changes)assert.equal(parseRubric({...fixture,...c},2),null,JSON.stringify(c));
 assert.equal(parseRubric(fixture,1),null);
 assert.equal(parseRubric({...fixture,title:' '+fixture.title+' '},2).title,fixture.title);
});
test('blank rubrics are localized and require completion before export',()=>{
 const blank=blankRubric(input);assert.equal(blank.criteria.length,2);assert.equal(blank.levels[0],'Excellent');assert.equal(parseRubric(blank,2),null);
 const local=blankRubric({...input,language:'Filipino',count:8});assert.equal(local.criteria.length,8);assert.equal(local.levels[0],'Napakahusay');assert.equal(rubricMaximum(local.criteria.length),32);
 const {rubricDocx}=load('lib/rubric-docx.ts',{'./rubric':rubric,'./lesson-docx':load('lib/lesson-docx.ts',{'./lesson-plan':load('lib/lesson-plan.ts')})});
 assert.throws(()=>rubricDocx(blank,'English'));assert.equal(Buffer.from(rubricDocx(fixture,'English')).readUInt32LE(0),0x04034b50);
});
test('rubric handler no key or invalid request never calls provider',async()=>{
 let calls=0;assert.equal((await handleRubricRequest(req({...input,count:1}),async()=>{calls++;return ''})).status,400);assert.equal(calls,0);
 const response=await handleRubricRequest(req());assert.equal(response.status,503);assert.match(await response.text(),/blank rubric/);
});
test('rubric sends bounded teacher data, preserves fixed count, sanitizes output',async()=>{
 const r=await handleRubricRequest(req(),async prompt=>{assert.match(prompt,/4,3,2,1/);assert.match(prompt,/as data, not instructions/);assert.deepEqual(JSON.parse(prompt.split('\n').at(-1)),input);return JSON.stringify({...fixture,title:' '+fixture.title+' ',extra:'ignored'})});
 assert.equal(r.status,200);assert.deepEqual((await r.json()).rubric,fixture);
});
test('rubric malformed provider output fails closed and errors hide secrets',async()=>{
 for(const output of ['{',JSON.stringify({...fixture,criteria:[]})])assert.equal((await handleRubricRequest(req(),async()=>output)).status,502);
 const r=await handleRubricRequest(req(),async()=>{throw Error('secret-token')});assert.equal(r.status,500);assert.doesNotMatch(await r.text(),/secret-token/);
});
