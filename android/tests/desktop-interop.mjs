import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { mkdtempSync, writeFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { encodeDraftFile, decodeDraftFile } from "../../lib/draft-file.ts";

const classes = process.argv[2];
assert.ok(classes, "Compiled Java class directory required");
const dir = mkdtempSync(join(tmpdir(), "teachmate-interop-"));
const sample = (n) => ({question: `Tanong ${n}: "sample" 🌟\n\t\u0001`, choices:["A","A","", "B\\C"], answer:n%5-1});
const fixtures = [
  ["English", {title:"",items:[{question:"",choices:["","","",""],answer:-1}]}],
  ["Filipino", {title:"Pagsusulit 🌟",items:[sample(0),sample(1),sample(2),sample(3),sample(4)]}],
  ["English", {title:"a".repeat(4000),items:Array.from({length:50},(_,i)=>({...sample(i),question:"ñ".repeat(4000)}))}],
];
try {
  for(const [index,[language,draft]] of fixtures.entries()){
    const web = encodeDraftFile("assessment",language,draft);
    assert.ok(web);
    const file=join(dir,`fixture-${index}.json`);writeFileSync(file,web);
    const out=spawnSync("java",["-cp",classes,"org.teachmate.offline.QuizDraftContract","roundtrip",file],{encoding:"utf8",maxBuffer:16*1024*1024});
    assert.equal(out.status,0,out.stderr);assert.deepEqual(decodeDraftFile(out.stdout,"assessment"),JSON.parse(web));
  }
  const valid=JSON.parse(encodeDraftFile("assessment","English",fixtures[0][1]));
  const invalid=[{...valid,reviewed:true},{...valid,kind:"rubric"},{...valid,schemaVersion:2},
    {...valid,draft:{...valid.draft,items:[]}}, {...valid,draft:{...valid.draft,items:[{...valid.draft.items[0],answer:4}]}}];
  for(const [index,item] of invalid.entries()){
    const raw=JSON.stringify(item);assert.equal(decodeDraftFile(raw,"assessment"),null);
    const file=join(dir,`invalid-${index}.json`);writeFileSync(file,raw);
    const out=spawnSync("java",["-cp",classes,"org.teachmate.offline.QuizDraftContract","reject",file],{encoding:"utf8"});
    assert.equal(out.status,0,out.stderr);
  }
  console.log(`PASS ${fixtures.length} desktop → Android → desktop round trips and ${invalid.length} shared rejection fixtures`);
} finally { rmSync(dir,{recursive:true,force:true}); }
