const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs'),vm=require('node:vm'),ts=require('typescript');
const exportsObj={};vm.runInNewContext(ts.transpileModule(fs.readFileSync('lib/draft-file.ts','utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText,{exports:exportsObj,TextEncoder});
const {encodeDraftFile,decodeDraftFile,MAX_DRAFT_BYTES}=exportsObj;
const fixtures={assessment:{title:'',items:[{question:' partial ',choices:['','','',''],answer:-1}]},worksheet:{title:'Draft',instructions:'',items:[{activity:'Pangngalan',answer:''}]},reviewer:{title:'Draft',overview:'',items:[{concept:'',explanation:'保留'}]},rubric:{title:'Draft',instructions:'',levels:['','','',''],criteria:[{name:'',descriptors:['','','','']},{name:'',descriptors:['','','','']}]}};
test('all four incomplete drafts round trip exactly, without a review flag',()=>{
 for(const [kind,draft] of Object.entries(fixtures)){
  const encoded=encodeDraftFile(kind,'Filipino',draft);assert.ok(encoded);
  assert.deepEqual(JSON.parse(JSON.stringify(decodeDraftFile(encoded,kind))),{schemaVersion:1,kind,language:'Filipino',draft});
 }
});
test('reject unknown schema, wrong tool, review injection and unexpected fields',()=>{
 const valid=JSON.parse(encodeDraftFile('assessment','English',fixtures.assessment));
 for(const raw of [{...valid,schemaVersion:2},{...valid,reviewed:true},{...valid,language:'Other'},{...valid,draft:{...valid.draft,reviewed:true}},{...valid,draft:{...valid.draft,items:[{...valid.draft.items[0],extra:'private'}]}}])assert.equal(decodeDraftFile(JSON.stringify(raw),'assessment'),null);
 assert.equal(decodeDraftFile(JSON.stringify(valid),'worksheet'),null);assert.equal(decodeDraftFile('{','assessment'),null);
});
test('reject invalid structure, counts, answer index and oversized fields',()=>{
 const draft=fixtures.assessment;
 for(const bad of [{...draft,items:[]},{...draft,items:Array(51).fill(draft.items[0])},{...draft,items:[{...draft.items[0],answer:4}]},{...draft,items:[{...draft.items[0],choices:['a']}]},{...draft,title:'x'.repeat(4001)}])assert.equal(encodeDraftFile('assessment','English',bad),null);
 assert.equal(encodeDraftFile('rubric','English',{...fixtures.rubric,criteria:[fixtures.rubric.criteria[0]]}),null);
 assert.equal(decodeDraftFile('x'.repeat(MAX_DRAFT_BYTES+1),'assessment'),null);
});
test('duplicate answers and blank work remain recoverable rather than classroom-ready',()=>{
 const incomplete={title:'',items:[{question:'repeat',choices:['a','a','',''],answer:-1},{question:'repeat',choices:['','','',''],answer:-1}]};
 assert.ok(decodeDraftFile(encodeDraftFile('assessment','English',incomplete),'assessment'));
});
