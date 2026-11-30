// Relocation/rollback rehearsal using two independent extractions of the same
// candidate and a real persistent Chromium profile. No API calls or live data.
const assert=require('node:assert/strict');
const fs=require('node:fs');
const os=require('node:os');
const path=require('node:path');
const net=require('node:net');
const {spawn,spawnSync}=require('node:child_process');
const {chromium}=require('playwright');
const [initial,alternate]=process.argv.slice(2).map(p=>path.resolve(p));
assert.ok(initial&&alternate&&initial!==alternate,'Two separate extracted candidate folders required');
assert.notEqual(fs.realpathSync(initial),fs.realpathSync(alternate));
const port=3102,base='http://127.0.0.1:'+port;
const env={...process.env,OPENAI_API_KEY:'',TEACHMATE_NETWORK_MODE:'0',TEACHMATE_PORT:String(port),NODE_PATH:'',NEXT_TELEMETRY_DISABLED:'1'};
const options={headless:true,acceptDownloads:true,...(process.env.TEACHMATE_TEST_BROWSER_EXECUTABLE?{executablePath:process.env.TEACHMATE_TEST_BROWSER_EXECUTABLE}:{})};
const fixture={schemaVersion:1,lessons:[{
 id:'recovery-fixture-001',createdAt:'2026-01-01T00:00:00.000Z',updatedAt:'2026-01-01T00:00:00.000Z',
 gradeLevel:'5',subject:'English',topic:'Recovery rehearsal lesson',format:'DLL',
 plan:{learningCompetency:'Identify nouns',learnerContext:'Synthetic test',preLesson:'Review',learningExperience:'Practice',
 guidedPractice:'Examples',independentPractice:'Activity',assessment:'Quiz',assignment:'Homework',remediation:'Review',
 enrichment:'Extension',objectives:['Identify nouns'],materials:['Paper']}
}]};
const temp=fs.mkdtempSync(path.join(os.tmpdir(),'teachmate-recovery-'));
let child=null,context=null;
async function provePortFree(){
 const probe=net.createServer();
 await new Promise((resolve,reject)=>{probe.once('error',reject);probe.listen(port,'127.0.0.1',()=>probe.close(resolve));});
}
async function start(root){
 assert.ok(!fs.existsSync(path.join(root,'.env.local')),'Use only clean isolated test extractions');
 await provePortFree();
 let output='';
 child=spawn(process.execPath,[path.join(root,'start.cjs')],{cwd:temp,env,stdio:['ignore','pipe','pipe']});
 for(const stream of [child.stdout,child.stderr])stream.on('data',b=>{if(output.length<4000)output+=b.toString()});
 for(let i=0;i<80;i++){
  if(child.exitCode!==null||child.signalCode!==null)throw Error('Candidate failed to start: '+output.slice(0,1000));
  try{if((await fetch(base+'/lesson-library',{signal:AbortSignal.timeout(1000)})).status===200){assert.match(output,/Integrity check PASS/);return;}}catch(error){if(error.code==='ERR_ASSERTION')throw error;}
  await new Promise(r=>setTimeout(r,250));
 }
 throw Error('Candidate did not start within deadline');
}
async function stop(){
 if(context){await context.close();context=null;}
 if(child){
  const processChild=child;child=null;
  if(processChild.exitCode===null&&processChild.signalCode===null){
   const exited=new Promise(resolve=>processChild.once('exit',resolve));
   processChild.kill('SIGTERM');
   let timer;
   const stopped=await Promise.race([exited.then(()=>true),new Promise(r=>{timer=setTimeout(()=>r(false),5000)})]);clearTimeout(timer);
   if(!stopped){processChild.kill('SIGKILL');await exited;throw Error('Server did not stop normally');}
  }
  await provePortFree();
 }
}
async function openProfile(name){
 context=await chromium.launchPersistentContext(path.join(temp,name),options);
 const page=context.pages()[0]||await context.newPage();
 await page.goto(base+'/lesson-library');
 await page.getByRole('heading',{name:'Lesson Library'}).waitFor();
 return page;
}
async function load(page,count){
 await page.getByRole('button',{name:/Load saved lessons|Refresh lessons/}).click();
 if(count===0)await page.getByText('No matching lessons.').waitFor();
 else await page.locator('article').nth(count-1).waitFor();
 assert.equal(await page.locator('article').count(),count);
}
async function importBackup(page,backup,message){
 page.once('dialog',dialog=>dialog.accept());
 await page.getByLabel('Import backup').setInputFiles({name:'fixture.json',mimeType:'application/json',buffer:Buffer.isBuffer(backup)?backup:Buffer.from(JSON.stringify(backup))});
 await page.getByRole('alert').filter({hasText:message}).waitFor();
}
async function exportBackup(page){
 const pending=page.waitForEvent('download');
 await page.getByRole('button',{name:'Download backup'}).click();
 return fs.readFileSync(await (await pending).path());
}
function offlineReject(root){
 for(const args of [['--verify'],[]]){
  const result=spawnSync(process.execPath,[path.join(root,'start.cjs'),...args],{cwd:temp,env,encoding:'utf8',timeout:15000});
  assert.equal(result.status,1);
  assert.match(result.stderr,/Package integrity check failed/);
  assert.doesNotMatch(result.stdout,/Open http|Integrity check PASS/);
 }
}
(async()=>{
 try{
  await start(initial);
  let page=await openProfile('primary-profile');await load(page,0);
  await importBackup(page,fixture,'1 lesson(s) imported');
  assert.equal(await page.locator('article').count(),1);
  const baseline=await exportBackup(page);
  assert.deepEqual(JSON.parse(baseline),fixture);
  await stop();
  await start(alternate);
  page=await openProfile('primary-profile');await load(page,1);
  assert.deepEqual(JSON.parse(await exportBackup(page)),fixture);
  await page.getByRole('button',{name:'Duplicate',exact:true}).click();await page.locator('article').nth(1).waitFor();
  const latest=await exportBackup(page);const latestData=JSON.parse(latest);
  assert.equal(latestData.lessons.length,2);
  assert.equal(latestData.lessons[0].id,fixture.lessons[0].id);
  await stop();
  const asset=path.join(alternate,'public','globe.svg'),original=fs.readFileSync(asset),changed=Buffer.from(original);changed[0]^=1;
  try{fs.writeFileSync(asset,changed);offlineReject(alternate);await provePortFree();}
  finally{fs.writeFileSync(asset,original);}
  await start(initial);
  page=await openProfile('primary-profile');await load(page,2);
  assert.deepEqual(JSON.parse(await exportBackup(page)),latestData);
  // Re-import an older backup with conflicting ID/content; existing entries stay unchanged.
  const conflict=structuredClone(fixture);conflict.lessons[0].topic='Conflicting older revision';
  await importBackup(page,conflict,'0 lesson(s) imported');
  assert.deepEqual(JSON.parse(await exportBackup(page)),latestData);
  await context.close();context=null;
  // A fresh browser profile simulates replacement computer/profile recovery.
  page=await openProfile('fresh-profile');await load(page,0);
  await importBackup(page,latest,'2 lesson(s) imported');await load(page,2);
  await importBackup(page,latest,'0 lesson(s) imported');
  await importBackup(page,{schemaVersion:1,lessons:[latestData.lessons[0],latestData.lessons[0]]},'Unable to import backup');
  assert.deepEqual(JSON.parse(await exportBackup(page)),latestData);
  await stop();
  console.log('PASS independent package relocation, browser-profile persistence, corruption refusal, rollback, fresh-profile backup recovery, duplicate/conflict preservation');
 }finally{try{await stop()}finally{fs.rmSync(temp,{recursive:true,force:true})}}
})().catch(error=>{console.error(error.message);process.exitCode=1;});
