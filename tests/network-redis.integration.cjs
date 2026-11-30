const {test}=require('node:test');
const assert=require('node:assert/strict');
const {randomBytes}=require('node:crypto');
const {env,network,request,signed}=require('./network-harness.cjs');
const {createClient}=require('@redis/client');
const redisUrl=process.env.TEACHMATE_TEST_REDIS_URL;
if(!redisUrl)throw Error('TEACHMATE_TEST_REDIS_URL is required for real Redis integration');
const clientEnv=overrides=>({...env,TEACHMATE_NETWORK_REDIS_URL:redisUrl,
 TEACHMATE_NETWORK_NAMESPACE:'ci-'+randomBytes(8).toString('hex'),...overrides});
const admit=(e,sub='teacher_test',path='/api/generate-lesson',token=signed('{}',path,{sub}))=>
 network.admitNetworkGeneration(request('{}',path,token),e);
const accepted=r=>{assert.equal(typeof r.release,'function');return r};
test('atomic cross-connection concurrency, replay, lease expiry, and anonymized keys',async()=>{
 const e=clientEnv({});
 const [one,two]=await Promise.all([admit(e),admit(e)]);
 const results=[one,two];const allowed=results.find(r=>typeof r.release==='function');
 assert.ok(allowed);assert.equal(results.find(r=>r instanceof Response).status,429);
 const second=accepted(await admit(e,'teacher_two','/api/generate-reviewer'));
 const busy=await admit(e,'teacher_three');assert.equal(busy.status,429);assert.equal(busy.headers.get('retry-after'),'5');
 await allowed.release();
 const token=signed('{}','/api/generate-worksheet',{sub:'teacher_three'});
 const third=accepted(await admit(e,'teacher_three','/api/generate-worksheet',token));
 await third.release();
 assert.equal((await admit(e,'teacher_three','/api/generate-worksheet',token)).status,401);
 const client=createClient({url:redisUrl});
 client.on('error',()=>{});
 await client.connect();
 try{
  const keys=await client.keys('teachmate:{'+e.TEACHMATE_NETWORK_NAMESPACE+'}:*');
  assert.ok(keys.length>=7);
  assert.ok(keys.every(k=>!k.includes('teacher_')));
  // Simulate an expired, crashed worker's lease using the store clock.
  const active=keys.filter(k=>k.endsWith(':active'));
  for(const key of active)for(const member of await client.zRange(key,0,-1))await client.zAdd(key,[{score:1,value:member}]);
  const recovered=accepted(await admit(e,'teacher_two'));
  await recovered.release();
 }finally{await client.quit();await second.release();}
});
test('shared per-user and global daily allowance across independent Redis clients',async()=>{
 const e=clientEnv({TEACHMATE_USER_REQUESTS_MINUTE:'2',TEACHMATE_USER_REQUESTS_DAY:'2',
  TEACHMATE_GLOBAL_REQUESTS_MINUTE:'4',TEACHMATE_GLOBAL_REQUESTS_DAY:'4'});
 for(let i=0;i<2;i++)await accepted(await admit(e,'teacher_a')).release();
 const userDenied=await admit(e,'teacher_a');
 assert.equal(userDenied.status,429);assert.ok(Number(userDenied.headers.get('retry-after'))>0);
 for(let i=0;i<2;i++)await accepted(await admit(e,'teacher_b')).release();
 const globalDenied=await admit(e,'teacher_c');
 assert.equal(globalDenied.status,429);assert.ok(Number(globalDenied.headers.get('retry-after'))>0);
});
test('simultaneous duplicate nonce is accepted at most once across routes and connections',async()=>{
 const e=clientEnv({});
 const token=signed('{}','/api/generate-worksheet',{sub:'teacher_a'});
 const results=await Promise.all(Array.from({length:5},()=>admit(e,'teacher_a','/api/generate-worksheet',token)));
 assert.equal(results.filter(r=>typeof r.release==='function').length,1);
 assert.equal(results.filter(r=>r.status===401).length,4);
 await results.find(r=>typeof r.release==='function').release();
});
test('unreachable Redis fails closed without exposing endpoint credentials',async()=>{
 const e=clientEnv({TEACHMATE_NETWORK_REDIS_URL:'redis://test:private@127.0.0.1:1'});
 const r=await admit(e);assert.equal(r.status,503);assert.doesNotMatch(await r.text(),/private|127\.0\.0\.1/);
});
