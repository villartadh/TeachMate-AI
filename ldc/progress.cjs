// Local, provisional progress only. Completed manifests and support archives
// remain the authoritative evidence; this view is never the acceptance gate.
const fs=require('node:fs');
const path=require('node:path');
const crypto=require('node:crypto');
const allowed=['api-regression','ldc-regression','typecheck','lint','build'];
const uuid=/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const escape=s=>String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const completed=['PASS','FAIL','BLOCKED'];
function snapshot(session,states,archiveStatus='PENDING',now=new Date()){
 const {sessionId,version,mode}=session;
 if(!uuid.test(sessionId)||!/^0\.1\.0-alpha\.\d+$/.test(version)||!['targeted','full'].includes(mode)||!['PENDING','RUNNING','PASS','FAIL'].includes(archiveStatus))throw Error('Invalid progress identity');
 const expected=allowed.slice(0,mode==='full'?5:2);
 if(states.length!==expected.length||states.some((r,i)=>r.name!==expected[i]||!['PENDING','RUNNING',...completed].includes(r.status)))throw Error('Invalid progress steps');
 let seenPending=false,active=0;
 for(const r of states){
  if(seenPending&&r.status!=='PENDING')throw Error('Invalid progress order');
  if(r.status==='PENDING'||r.status==='RUNNING')seenPending=true;
  if(r.status==='RUNNING')active++;
 }
 if(active>1||(archiveStatus!=='PENDING'&&states.some(r=>!completed.includes(r.status))))throw Error('Invalid archive progress');
 const finished=archiveStatus==='PASS'||archiveStatus==='FAIL';
 const status=finished?(archiveStatus==='FAIL'||states.some(r=>r.status==='FAIL')?'FAIL':states.some(r=>r.status==='BLOCKED')?'BLOCKED':'PASS'):'IN_PROGRESS';
 return {schemaVersion:1,sessionId,version,mode,updatedAt:now.toISOString(),status,archiveStatus,results:states.map(({name,status})=>({name,status})),manualAcceptance:'NOT_RUN',liveProvider:'NOT_RUN',releaseReady:false};
}
function renderProgress(s){
 const active=s.status==='IN_PROGRESS';
 const done=s.results.filter(r=>completed.includes(r.status)).length;
 const rows=s.results.map(r=>'<tr><td>'+escape(r.name)+'</td><td><strong class="'+escape(r.status.toLowerCase())+'">'+escape(r.status)+'</strong></td></tr>').join('');
 return '<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta http-equiv="Content-Security-Policy" content="default-src \'none\'; style-src \'unsafe-inline\'">'+(active?'<meta http-equiv="refresh" content="1">':'')+'<title>TeachMate Diagnostic Progress</title><style>body{font:16px system-ui;color:#172033;background:#f5f7fb;max-width:780px;margin:32px auto;padding:20px}main{background:white;border:1px solid #dce2ed;padding:24px;border-radius:16px}progress{width:100%;height:18px;accent-color:#2563eb}table{width:100%;border-collapse:collapse;margin:16px 0}th,td{text-align:left;padding:10px;border-bottom:1px solid #e2e8f0}.pass{color:#087443}.fail,.blocked{color:#a11b1b}.running{color:#1858b7}small{overflow-wrap:anywhere;color:#475569}</style></head><body><main><h1>TeachMate Diagnostic Progress</h1><p>Version '+escape(s.version)+' · '+escape(s.mode)+' gate</p><h2>'+escape(s.status)+'</h2><progress value="'+done+'" max="'+s.results.length+'"></progress><p>'+done+' of '+s.results.length+' checks completed · Support ZIP: '+escape(s.archiveStatus)+'</p><table><thead><tr><th>Check</th><th>Latest recorded state</th></tr></thead><tbody>'+rows+'</tbody></table><small>Session '+escape(s.sessionId)+'<br>Last update '+escape(s.updatedAt)+'</small><p>'+ (active?'Refreshes every second. If updates stop, the gate may be busy or interrupted; this is not a heartbeat.':'Gate reported its final state. Verify the completed manifest and support ZIP separately.')+'</p><p>Manual acceptance: NOT RUN · Live provider: NOT RUN · Release readiness: NOT ESTABLISHED</p></main></body></html>';
}
function atomicWrite(dir,name,data){
 const destination=path.join(dir,name);
 if(fs.existsSync(destination)&&!fs.lstatSync(destination).isFile())throw Error('Unsafe progress destination');
 const tmp=path.join(dir,'.progress-'+crypto.randomUUID()+'.tmp');
 try{fs.writeFileSync(tmp,data,{flag:'wx',mode:0o600});fs.renameSync(tmp,destination);}
 finally{if(fs.existsSync(tmp))fs.unlinkSync(tmp);}
}
function writeProgress(root,session,states,archiveStatus='PENDING'){
 const s=snapshot(session,states,archiveStatus);
 const dir=path.join(root,s.sessionId);
 fs.mkdirSync(dir,{recursive:true,mode:0o700});
 if(!fs.lstatSync(dir).isDirectory()||fs.lstatSync(dir).isSymbolicLink())throw Error('Unsafe progress directory');
 atomicWrite(dir,'progress.html',renderProgress(s));
 return s;
}
module.exports={snapshot,renderProgress,writeProgress};
