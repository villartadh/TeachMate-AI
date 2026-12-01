const fs=require('node:fs');
const path=require('node:path');
const crypto=require('node:crypto');
const {runStep}=require('./core.cjs');
const {finalizeSession}=require('./session.cjs');
const {steps}=require('./adapters/next.cjs');
const {writeProgress}=require('./progress.cjs');
const root=path.resolve(__dirname,'..');
function runGate({root,mode,runner=runStep,finalizer=finalizeSession,observer=writeProgress,log=console.log}){
 const id=crypto.randomUUID(),evidenceRoot=path.join(root,'docs','evidence');
 const session={schemaVersion:1,sessionId:id,project:'TeachMate AI',version:fs.readFileSync(path.join(root,'VERSION'),'utf8').trim(),mode,createdAt:new Date().toISOString()};
 const list=steps(mode),states=list.map(({name})=>({name,status:'PENDING'}));
 let progressAvailable=true;
 function publish(archiveStatus='PENDING'){
  if(!progressAvailable)return;
  try{observer(evidenceRoot,session,states,archiveStatus);}
  catch{progressAvailable=false;log('Diagnostic progress unavailable; gate and final evidence continue.');}
 }
 publish();
 log('Session: '+id);
 if(progressAvailable)log('Open local diagnostic progress: '+path.join(evidenceRoot,id,'progress.html'));
 const results=list.map((step,index)=>{
  states[index].status='RUNNING';publish();
  const result=runner(root,step);
  states[index].status=result.status;publish();
  log(result.name+': '+result.status);
  return result;
 });
 publish('RUNNING');
 const manifest={...session,results,manualAcceptance:'NOT_RUN',liveProvider:'NOT_RUN'};
 let outcome;
 try{outcome=finalizer(evidenceRoot,manifest);}
 catch{publish('FAIL');throw Error('Final evidence could not be written');}
 publish(outcome.archiveStatus);
 log('Support ZIP: '+outcome.archiveStatus);
 return outcome;
}
module.exports={runGate};
if(require.main===module){
 const mode=process.argv[2]||'targeted';
 if(!['targeted','full'].includes(mode)){console.error('Usage: node ldc/gate.cjs targeted|full');process.exitCode=2;}
 else {try{process.exitCode=runGate({root,mode}).exitCode;}catch{console.error('Gate blocked: final evidence or gate execution failed');process.exitCode=1;}}
}
