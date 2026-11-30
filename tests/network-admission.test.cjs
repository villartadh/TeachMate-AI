const {test}=require('node:test');
const assert=require('node:assert/strict');
const {network,env,signed,request,load}=require('./network-harness.cjs');
const {readNetworkConfig,admitNetworkGeneration}=network;
function store(decision={status:'admitted'}){
 const calls={acquire:0,release:0};
 return {calls,async acquire(){calls.acquire++;return decision},async release(){calls.release++}};
}
test('network mode requires explicit complete safe configuration',()=>{
 assert.ok(readNetworkConfig(env));
 for(const overrides of [
  {TEACHMATE_NETWORK_MODE:undefined},{TEACHMATE_NETWORK_ADMISSION:undefined},
  {TEACHMATE_NETWORK_ORIGIN:'http://teachmate.test'},{TEACHMATE_NETWORK_ORIGIN:'https://teachmate.test/path'},
  {TEACHMATE_GATEWAY_HMAC_KEY:'weak'},{TEACHMATE_NETWORK_NAMESPACE:'bad:key'},
  {TEACHMATE_NETWORK_REDIS_URL:'redis://remote.test:6379'},{TEACHMATE_NETWORK_REDIS_URL:'rediss://remote.test:6379'},
  {TEACHMATE_NETWORK_REDIS_URL:'redis://localhost/not-a-db'},
  {TEACHMATE_USER_REQUESTS_MINUTE:'0'},{TEACHMATE_USER_REQUESTS_MINUTE:'99'},
  {TEACHMATE_GLOBAL_CONCURRENT:'0'},{TEACHMATE_USER_REQUESTS_DAY:'1'},
  {TEACHMATE_GLOBAL_REQUESTS_DAY:'1'}
 ])assert.equal(readNetworkConfig({...env,...overrides}),null,JSON.stringify(overrides));
 assert.ok(readNetworkConfig({...env,TEACHMATE_NETWORK_REDIS_URL:'rediss://test:fake@remote.test:6379/0'}));
});
test('missing or invalid configuration fails before admission or body read',async()=>{
 const s=store();const req=request();
 assert.equal((await admitNetworkGeneration(req,{},s)).status,503);
 assert.equal(s.calls.acquire,0);assert.equal(req.bodyUsed,false);
});
test('gateway signature rejects missing, forged, expired, replay-scope and malformed claims',async()=>{
 const now=Math.floor(Date.now()/1000),path='/api/generate-lesson';
 for(const token of ['',signed('{}',path,{},'00'.repeat(32)),signed('{}',path,{iat:now-30,exp:now-1}),
  signed('{}',path,{iat:now+10,exp:now+20}),signed('{}',path,{exp:now+60}),
  signed('{}',path,{aud:'https://other.test'}),signed('{}','/api/generate-reviewer'),
  signed('{}',path,{sub:'person@example.com'}),signed('{}',path,{method:'GET'}),
  signed('{}',path,{nonce:'bad'}),signed('{}',path,{extra:'unexpected'})]){
  const s=store(),req=request('{}',path,token);
  assert.equal((await admitNetworkGeneration(req,env,s)).status,401);
  assert.equal(s.calls.acquire,0);assert.equal(req.bodyUsed,false);
 }
});
test('untrusted origin and forwarding are rejected before admission',async()=>{
 for(const extra of [{host:'other.test'},{'x-forwarded-host':'other.test'},{'x-forwarded-proto':'http'},
  {origin:'https://other.test'},{origin:'null'},{'sec-fetch-site':'cross-site'}]){
  const s=store(),req=request('{}',undefined,undefined,extra);
  assert.equal((await admitNetworkGeneration(req,env,s)).status,403);assert.equal(s.calls.acquire,0);
  assert.equal(req.bodyUsed,false);
 }
});
test('accepted envelope is bound to exact body bytes and releases once',async()=>{
 const s=store(),req=request('{"topic":"sample"}');
 const admitted=await admitNetworkGeneration(req,env,s);
 assert.equal(await admitted.verifyBody(req),true);assert.equal(req.bodyUsed,false);
 assert.equal(await admitted.verifyBody(request('{"topic":"changed"}')),false);
 await admitted.release();await admitted.release();
 assert.deepEqual(s.calls,{acquire:1,release:1});
});
test('store decisions map to safe status, retry and outage responses',async()=>{
 for(const [decision,status,retry] of [[{status:'replay'},401,null],[{status:'limited',retryAfter:7},429,'7'],[undefined,503,null],[{status:'limited',retryAfter:-1},503,null]]){
  const s=store();s.acquire=async()=>decision;
  const r=await admitNetworkGeneration(request(),env,s);
  assert.equal(r.status,status);assert.equal(r.headers.get('retry-after'),retry);
 }
 const s=store();s.acquire=async()=>{throw Error('redis-secret-value')};
 const denied=await admitNetworkGeneration(request(),env,s);
 assert.equal(denied.status,503);assert.doesNotMatch(await denied.text(),/redis-secret-value/);
});
function wrapper(s,e=env){
 return load('lib/request-limit.ts',{'./network-admission':{admitNetworkGeneration:req=>admitNetworkGeneration(req,e,s)}},e);
}
test('network wrapper validates body and releases lease on denial, success and work failure',async()=>{
 const s=store(),guard=wrapper(s);let invoked=0;
 const work=async r=>{invoked++;assert.equal(await r.text(),'{}');return new Response('ok')};
 assert.equal((await guard.withGenerationRequest(request('changed','/api/generate-lesson',signed()),work)).status,401);
 assert.equal((await guard.withGenerationRequest(request('x'.repeat(65537)),work)).status,413);
 assert.equal((await guard.withGenerationRequest(request(),work)).status,200);
 await assert.rejects(guard.withGenerationRequest(request(),async()=>{throw Error('work error')}));
 assert.equal(invoked,1);assert.deepEqual(s.calls,{acquire:4,release:4});
 assert.equal(guard.networkModelOptions().max_output_tokens,8192);
 assert.equal(wrapper(s,{}).networkModelOptions().max_output_tokens,undefined);
});
test('store release failure does not leak data or replace completed work',async()=>{
 const s=store();s.release=async()=>{throw Error('private connection details')};
 const r=await wrapper(s).withGenerationRequest(request(),async()=>new Response('safe'));
 assert.equal(await r.text(),'safe');
});
test('all five production routes use authenticated wrapper and network output cap (mock provider)',async()=>{
 const s=store(),guard=wrapper(s),capacity=load('lib/generation-capacity.ts');
 const generation=load('lib/assessment-generation.ts',{'./assessment':load('lib/assessment.ts')});
 const lesson=Object.fromEntries(['learningCompetency','learnerContext','preLesson','learningExperience','guidedPractice','independentPractice','assessment','assignment','remediation','enrichment'].map(k=>[k,'Sample']));
 lesson.objectives=['Objective'];lesson.materials=['Paper'];
 const fixtures=[
  ['lesson','lesson-plan',load('lib/lesson-plan.ts'),lesson],
  ['assessment','assessment-handler',load('lib/assessment-handler.ts',{'./assessment-generation':generation}),{title:'Test',items:[{question:'2+2?',choices:['2','3','4','5'],answer:2}]}],
  ['reviewer','reviewer',load('lib/reviewer.ts',{'./assessment-generation':generation}),{title:'Study',overview:'Math',items:[{concept:'Addition',explanation:'Combine numbers'}]}],
  ['worksheet','worksheet',load('lib/worksheet.ts',{'./assessment-generation':generation}),{title:'Test',instructions:'Answer',items:[{activity:'2+2?',answer:'4'}]}],
  ['rubric','rubric',load('lib/rubric.ts',{'./assessment-generation':generation}),{title:'Rubric',instructions:'Select one level',levels:['A','B','C','D'],criteria:[{name:'Content',descriptors:['All','Most','Some','Few']},{name:'Delivery',descriptors:['Clear','Mostly clear','Sometimes clear','Unclear']}]}]
 ];
 for(const [name,handler,dependency,output] of fixtures){
  const body=JSON.stringify({gradeLevel:'5',subject:'Math',topic:'Fractions',competency:'Add fractions',format:'DLL',count:name==='rubric'?2:1,language:'English',task:'Demonstrate fractions'});
  const path='/api/generate-'+name;let calls=0;
  const route=load('app'+path+'/route.ts',{'@/lib/request-limit':guard,'@/lib/generation-capacity':capacity,
   ['@/lib/'+handler]:dependency,openai:class {
    constructor(opts){assert.equal(opts.apiKey,'mock-only');assert.equal(opts.timeout,90000);assert.equal(opts.maxRetries,0);}
    responses={create:async opts=>{calls++;assert.equal(opts.max_output_tokens,8192);return {output_text:JSON.stringify(output)};}}
   }},{...env,OPENAI_API_KEY:'mock-only'});
  assert.equal((await route.POST(request(body,path,''))).status,401);
  assert.equal((await route.POST(request(body,path,signed('different body',path)))).status,401);
  assert.equal(calls,0);
  assert.equal((await route.POST(request(body,path))).status,200,name);assert.equal(calls,1);
 }
 assert.deepEqual(s.calls,{acquire:10,release:10});
});
