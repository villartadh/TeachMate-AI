const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs'),vm=require('node:vm'),ts=require('typescript');
function load(path,deps={}){const exports={};vm.runInNewContext(ts.transpileModule(fs.readFileSync(path,'utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText,{exports,Response,require:id=>{if(!(id in deps))throw Error(id);return deps[id]}});return exports;}
const assessment=load('lib/assessment.ts');
const generation=load('lib/assessment-generation.ts',{'./assessment':assessment});
const worksheet=load('lib/worksheet.ts',{'./assessment-generation':generation});
const reviewer=load('lib/reviewer.ts',{'./assessment-generation':generation});
const {createBlankAssessment,createBlankWorksheet,createBlankReviewer}=load('lib/blank-toolkit.ts',{'./assessment-generation':generation});
const factories=[[createBlankAssessment,assessment.parseAssessment],[createBlankWorksheet,worksheet.parseWorksheet],[createBlankReviewer,reviewer.parseReviewer]];
const input={gradeLevel:'Grade 5',subject:'Filipino',topic:' Pangngalan ',competency:'Identify nouns',count:2,language:'Filipino'};
test('blank toolkit validates context, counts and language before creating anything',()=>{
 for(const [create] of factories){
  for(const raw of [null,{},...([{count:0},{count:51},{count:2.5},{count:'2'},{topic:' '},{competency:'x'.repeat(2001)},{language:'Other'}].map(c=>({...input,...c})))])assert.equal(create(raw),null);
  for(const count of [1,50]){const result=create({...input,count});assert.equal(result.draft.items.length,count);assert.equal(result.draft.title,'Pangngalan');assert.equal(result.language,'Filipino')}
 }
});
test('blank drafts are independent, incomplete and cannot authorize export',()=>{
 for(const [create,parse] of factories){
  const {draft}=create(input);assert.equal(parse(draft,2),null);assert.notEqual(draft.items[0],draft.items[1]);assert.notEqual(create(input).draft,draft);
 }
 const {draft}=createBlankAssessment(input);assert.equal(draft.items[0].answer,-1);assert.equal(draft.items[1].answer,-1);assert.notEqual(draft.items[0].choices,draft.items[1].choices);assert.throws(()=>assessment.assessmentText(draft,true));
});
test('manual quiz needs explicit correct answers and distinct completed content',()=>{
 const {draft}=createBlankAssessment({...input,count:1});draft.items[0].question='Which is a noun?';draft.items[0].choices=['child','run','quickly','pretty'];
 assert.equal(assessment.parseAssessment(draft,1),null);draft.items[0].answer=0;assert.ok(assessment.parseAssessment(draft,1));
 const student=assessment.assessmentText(draft,false,'Filipino'),teacher=assessment.assessmentText(draft,true,'Filipino');
 assert.ok(!student.includes('Susi sa Pagwawasto'));assert.ok(teacher.endsWith('1. A'));
 draft.items[0].choices[1]=' CHILD ';assert.equal(assessment.parseAssessment(draft,1),null);
});
test('manual worksheet defaults instructions in its own language and requires answers',()=>{
 const en=createBlankWorksheet({...input,language:'English',count:1}),fil=createBlankWorksheet({...input,count:1});
 assert.equal(en.language,'English');assert.equal(en.draft.instructions,'Complete the following activities.');assert.equal(fil.language,'Filipino');assert.match(fil.draft.instructions,/Sagutin/);
 en.draft.items[0].activity='Name a noun';assert.equal(worksheet.parseWorksheet(en.draft,1),null);en.draft.items[0].answer='Child';assert.ok(worksheet.parseWorksheet(en.draft,1));
});
test('manual reviewer needs teacher-authored overview and distinct concepts',()=>{
 const {draft}=createBlankReviewer(input);
 assert.equal(draft.overview,'');draft.items[0]={concept:'Nouns',explanation:'Names'};draft.items[1]={concept:'Verbs',explanation:'Actions'};assert.equal(reviewer.parseReviewer(draft,2),null);
 draft.overview='Review word types';assert.ok(reviewer.parseReviewer(draft,2));draft.items[1].concept=' nouns ';assert.equal(reviewer.parseReviewer(draft,2),null);
});
