import assert from "node:assert/strict";
import { register } from "node:module";
import { spawnSync } from "node:child_process";
import { mkdtempSync, writeFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { encodeDraftFile, decodeDraftFile } from "../../lib/draft-file.ts";
register(new URL("./resolve-desktop-ts.mjs",import.meta.url));
const {parseWorksheet}=await import("../../lib/worksheet.ts");

const classes=process.argv[2],dir=mkdtempSync(join(tmpdir(),"teachmate-worksheet-"));
const item=n=>({activity:"  Activity "+n+" 🌟\u00a0",answer:"  SECRET answer "+n+" "});
const examples=[
 ["English",{title:"  Worksheet  ",instructions:"  Answer each prompt. ",items:[item(0)]}],
 ["Filipino",{title:"\u3000Pagsasanay\u00a0",instructions:" Sagutan ang mga gawain. ",items:Array.from({length:50},(_,i)=>item(i))}],
 ["English",{title:"",instructions:"",items:[item(0)]}],
 ["English",{title:"Blank directions",instructions:"\u00a0",items:[item(0)]}],
 ["English",{title:"Worksheet",instructions:"Directions",items:[{...item(0),answer:""}]}],
 ["Filipino",{title:"Worksheet",instructions:"Directions",items:[{...item(0),activity:" "}]}],
 ["Filipino",{title:"Worksheet",instructions:"Directions",items:[item(0),{...item(1),activity:"ＡＣＴＩＶＩＴＹ\u30000 🌟"}]}]
];
const call=(...args)=>{
 const r=spawnSync("java",["-cp",classes,"org.teachmate.offline.WorksheetContract",...args],{encoding:"utf8",maxBuffer:16*1024*1024});
 assert.equal(r.status,0,r.stderr);return r.stdout;
};
try{
 let ready=0,rejected=0;
 for(const [i,[language,draft]] of examples.entries()){
  const serialized=encodeDraftFile("worksheet",language,draft);
  assert.ok(serialized);
  const fn=join(dir,"worksheet-"+i+".json");writeFileSync(fn,serialized);
  assert.deepEqual(decodeDraftFile(call("roundtrip",fn),"worksheet"),JSON.parse(serialized));
  const valid=parseWorksheet(draft,draft.items.length);
  assert.equal(call("validate",fn),valid?"valid":"invalid");
  if(valid){
   // Semantic text projection of desktop WorksheetPage's Word paragraphs; not a DOCX byte-equivalence claim.
   const lines=[valid.title,language==="Filipino"?"Pangalan: ____________________    Iskor: ______":"Name: ____________________    Score: ______",valid.instructions];
   for(const [j,row] of valid.items.entries())lines.push("",(j+1)+". "+row.activity,"________________________________________");
   const student=lines.join("\n")+"\n";
   const teacher=student+"\n"+(language==="Filipino"?"Susi sa Pagwawasto":"Answer Key")+"\n"+valid.items.map((v,j)=>(j+1)+". "+v.answer).join("\n");
   assert.equal(call("export",fn,"student"),student);
   assert.equal(call("export",fn,"teacher"),teacher);
   assert.ok(!student.includes("SECRET answer"));
   ready++;
  }else rejected++;
 }
 console.log(`PASS ${examples.length} desktop worksheet draft round trips; ${ready} validated classroom text pairs and ${rejected} shared review refusals`);
}finally{rmSync(dir,{recursive:true,force:true});}
