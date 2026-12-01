const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
const ts=require('typescript');
function load(path, deps={}, env={}) {
 const js=ts.transpileModule(fs.readFileSync(path,'utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022,esModuleInterop:true}}).outputText;
 const exports={}; vm.runInNewContext(js,{exports,require:id=>{if(!(id in deps))throw Error(id);return deps[id]},Response,Request,Headers,URL,Uint8Array,setTimeout,clearTimeout,process:{env},console:{error(){}}}); return exports;
}
const parser=load('lib/lesson-plan.ts');
const limit=load('lib/request-limit.ts');
const capacity=load('lib/generation-capacity.ts');
const route=load('app/api/generate-lesson/route.ts',{'openai':class {constructor(){throw Error('Must not initialize without credentials')}},'@/lib/lesson-plan':parser,'@/lib/request-limit':limit,'@/lib/generation-capacity':capacity});
const post=body=>route.POST(new Request('http://localhost/api/generate-lesson',{method:'POST',body}));
test('malformed JSON returns 400',async()=>assert.equal((await post('{')).status,400));
test('missing fields returns 400',async()=>assert.equal((await post('{}')).status,400));
test('valid request without key returns safe 503',async()=>{const r=await post(JSON.stringify({gradeLevel:'5',subject:'Math',topic:'Fractions',competency:'Add fractions',format:'DLL'}));assert.equal(r.status,503);assert.equal((await r.json()).success,false)});

const valid={gradeLevel:'5',subject:'Math',topic:'Fractions',competency:'Add fractions',format:'DLL'};
const plan=Object.fromEntries(['learningCompetency','learnerContext','preLesson','learningExperience','guidedPractice','independentPractice','assessment','assignment','remediation','enrichment'].map(k=>[k,'Sample']));
plan.objectives=['Objective'];plan.materials=['Paper'];
function mockPost(create,body=valid){const mock=load('app/api/generate-lesson/route.ts',{'openai':class {constructor(options){assert.equal(options.timeout,90000);assert.equal(options.maxRetries,0)} responses={create}},'@/lib/lesson-plan':parser,'@/lib/request-limit':limit,'@/lib/generation-capacity':capacity},{OPENAI_API_KEY:'mock-only'});return mock.POST(new Request('http://localhost/api/generate-lesson',{method:'POST',body:JSON.stringify(body)}));}
test('mock provider valid response returns structured plan',async()=>{const r=await mockPost(async input=>{assert.equal(input.text.format.strict,true);return {output_text:JSON.stringify(plan)}});assert.equal(r.status,200);assert.deepEqual((await r.json()).lessonPlan,plan)});
test('mock provider malformed output returns 502',async()=>assert.equal((await mockPost(async()=>({output_text:'invalid'}))).status,502));
test('mock provider wrong schema returns 502',async()=>assert.equal((await mockPost(async()=>({output_text:JSON.stringify({...plan,materials:[123]})}))).status,502));
test('provider exception does not leak secret',async()=>{const r=await mockPost(async()=>{throw Error('private-token')});assert.equal(r.status,500);assert.doesNotMatch(await r.text(),/private-token/)});
test('blank input rejected before provider',async()=>assert.equal((await mockPost(async()=>{throw Error('unexpected call')},{...valid,topic:'  '})).status,400));

test('request guard rejects oversized declared body',async()=>{const r=await limit.boundedGenerationRequest(new Request('http://localhost',{method:'POST',body:'x',headers:{'content-length':'65537'}}));assert.equal(r.status,413)});
test('request guard rejects actual oversized body',async()=>assert.equal((await post('x'.repeat(65537))).status,413));
test('request guard preserves exact limit bytes',async()=>{const r=await limit.boundedGenerationRequest(new Request('http://localhost',{method:'POST',body:'x'.repeat(65536)}));assert.equal((await r.text()).length,65536)});

test('generation capacity rejects excess concurrent work and recovers',async()=>{const run=capacity.createGenerationCapacity(1);let release;const pending=run(()=>new Promise(resolve=>{release=resolve}));const busy=await run(async()=>new Response('unexpected'));assert.equal(busy.status,429);assert.equal(busy.headers.get('Retry-After'),'5');release(new Response('ok'));assert.equal((await pending).status,200);assert.equal((await run(async()=>new Response('ok'))).status,200)});
test('generation capacity releases slot on exception',async()=>{const run=capacity.createGenerationCapacity(1);await assert.rejects(run(async()=>{throw Error('failure')}));assert.equal((await run(async()=>new Response('ok'))).status,200)});

test('slow request body expires and releases reader',async()=>{let cancelled=false;const stream=new ReadableStream({cancel(){cancelled=true}});const req=new Request('http://localhost',{method:'POST',body:stream,duplex:'half'});const r=await limit.boundedGenerationRequest(req,20);assert.equal(r.status,408);assert.equal(cancelled,true);assert.equal(stream.locked,false)});

test('cross-origin generation rejected before provider',async()=>{for(const headers of [{origin:'https://untrusted.example'},{'sec-fetch-site':'cross-site'},{origin:'null'}]){const r=await route.POST(new Request('http://localhost/api/generate-lesson',{method:'POST',body:'{}',headers}));assert.equal(r.status,403);}});
test('same-origin request reaches validation',async()=>{const r=await route.POST(new Request('http://localhost/api/generate-lesson',{method:'POST',body:'{}',headers:{origin:'http://localhost'}}));assert.equal(r.status,400);});

test('network mode fails closed before reading generation body',async()=>{const guard=load('lib/request-limit.ts',{}, {TEACHMATE_NETWORK_MODE:'1'});const r=await guard.boundedGenerationRequest(new Request('http://localhost',{method:'POST',body:'{}'}));assert.equal(r.status,503);});

test('local request guard rejects DNS rebinding and untrusted forwarded hosts',async()=>{
 for(const [url,headers] of [
  ['http://untrusted.example:3100',{origin:'http://untrusted.example:3100'}],
  ['http://localhost:3100',{host:'untrusted.example:3100'}],
  ['http://localhost:3100',{'x-forwarded-host':'untrusted.example'}],
  ['http://localhost:3100',{host:'localhost:3100, untrusted.example'}],
  ['http://localhost:3100',{host:'localhost@untrusted.example'}],
  ['http://localhost:3100',{host:'localhost:65536'}],
  ['http://localhost:3100',{host:'127.0.0.1.untrusted.example'}]
 ]){
  const stream=new ReadableStream();
  const req=new Request(url,{method:'POST',headers,body:stream,duplex:'half'});
  const r=await limit.boundedGenerationRequest(req);
  assert.equal(r.status,403,url+' '+JSON.stringify(headers));
  assert.equal(req.bodyUsed,false);
  assert.equal(stream.locked,false);
 }
});
test('local request guard permits explicit loopback authorities',async()=>{
 for(const host of ['localhost:3100','127.0.0.1:3100','[::1]:3100']){
  const result=await limit.boundedGenerationRequest(new Request('http://'+host,{method:'POST',body:'{}',headers:{host,origin:'http://'+host}}));
  assert.equal(await result.text(),'{}');
 }
});

test('local origin validation uses the validated browser Host rather than normalized internal URL',async()=>{
 const base='http://localhost:3100';
 const host='127.0.0.1:3100';
 const ok=await limit.boundedGenerationRequest(new Request(base,{method:'POST',body:'{}',headers:{host,origin:'http://'+host}}));
 assert.equal(await ok.text(),'{}');
 const denied=await limit.boundedGenerationRequest(new Request(base,{method:'POST',body:'{}',headers:{host,origin:base}}));
 assert.equal(denied.status,403);
});
