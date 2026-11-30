// Offline, source-checkout-only observation recorder. Never grants acceptance.
const fs=require('node:fs');
const {createHash}=require('node:crypto');
const checks=Object.freeze([
 ['package-integrity','Verify the independently obtained ZIP checksum and run offline package verification.'],
 ['windows-launch','On physical Windows, start and stop the trusted package and reopen the local URL.'],
 ['display-readability','Check teacher-facing controls at the actual display scale.'],
 ['manual-lesson','Create and edit synthetic ILAW and DLL lessons without an AI key.'],
 ['manual-toolkit','Create synthetic quiz, worksheet, reviewer and rubric; review answer separation.'],
 ['library-recovery','Use an isolated browser profile to save, export and restore synthetic lessons.'],
 ['native-word','Open synthetic exported documents in native Microsoft Word; inspect layout and page breaks.'],
 ['teacher-review','Review synthetic examples against applicable curriculum and classroom needs.']
].map(Object.freeze));
const statuses=['NOT_RUN','OBSERVED_OK','ISSUE_OBSERVED','BLOCKED'];
const invalid=()=>{throw Error('Invalid observation input. Use the exact template and allowed values; do not include personal data or free text.');};
function exact(value,keys){return value&&typeof value==='object'&&!Array.isArray(value)&&Object.keys(value).sort().join(',')===keys.slice().sort().join(',');}
function identity(version,sourceCommit){
 if(typeof version!=='string'||!/^0\.1\.0-alpha\.[1-9][0-9]{0,5}$/.test(version)||typeof sourceCommit!=='string'||! /^[a-f0-9]{40}$/.test(sourceCommit))invalid();
 return {version,sourceCommit};
}
function template(version,sourceCommit){
 return {schemaVersion:1,...identity(version,sourceCommit),dataScope:'SYNTHETIC_ONLY',observations:checks.map(([id])=>({id,status:'NOT_RUN'}))};
}
function report(input){
 if(!exact(input,['schemaVersion','version','sourceCommit','dataScope','observations'])||input.schemaVersion!==1||input.dataScope!=='SYNTHETIC_ONLY'||!Array.isArray(input.observations)||input.observations.length!==checks.length)invalid();
 const canonical=template(input.version,input.sourceCommit);
 canonical.observations=checks.map(([id],i)=>{
  const row=input.observations[i];
  if(!exact(row,['id','status'])||row.id!==id||!statuses.includes(row.status))invalid();
  return {id,status:row.status};
 });
 const counts=Object.fromEntries(statuses.map(status=>[status,canonical.observations.filter(row=>row.status===status).length]));
 return {schemaVersion:1,kind:'UNVERIFIED_OPERATOR_OBSERVATIONS',candidateIdentity:'SELF_REPORTED',...identity(input.version,input.sourceCommit),dataScope:'SYNTHETIC_ONLY',observationSha256:createHash('sha256').update(JSON.stringify(canonical)).digest('hex'),counts,observations:canonical.observations.map((row,i)=>({...row,instruction:checks[i][1]})),engineeringGate:'NOT_EVALUATED',manualAcceptance:'NOT_ESTABLISHED',liveProvider:'NOT_RUN',releaseReady:false};
}
function readInput(file){
 const info=fs.lstatSync(file);
 if(!info.isFile()||info.isSymbolicLink()||info.size>16384)invalid();
 const bytes=fs.readFileSync(file);
 if(bytes.length>16384)invalid();
 return JSON.parse(bytes.toString('utf8'));
}
function run(args){
 if(args[0]==='template'&&args.length===3)return template(args[1],args[2]);
 if(args[0]==='report'&&args.length===2)return report(readInput(args[1]));
 throw Error('Usage: node ldc/operator-evidence.cjs template VERSION FULL_COMMIT or report INPUT.json');
}
if(require.main===module){
 try{process.stdout.write(JSON.stringify(run(process.argv.slice(2)),null,2)+'\n');}
 catch{process.stderr.write('Observation recorder refused input. Use template VERSION FULL_COMMIT or report INPUT.json with synthetic data only.\n');process.exitCode=1;}
}
module.exports={template,report,run};
