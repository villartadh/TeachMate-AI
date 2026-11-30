const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { spawnSync } = require('node:child_process');

function fixture(t, edits={}) {
  const root=fs.mkdtempSync(path.join(os.tmpdir(),'teachmate-launch-'));
  t.after(()=>fs.rmSync(root,{recursive:true,force:true}));
  fs.copyFileSync(path.join(__dirname,'../scripts/release/start.cjs'),path.join(root,'start.cjs'));
  fs.writeFileSync(path.join(root,'package-manifest.json'),JSON.stringify({
    minimumNodeMajor:22,platform:process.platform,architecture:process.arch,...edits
  }));
  fs.writeFileSync(path.join(root,'server.js'),"console.log(JSON.stringify({host:process.env.HOSTNAME,port:process.env.PORT,cwd:process.cwd(),networkMode:process.env.TEACHMATE_NETWORK_MODE}));");
  return {root, run(env={}) {
    return spawnSync(process.execPath,[path.join(root,'start.cjs')],{
      cwd:os.tmpdir(),encoding:'utf8',env:{...process.env,HOSTNAME:'0.0.0.0',
        OPENAI_API_KEY:'test-secret-not-to-print',TEACHMATE_PORT:'3100',TEACHMATE_NETWORK_MODE:'1',...env}
    });
  }};
}

test('portable launcher uses its extracted directory and forces loopback',t=>{
  const {root,run}=fixture(t);
  const result=run({TEACHMATE_PORT:'4812'});
  assert.equal(result.status,0,result.stderr);
  const server=JSON.parse(result.stdout.trim().split(/\r?\n/).at(-1));
  assert.equal(server.host,'127.0.0.1');
  assert.equal(server.port,'4812');
  assert.equal(fs.realpathSync(server.cwd),fs.realpathSync(root));
  assert.equal(server.networkMode,'1');
  assert.doesNotMatch(result.stdout+result.stderr,/test-secret-not-to-print/);
});
test('portable launcher rejects wrong target before running server',t=>{
  const {run}=fixture(t,{platform:'not-this-platform'});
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
