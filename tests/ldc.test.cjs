const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const os=require('node:os');
const path=require('node:path');
const crypto=require('node:crypto');
const {runStep,writeEvidence}=require('../ldc/core.cjs');
const {steps}=require('../ldc/adapters/next.cjs');
const step={name:'test',args:[]};
test('exit zero passes',()=>assert.equal(runStep('.',step,()=>({status:0})).status,'PASS'));
test('nonzero exit fails',()=>assert.equal(runStep('.',step,()=>({status:1})).status,'FAIL'));
test('missing dependency blocks without spawning',()=>assert.equal(runStep('.',{...step,required:'nonexistent-test-file'},()=>assert.fail()).status,'BLOCKED'));
test('spawn errors and signals block',()=>{for(const r of [{error:Error('secret')},{signal:'SIGTERM'}])assert.equal(runStep('.',step,()=>r).status,'BLOCKED')});
test('provider keys cleared and output omitted',()=>{const r=runStep('.',step,(_c,_a,o)=>{assert.equal(o.env.OPENAI_API_KEY,'');assert.equal(o.env.OPENAI_ADMIN_KEY,'');return {status:1,stderr:'secret-test-value'}});assert.doesNotMatch(JSON.stringify(r),/secret-test-value/)});
test('manifest checksum matches and cannot overwrite',()=>{const dir=fs.mkdtempSync(path.join(os.tmpdir(),'ldc-'));try{writeEvidence(dir,{test:true});const data=fs.readFileSync(path.join(dir,'manifest.json'));assert.equal(fs.readFileSync(path.join(dir,'manifest.sha256'),'utf8').split(' ')[0],crypto.createHash('sha256').update(data).digest('hex'));assert.throws(()=>writeEvidence(dir,{test:false}),{code:'EEXIST'})}finally{fs.rmSync(dir,{recursive:true,force:true})}});
test('full gate includes targeted tests and build checks',()=>{assert.equal(steps('targeted').length,2);assert.equal(steps('full').length,5)});
const {readSession,archiveSession}=require('../ldc/archive.cjs');
function fixture(fn){const root=fs.mkdtempSync(path.join(os.tmpdir(),'ldc-archive-'));const id=crypto.randomUUID();const dir=path.join(root,id);const manifest={schemaVersion:1,sessionId:id,project:'TeachMate AI',version:'0.1.0-alpha.6',mode:'targeted',createdAt:new Date().toISOString(),results:[{name:'api-regression',status:'PASS',exitCode:0,durationMs:1,stderr:'secret'}],extra:'secret'};try{writeEvidence(dir,manifest);fn(root,id,dir)}finally{fs.rmSync(root,{recursive:true,force:true})}}
test('support archive allowlists fields and excludes arbitrary files',()=>fixture((root,id,dir)=>{fs.writeFileSync(path.join(dir,'.env'),'secret');const dest=path.join(root,'support.json');archiveSession(root,id,dest);const raw=fs.readFileSync(dest,'utf8');assert.doesNotMatch(raw,/secret/);const a=JSON.parse(raw);assert.equal(a.manifestSha256,crypto.createHash('sha256').update(JSON.stringify(a.manifest,null,2)+'\n').digest('hex'));assert.throws(()=>archiveSession(root,id,dest),{code:'EEXIST'})}));
test('archive rejects traversal and tampered evidence',()=>fixture((root,id,dir)=>{assert.throws(()=>readSession(root,'../secret'));fs.appendFileSync(path.join(dir,'manifest.json'),' ');assert.throws(()=>readSession(root,id),/checksum/)}));
test('archive rejects mismatched session identity even with valid checksum',()=>fixture((root,id,dir)=>{const m=JSON.parse(fs.readFileSync(path.join(dir,'manifest.json')));m.sessionId=crypto.randomUUID();fs.rmSync(dir,{recursive:true});writeEvidence(dir,m);assert.throws(()=>readSession(root,id),/Invalid manifest/)}));
const {summarize,render}=require('../ldc/monitor.cjs');
const gateFixture=()=>({mode:'targeted',version:'0.1.0-alpha.7',results:['api-regression','ldc-regression'].map(name=>({name,status:'PASS',exitCode:0}))});
test('monitor reports pass without claiming release readiness',()=>{const s=summarize(gateFixture());assert.equal(s.status,'PASS');assert.equal(s.releaseReady,false);assert.match(render(s),/NOT ESTABLISHED/)});
test('monitor rejects incomplete and duplicate results',()=>{const m=gateFixture();m.results.pop();assert.throws(()=>summarize(m));m.results.push(m.results[0]);assert.throws(()=>summarize(m))});
test('monitor rejects inconsistent exit code',()=>{const m=gateFixture();m.results[0].exitCode=1;assert.throws(()=>summarize(m))});
test('monitor distinguishes blocked and failed gates',()=>{const m=gateFixture();Object.assign(m.results[0],{status:'BLOCKED',exitCode:null});assert.equal(summarize(m).status,'BLOCKED');Object.assign(m.results[1],{status:'FAIL',exitCode:1});assert.equal(summarize(m).status,'FAIL')});
const {eventsFor,serializeEvents}=require('../ldc/events.cjs');
const eventFixture=()=>({...gateFixture(),sessionId:crypto.randomUUID(),results:gateFixture().results.map(r=>({...r,durationMs:2,stderr:'secret-marker'})),extra:'secret-marker'});
test('structured events are ordered and omit raw metadata',()=>{const m=eventFixture();const e=eventsFor(m);assert.deepEqual(e.map(x=>x.sequence),[0,1,2,3]);assert.deepEqual(e.map(x=>x.type),['gate.started','step.finished','step.finished','gate.finished']);assert.doesNotMatch(serializeEvents(m),/secret-marker/);assert.equal(e[3].status,'PASS')});
test('structured events preserve blocked and failed outcomes',()=>{const m=eventFixture();m.results[0].status='BLOCKED';m.results[0].exitCode=null;assert.equal(eventsFor(m).at(-1).status,'BLOCKED');m.results[1].status='FAIL';m.results[1].exitCode=1;assert.equal(eventsFor(m).at(-1).status,'FAIL')});
test('structured events reject malformed duration and identity',()=>{const m=eventFixture();m.results[0].durationMs=-1;assert.throws(()=>eventsFor(m));m.results[0].durationMs=1;m.sessionId='secret-marker';assert.throws(()=>eventsFor(m))});
const {exportZip,crc32}=require('../ldc/support-zip.cjs');
function zipFixture(fn){const root=fs.mkdtempSync(path.join(os.tmpdir(),'ldc-zip-'));const id=crypto.randomUUID(),dir=path.join(root,id),dest=path.join(root,'support.zip');try{writeEvidence(dir,{...eventFixture(),sessionId:id,schemaVersion:1,project:'TeachMate AI',createdAt:new Date().toISOString()});fs.writeFileSync(path.join(dir,'.env'),'secret-marker');fn(root,id,dir,dest)}finally{fs.rmSync(root,{recursive:true,force:true})}}
test('ZIP CRC32 matches standard vector',()=>assert.equal(crc32(Buffer.from('123456789')),0xcbf43926));
test('native ZIP contains only approved entries with correct CRC and checksum',()=>zipFixture((root,id,dir,dest)=>{exportZip(root,id,dest);const b=fs.readFileSync(dest);let p=0;const entries={};while(b.readUInt32LE(p)===0x04034b50){const size=b.readUInt32LE(p+18),n=b.readUInt16LE(p+26),name=b.subarray(p+30,p+30+n).toString(),data=b.subarray(p+30+n,p+30+n+size);assert.equal(crc32(data),b.readUInt32LE(p+14));entries[name]=data;p+=30+n+size;}assert.deepEqual(Object.keys(entries),['events.jsonl','events.sha256']);assert.doesNotMatch(entries['events.jsonl'].toString(),/secret-marker/);assert.equal(entries['events.sha256'].toString(),crypto.createHash('sha256').update(entries['events.jsonl']).digest('hex')+'  events.jsonl\n');assert.equal(b.readUInt32LE(p),0x02014b50);assert.equal(b.readUInt32LE(b.length-22),0x06054b50)}));
test('native ZIP rejects overwrite and tampering',()=>zipFixture((root,id,dir,dest)=>{exportZip(root,id,dest);const original=fs.readFileSync(dest);assert.throws(()=>exportZip(root,id,dest),{code:'EEXIST'});assert.deepEqual(fs.readFileSync(dest),original);fs.appendFileSync(path.join(dir,'manifest.json'),' ');assert.throws(()=>exportZip(root,id,dest+'2'));assert.throws(()=>exportZip(root,'../secret',dest+'2'));assert.equal(fs.existsSync(dest+'2'),false)}));
const {finalizeSession}=require('../ldc/session.cjs');
function sessionFixture(fn){const root=fs.mkdtempSync(path.join(os.tmpdir(),'ldc-finalize-'));const m={...eventFixture(),schemaVersion:1,project:'TeachMate AI',createdAt:new Date().toISOString()};try{fn(root,m)}finally{fs.rmSync(root,{recursive:true,force:true})}}
test('session finalization automatically archives passing gate',()=>sessionFixture((root,m)=>{assert.deepEqual(finalizeSession(root,m),{archiveStatus:'PASS',exitCode:0});assert.ok(fs.existsSync(path.join(root,m.sessionId,'support.zip')));assert.throws(()=>finalizeSession(root,m),{code:'EEXIST'})}));
test('blocked gate still exports evidence and remains nonzero',()=>sessionFixture((root,m)=>{Object.assign(m.results[0],{status:'BLOCKED',exitCode:null});assert.deepEqual(finalizeSession(root,m),{archiveStatus:'PASS',exitCode:1});assert.ok(fs.existsSync(path.join(root,m.sessionId,'support.zip')))}));
test('archive failure preserves manifest and prevents success',()=>sessionFixture((root,m)=>{assert.deepEqual(finalizeSession(root,m,()=>{throw Error('private-token')}),{archiveStatus:'FAIL',exitCode:1});assert.equal(readSession(root,m.sessionId).sessionId,m.sessionId)}));
test('invalid session path rejected before evidence write',()=>sessionFixture((root,m)=>{m.sessionId='../unsafe';assert.throws(()=>finalizeSession(root,m));assert.deepEqual(fs.readdirSync(root),[])}));

test('LDC targeted and full gates include each application and LDC regression suite exactly once',()=>{
 const root=path.resolve(__dirname,'..');
 const expected=['tests','ldc'].flatMap(directory=>fs.readdirSync(path.join(root,directory),{withFileTypes:true}).filter(entry=>entry.isFile()&&entry.name.endsWith('.test.cjs')).map(entry=>directory+'/'+entry.name)).sort();
 for(const mode of ['targeted','full']){
  const actual=steps(mode).filter(step=>step.name.endsWith('-regression')).flatMap(step=>step.args.slice(1)).sort();
  assert.deepEqual(actual,expected);
 }
});
