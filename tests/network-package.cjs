// Verify the actual relocated standalone server with Redis; no OpenAI key.
const assert=require('node:assert/strict');
const path=require('node:path');
const http=require('node:http');
const {spawn}=require('node:child_process');
const {env,signed,headers}=require('./network-harness.cjs');
const root=process.argv[2],redisUrl=process.env.TEACHMATE_TEST_REDIS_URL;
if(!root||!redisUrl)throw Error('Package directory and TEACHMATE_TEST_REDIS_URL required');
const port=3101;
const child=spawn(process.execPath,[path.resolve(root,'start.cjs')],{
 cwd:root,env:{...process.env,...env,TEACHMATE_NETWORK_REDIS_URL:redisUrl,TEACHMATE_PORT:String(port),
  TEACHMATE_USER_REQUESTS_MINUTE:'12',TEACHMATE_GLOBAL_REQUESTS_MINUTE:'30',
  TEACHMATE_USER_REQUESTS_DAY:'20',TEACHMATE_GLOBAL_REQUESTS_DAY:'40',OPENAI_API_KEY:''},stdio:'inherit'});
const done=new Promise(resolve=>child.once('exit',resolve));
function send(route,body,token,extra={}){
 return new Promise((resolve,reject)=>{
  const req=http.request({hostname:'127.0.0.1',port,path:route,method:body===undefined?'GET':'POST',
   headers:body===undefined?{}:{...headers(token,extra),'content-length':Buffer.byteLength(body)},timeout:10000},
  res=>{let data='';res.setEncoding('utf8');res.on('data',chunk=>data+=chunk);res.on('end',()=>resolve({status:res.statusCode,data,headers:res.headers}));});
  req.on('error',reject);req.on('timeout',()=>req.destroy(Error('HTTP timeout')));
  req.end(body);
 });
}
async function main(){
 try{
  let ready=false;
  for(let i=0;i<80;i++){
   try{if((await send('/')).status===200){ready=true;break;}}catch{}
   if(child.exitCode!==null)break;
   await new Promise(r=>setTimeout(r,250));
  }
  assert.ok(ready,'packaged server did not start');
  const lesson='/api/generate-lesson';
  const verify=async(route,body,token,expected,extra)=>{
   const response=await send(route,body,token,extra);
   assert.equal(response.status,expected,route+' response: '+response.data.slice(0,200));
   assert.equal(JSON.parse(response.data).success,false);
  };
  await verify(lesson,'{}',null,401);
  await verify(lesson,'{}',signed(),403,{origin:'https://other.test'});
  for(const route of ['lesson','assessment','reviewer','worksheet','rubric'].map(item=>'/api/generate-'+item)){
   const token=signed('{}',route);
   await verify(route,'{}',token,400);
   await verify(route,'{}',token,401);
  }
  await verify(lesson,'{"tampered":true}',signed(),401);
  const valid=JSON.stringify({gradeLevel:'5',subject:'Math',topic:'Fractions',competency:'Add fractions',format:'DLL'});
  await verify(lesson,valid,signed(valid),503);
  const rubric='/api/generate-rubric';
  await verify(rubric,'{}',null,401);
  const rubricBody=JSON.stringify({gradeLevel:'5',subject:'Math',topic:'Fractions',competency:'Add fractions',task:'Demonstrate fractions',count:2,language:'English'});
  await verify(rubric,rubricBody,signed(rubricBody,rubric),503);
  console.log('Packaged authenticated network gate verified for all five generation routes. No provider calls.');
 }finally{
  child.kill('SIGTERM');
  const stopped=await Promise.race([done.then(()=>true),new Promise(r=>setTimeout(()=>r(false),5000))]);
  if(!stopped){child.kill('SIGKILL');throw Error('Packaged service did not stop');}
 }
}
main().catch(error=>{console.error(error.message);process.exitCode=1;});
