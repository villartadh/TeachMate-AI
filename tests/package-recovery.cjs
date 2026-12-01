// Relocation/rollback rehearsal using two independent extracted packages and a
// real persistent Chromium profile. Cross-version mode demands two distinct
// exact-source versions. No API calls or live data.
const assert=require('node:assert/strict');
const fs=require('node:fs');
const os=require('node:os');
const path=require('node:path');
const net=require('node:net');
const {spawn,spawnSync}=require('node:child_process');
const {chromium}=require('playwright');
const [first,second,mode,previousCommit,previousVersion,candidateCommit,candidateVersion,...extra]=process.argv.slice(2);
assert.ok(first&&second&&!extra.length,'Two separate extracted candidate folders required');
const initial=path.resolve(first),alternate=path.resolve(second);
assert.notEqual(fs.realpathSync(initial),fs.realpathSync(alternate));
const crossVersion=mode==='--cross-version';
assert.ok(crossVersion||mode===undefined,'Unknown recovery mode');
function identity(root){
 return JSON.parse(fs.readFileSync(path.join(root,'package-manifest.json'),'utf8'));
}
const oldIdentity=identity(initial),newIdentity=identity(alternate);
if(crossVersion){
 for(const [actual,commit,version] of [[oldIdentity,previousCommit,previousVersion],[newIdentity,candidateCommit,candidateVersion]]){
  assert.match(commit||'',/^[0-9a-f]{40}$/);
  assert.ok(version);
  assert.equal(actual.sourceCommit,commit,'Exact expected source commit');
  assert.equal(actual.version,version,'Exact expected release version');
  assert.equal(actual.sourceDirty,false,'Cross-version packages must be from clean source');
 }
 assert.notEqual(oldIdentity.sourceCommit,newIdentity.sourceCommit,'Distinct source commits required');
 assert.notEqual(oldIdentity.version,newIdentity.version,'Distinct release versions required');
 console.log('Cross-version rehearsal: '+oldIdentity.version+' '+oldIdentity.sourceCommit+' -> '+newIdentity.version+' '+newIdentity.sourceCommit);
}else{
 assert.equal(oldIdentity.sourceCommit,newIdentity.sourceCommit,'Same-candidate rehearsal requires matching source');
 assert.equal(oldIdentity.version,newIdentity.version,'Same-candidate rehearsal requires matching version');
}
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
async function importBackup(page,backup,message,{dialogExpected=true,accept=true,prompt}={}){
 let seen=0,dialogText='';
 const handler=async dialog=>{seen++;dialogText=dialog.message();if(accept)await dialog.accept();else await dialog.dismiss();};
 page.on('dialog',handler);
 try{
  // Scope the app alert to main; Next's permanent route announcer is also an alert.
  const appAlert=page.locator('main').getByRole('alert');
  await page.getByRole('button',{name:/Load saved lessons|Refresh lessons/}).click();
  await appAlert.waitFor({state:'detached'});
  await page.getByLabel('Import backup').setInputFiles({name:'fixture.json',mimeType:'application/json',buffer:Buffer.isBuffer(backup)?backup:Buffer.from(JSON.stringify(backup))});
  await appAlert.filter({hasText:message}).waitFor();
  assert.equal(seen,dialogExpected?1:0,'Expected import confirmation behavior');
  if(prompt)assert.match(dialogText,prompt);
 }finally{page.off('dialog',handler);}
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
  const baselineStorage=await page.evaluate(()=>localStorage.getItem('teachmate.lessons.v1'));
  await stop();
  await start(alternate);
  page=await openProfile('primary-profile');await load(page,1);
  assert.deepEqual(JSON.parse(await exportBackup(page)),fixture);
  assert.equal(await page.evaluate(()=>localStorage.getItem('teachmate.lessons.v1')),baselineStorage,'Read-only upgrade preserves exact stored bytes');
  if(crossVersion){
   const extra=structuredClone(fixture.lessons[0]);extra.id='preview-cancel-002';extra.topic='Synthetic preview cancellation';
   const mixed={schemaVersion:1,lessons:[fixture.lessons[0],extra]};
   await importBackup(page,mixed,'Import canceled',{accept:false,prompt:/2 lesson\(s\).*1 new; 1 already saved/});
   assert.equal(await page.evaluate(()=>localStorage.getItem('teachmate.lessons.v1')),baselineStorage);
   await importBackup(page,{schemaVersion:2,lessons:[]},'This backup format is newer',{dialogExpected:false});
   assert.equal(await page.evaluate(()=>localStorage.getItem('teachmate.lessons.v1')),baselineStorage);
   await importBackup(page,baseline,'0 lesson(s) imported',{prompt:/1 lesson\(s\).*0 new; 1 already saved/});
   assert.equal(await page.evaluate(()=>localStorage.getItem('teachmate.lessons.v1')),baselineStorage);
   await importBackup(page,mixed,'1 lesson(s) imported',{prompt:/2 lesson\(s\).*1 new; 1 already saved/});
   await load(page,2);
   assert.deepEqual(JSON.parse(await exportBackup(page)),mixed);
   console.log('PASS read-only upgrade, alpha.11 backup preview/cancel, newer-schema refusal, duplicate-ID non-overwrite and confirmed import');
  }else{
   await page.getByRole('button',{name:'Duplicate',exact:true}).click();await page.locator('article').nth(1).waitFor();
  }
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
  await importBackup(page,{schemaVersion:1,lessons:[latestData.lessons[0],latestData.lessons[0]]},'Unable to import backup',{dialogExpected:crossVersion});
  assert.deepEqual(JSON.parse(await exportBackup(page)),latestData);
  await stop();
  if(crossVersion){
   // An original baseline backup must also restore into a brand-new candidate
   // browser profile. Then revisit the shared profile to prove re-upgrade.
   await start(alternate);
   page=await openProfile('new-version-fresh');await load(page,0);
   await importBackup(page,baseline,'1 lesson(s) imported',{prompt:/1 lesson\(s\).*1 new; 0 already saved/});
   assert.deepEqual(JSON.parse(await exportBackup(page)),fixture);
   await context.close();context=null;
   page=await openProfile('primary-profile');await load(page,2);
   assert.deepEqual(JSON.parse(await exportBackup(page)),latestData);
   await stop();
   console.log('PASS distinct-version upgrade, '+newIdentity.version+' changes preserved by '+oldIdentity.version+' rollback, reverse backup restore, old backup restore in fresh '+newIdentity.version+' profile and re-upgrade');
  }
  console.log('PASS independent package relocation, browser-profile persistence, corruption refusal, rollback, fresh-profile backup recovery, duplicate/conflict preservation');
 }finally{try{await stop()}finally{fs.rmSync(temp,{recursive:true,force:true})}}
})().catch(error=>{console.error(error.message);process.exitCode=1;});
