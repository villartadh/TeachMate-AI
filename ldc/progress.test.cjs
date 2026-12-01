const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const os=require('node:os');
const path=require('node:path');
const {snapshot,renderProgress,writeProgress}=require('./progress.cjs');
const {runGate}=require('./gate.cjs');
const session={sessionId:'01234567-0123-4567-89ab-0123456789ab',version:'0.1.0-alpha.16',mode:'targeted'};
const states=(a,b)=>[{name:'api-regression',status:a,secret:'PRIVATE_TOKEN'},{name:'ldc-regression',status:b}];
test('progress is bounded, provisional and sanitized',()=>{
 const s=snapshot(session,states('RUNNING','PENDING'));
 assert.equal(s.status,'IN_PROGRESS');assert.equal(s.releaseReady,false);assert(!JSON.stringify(s).includes('PRIVATE_TOKEN'));
 const html=renderProgress(s);assert.match(html,/http-equiv="refresh" content="1"/);assert.match(html,/not a heartbeat/);assert(!html.includes('PRIVATE_TOKEN'));
 assert.throws(()=>snapshot(session,states('PENDING','PASS')));
 assert.throws(()=>snapshot({...session,sessionId:'../escape'},states('PASS','PASS')));
 assert.throws(()=>snapshot(session,states('PASS','RUNNING'),'PASS'));
});
test('final view includes archive status and stops refreshing',()=>{
 for(const [steps,archive,expected] of [[states('PASS','PASS'),'PASS','PASS'],[states('FAIL','PASS'),'PASS','FAIL'],[states('BLOCKED','PASS'),'PASS','BLOCKED'],[states('PASS','PASS'),'FAIL','FAIL']]){
  const s=snapshot(session,steps,archive);assert.equal(s.status,expected);assert(!renderProgress(s).includes('http-equiv="refresh"'));assert.equal(s.manualAcceptance,'NOT_RUN');
 }
});
test('real file updates atomically, leaves no temporary files and refuses unsafe session path',()=>{
 const dir=fs.mkdtempSync(path.join(os.tmpdir(),'tm-progress-'));
 try{
  writeProgress(dir,session,states('RUNNING','PENDING'));
  writeProgress(dir,session,states('PASS','RUNNING'));
  const child=path.join(dir,session.sessionId);
  assert.deepEqual(fs.readdirSync(child),['progress.html']);assert.match(fs.readFileSync(path.join(child,'progress.html'),'utf8'),/1 of 2 checks completed/);
  if(process.platform!=='win32'){fs.rmSync(child,{recursive:true});fs.symlinkSync(dir,child);assert.throws(()=>writeProgress(dir,session,states('PENDING','PENDING')));}
 }finally{fs.rmSync(dir,{recursive:true,force:true});}
});
test('gate observes real ordered transitions and does not reexecute any step',()=>{
 const root=fs.mkdtempSync(path.join(os.tmpdir(),'tm-gate-'));
 try{
  fs.writeFileSync(path.join(root,'VERSION'),session.version);
  const observed=[],executed=[];
  const result=runGate({root,mode:'targeted',log:()=>{},observer:(_root,s,steps,archive)=>observed.push(snapshot(s,steps,archive)),runner:(_root,step)=>{executed.push(step.name);return{name:step.name,status:'PASS',exitCode:0,durationMs:1};},finalizer:(_root,m)=>{assert.equal(m.results.length,2);return{archiveStatus:'PASS',exitCode:0};}});
  assert.equal(result.exitCode,0);assert.deepEqual(executed,['api-regression','ldc-regression']);
  assert.deepEqual(observed.map(s=>s.results.map(r=>r.status).join('/')+' '+s.archiveStatus),['PENDING/PENDING PENDING','RUNNING/PENDING PENDING','PASS/PENDING PENDING','PASS/RUNNING PENDING','PASS/PASS PENDING','PASS/PASS RUNNING','PASS/PASS PASS']);
 }finally{fs.rmSync(root,{recursive:true,force:true});}
});
test('observer failure cannot falsely pass or abort the underlying gate',()=>{
 const root=fs.mkdtempSync(path.join(os.tmpdir(),'tm-gate-'));
 try{
  fs.writeFileSync(path.join(root,'VERSION'),session.version);let attempts=0,checks=0;
  const result=runGate({root,mode:'targeted',log:()=>{},observer:()=>{attempts++;throw Error('secret');},runner:(_root,step)=>{checks++;return{name:step.name,status:'FAIL',exitCode:1,durationMs:1};},finalizer:()=>({archiveStatus:'PASS',exitCode:1})});
  assert.equal(attempts,1);assert.equal(checks,2);assert.equal(result.exitCode,1);
 }finally{fs.rmSync(root,{recursive:true,force:true});}
});
