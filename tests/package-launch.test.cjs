const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { createHash }=require('node:crypto');
const { spawnSync } = require('node:child_process');

function fixture(t, edits={}) {
  const root=fs.mkdtempSync(path.join(os.tmpdir(),'teachmate-launch-'));
  t.after(()=>fs.rmSync(root,{recursive:true,force:true}));
  const launch=['start.cjs','verify.cjs','START-TEACHMATE.cmd','VERIFY-TEACHMATE.cmd','start-teachmate.sh','START-HERE.txt'];
  for(const name of launch)fs.copyFileSync(path.join(__dirname,'../scripts/release',name),path.join(root,name));
  const files=['package.json','.next/BUILD_ID','node_modules/next/package.json','.next/static/chunks/app.js','public/logo.svg'];
  for(const name of files){const file=path.join(root,name);fs.mkdirSync(path.dirname(file),{recursive:true});fs.writeFileSync(file,name.endsWith('package.json')?'{}':'fixture');}
  fs.writeFileSync(path.join(root,'server.js'),"console.log(JSON.stringify({host:process.env.HOSTNAME,port:process.env.PORT,cwd:process.cwd(),networkMode:process.env.TEACHMATE_NETWORK_MODE}));");
  const manifest={schemaVersion:1,sourceCommit:'a'.repeat(40),sourceDirty:false,version:'0.1.0-alpha.11',minimumNodeMajor:22,
    platform:process.platform,architecture:process.arch,nodeVersion:process.version,files:{}};
  for(const name of [...launch,...files,'server.js']){
    const buffer=fs.readFileSync(path.join(root,name));
    manifest.files[name]={size:buffer.length,sha256:createHash('sha256').update(buffer).digest('hex')};
  }
  Object.assign(manifest,edits);
  const save=()=>fs.writeFileSync(path.join(root,'package-manifest.json'),JSON.stringify(manifest));
  save();
  return {root,manifest,save,run(env={},args=[]) {
    return spawnSync(process.execPath,[path.join(root,'start.cjs'),...args],{
      cwd:os.tmpdir(),encoding:'utf8',env:{...process.env,HOSTNAME:'0.0.0.0',
        OPENAI_API_KEY:'test-secret-not-to-print',TEACHMATE_PORT:'3100',TEACHMATE_NETWORK_MODE:'1',...env}
    });
  }};
}
function denied(result){
 assert.equal(result.status,1,result.stdout+result.stderr);
 assert.match(result.stderr,/Package integrity check failed/);
 assert.doesNotMatch(result.stdout+result.stderr,/test-secret-not-to-print|Open http|Integrity check PASS/);
}

test('portable launcher verifies manifest, uses extracted directory and forces loopback',t=>{
  const {root,run}=fixture(t);
  const result=run({TEACHMATE_PORT:'4812'});
  assert.equal(result.status,0,result.stderr);
  assert.match(result.stdout,/Integrity check PASS: 12 files/);
  const server=JSON.parse(result.stdout.trim().split(/\r?\n/).at(-1));
  assert.equal(server.host,'127.0.0.1');
  assert.equal(server.port,'4812');
  assert.equal(fs.realpathSync(server.cwd),fs.realpathSync(root));
  assert.equal(server.networkMode,'1');
  assert.doesNotMatch(result.stdout+result.stderr,/test-secret-not-to-print/);
});
test('offline verification does not load settings or run server',t=>{
  const {root,run}=fixture(t);
  fs.writeFileSync(path.join(root,'.env.local'),'OPENAI_API_KEY=test-secret-not-to-print\n');
  const result=run({TEACHMATE_PORT:'invalid'},['--verify']);
  assert.equal(result.status,0,result.stderr);
  assert.match(result.stdout,/Integrity check PASS/);
  assert.doesNotMatch(result.stdout+result.stderr,/test-secret-not-to-print|Open http|networkMode/);
});
test('portable launcher rejects wrong target before running server',t=>{
  const {run}=fixture(t,{platform:process.platform==='win32'?'linux':'win32'});
  const result=run();
  assert.equal(result.status,1);
  assert.match(result.stderr,/matching operating system/);
  assert.doesNotMatch(result.stdout,/Open http/);
});
test('portable launcher rejects invalid port before starting',t=>{
  const {run}=fixture(t);
  for(const port of ['0','65536','abc','80.1']){
    const result=run({TEACHMATE_PORT:port});
    assert.equal(result.status,1);
    assert.match(result.stderr,/valid TCP port/);
  }
});
test('normal startup and offline verification reject modified or missing runtime files',t=>{
 const {root,run}=fixture(t);
 const file=path.join(root,'server.js'),contents=fs.readFileSync(file);
 const altered=Buffer.from(contents);altered[0]^=1;
 fs.writeFileSync(file,altered);denied(run());denied(run({},['--verify']));
 fs.writeFileSync(file,contents);
 fs.unlinkSync(path.join(root,'.next','BUILD_ID'));denied(run());
});
test('rejects incomplete, malformed and unsafe inventory before server start',t=>{
 const {manifest,save,run}=fixture(t);
 const original=structuredClone(manifest.files);
 for(const name of ['../outside','C:/outside','server.JS','node_modules/CON.txt','public/space.','public/.env.local']){
  manifest.files={...original,[name]:original['server.js']};save();denied(run());
 }
 manifest.files={...original};delete manifest.files['server.js'];save();denied(run());
 manifest.files={...original,'server.js':{...original['server.js'],sha256:'invalid'}};save();denied(run());
});
test('invalid or missing verifier and manifest return safe recovery diagnostics',t=>{
 const {root,run,save}=fixture(t);
 fs.writeFileSync(path.join(root,'package-manifest.json'),'{');denied(run());
 save();fs.unlinkSync(path.join(root,'verify.cjs'));denied(run());
});
test('rejects runtime links even when pointed to bytes matching the manifest',t=>{
 const {root,run}=fixture(t);
 const located=path.join(root,'public','logo.svg'),target=path.join(root,'copy.svg');
 fs.copyFileSync(located,target);fs.unlinkSync(located);
 try{fs.symlinkSync(target,located,'file')}catch{t.skip('Symlink creation unavailable');return}
 denied(run());
});
