import assert from "node:assert/strict";
import {mkdtempSync,readFileSync,writeFileSync,rmSync,readdirSync} from "node:fs";
import {tmpdir} from "node:os";
import {join} from "node:path";
import {spawnSync} from "node:child_process";
import {pack,unpack,main} from "../../scripts/transfer-library.mjs";

const dir=mkdtempSync(join(tmpdir(),"tm-library-"));
const classes=process.argv[2];
function java(...args){
 const r=spawnSync("java",["-cp",classes,"org.teachmate.offline.DraftLibraryContract",...args],{maxBuffer:10*1024*1024});
 assert.equal(r.status,0,r.stderr.toString());return r.stdout;
}
try{
 const file=join(dir,"native.tmlib");
 java("fixture",file);
 const native=readFileSync(file),records=unpack(native);
 assert.deepEqual(records.map(x=>x.kind),["lesson","rubric","reviewer","worksheet","assessment"]);
 const outgoing=join(dir,"desktop.tmlib"),extracted=join(dir,"drafts");
 main(["unpack",file,extracted]);
 const files=readdirSync(extracted).sort().map(f=>join(extracted,f));
 assert.equal(files.length,5);
 main(["pack",outgoing,...files]);
 assert.deepEqual(unpack(java("roundtrip",outgoing)),records);
 assert.throws(()=>main(["pack",outgoing,...files]));
 assert.throws(()=>main(["unpack",file,extracted]));
 const bad=Buffer.from(native);bad[30]^=1;assert.throws(()=>unpack(bad));
 assert.throws(()=>unpack(native.subarray(0,-1)));
 assert.throws(()=>pack([Buffer.from('{"schemaVersion":1,"kind":"assessment","language":"English","draft":{"title":"","items":[]},"reviewed":true}')]));
 assert.throws(()=>pack(Array(31).fill(Buffer.from(JSON.stringify(records[0])))));
 console.log("PASS mixed native/Windows five-tool bundle round trip, exclusive output, corruption and capacity refusal");
}finally{rmSync(dir,{recursive:true,force:true});}
