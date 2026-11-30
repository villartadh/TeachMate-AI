const test=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const os=require('node:os');
const path=require('node:path');
const {spawnSync}=require('node:child_process');
const {template,report}=require('./operator-evidence.cjs');
const commit='a'.repeat(40),version='0.1.0-alpha.16';
const fresh=()=>template(version,commit);
test('blank template records eight NOT_RUN observations, never acceptance',()=>{
 const result=report(fresh());
 assert.equal(result.counts.NOT_RUN,8);
 assert.equal(result.manualAcceptance,'NOT_ESTABLISHED');
 assert.equal(result.releaseReady,false);
 assert.equal(result.engineeringGate,'NOT_EVALUATED');
});
test('all positive observations remain unverified and cannot promote',()=>{
 const input=fresh();input.observations.forEach(row=>row.status='OBSERVED_OK');
 const result=report(input);
 assert.equal(result.counts.OBSERVED_OK,8);
 assert.equal(result.kind,'UNVERIFIED_OPERATOR_OBSERVATIONS');
 assert.equal(result.candidateIdentity,'SELF_REPORTED');
 assert.equal(result.manualAcceptance,'NOT_ESTABLISHED');
 assert.equal(result.liveProvider,'NOT_RUN');
 assert.equal(result.releaseReady,false);
});
test('stable digest binds canonical identity and observations',()=>{
 const input=fresh(),first=report(input);
 assert.match(first.observationSha256,/^[a-f0-9]{64}$/);
 assert.deepEqual(report(JSON.parse(JSON.stringify(input))),first);
 input.observations[0].status='ISSUE_OBSERVED';
 assert.notEqual(report(input).observationSha256,first.observationSha256);
 assert.equal(report(input).counts.ISSUE_OBSERVED,1);
 input.observations[1].status='BLOCKED';
 assert.equal(report(input).counts.BLOCKED,1);
 assert.notEqual(report({...input,sourceCommit:'b'.repeat(40)}).observationSha256,report(input).observationSha256);
});
test('reject unknown fields, reordered or missing checks, duplicates and forged states',()=>{
 for(const mutate of [x=>x.notes='private',x=>x.manualAcceptance='PASS',x=>x.dataScope='REAL',x=>x.schemaVersion=2,x=>x.observations.pop(),x=>x.observations.reverse(),x=>x.observations[1]=x.observations[0],x=>x.observations[0].status='PASS',x=>x.observations[0].notes='private',x=>x.sourceCommit='HEAD',x=>x.version='latest']){
  const input=fresh();mutate(input);assert.throws(()=>report(input),/Invalid observation input/);
 }
});
test('CLI produces machine-readable data and refuses malformed or oversized input without echo',()=>{
 const dir=fs.mkdtempSync(path.join(os.tmpdir(),'teachmate-operator-'));
 const script=path.join(__dirname,'operator-evidence.cjs');
 const cli=(...args)=>spawnSync(process.execPath,[script,...args],{encoding:'utf8'});
 try{
  const created=cli('template',version,commit);assert.equal(created.status,0);
  const file=path.join(dir,'input.json');fs.writeFileSync(file,created.stdout);
  const result=cli('report',file);assert.equal(result.status,0);assert.deepEqual(JSON.parse(result.stdout),report(fresh()));
  for(const contents of ['PRIVATE_MARKER',JSON.stringify({...fresh(),notes:'PRIVATE_MARKER'}),'x'.repeat(16385)]){
   fs.writeFileSync(file,contents);const rejected=cli('report',file);assert.equal(rejected.status,1);assert.equal(rejected.stdout,'');assert.doesNotMatch(rejected.stderr,/PRIVATE_MARKER/);
  }
  assert.equal(cli('report',dir).status,1);
  assert.equal(cli('template','latest',commit).status,1);
 }finally{fs.rmSync(dir,{recursive:true,force:true});}
});
