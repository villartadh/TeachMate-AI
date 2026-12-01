import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { mkdtempSync, writeFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { encodeDraftFile } from "../../lib/draft-file.ts";
import { assessmentText, parseAssessment } from "../../lib/assessment.ts";

const classes=process.argv[2], dir=mkdtempSync(join(tmpdir(),"teachmate-review-"));
const item=(n)=>({question:`  Tanong ${n} 🌟\u00a0`,choices:[" A "," B "," C "," D "],answer:n%4});
const cases=[
  ["English",{title:"  Quiz  ",items:[item(0)]}],
  ["Filipino",{title:"\u3000Pagsusulit\u00a0",items:Array.from({length:50},(_,i)=>item(i))}],
  ["English",{title:"",items:[item(0)]}],
  ["English",{title:"Quiz",items:[{...item(0),answer:-1}]}],
  ["English",{title:"Quiz",items:[{...item(0),choices:["A","Ａ","C","D"]}]}],
  ["English",{title:"Quiz",items:[item(0),{...item(1),question:"TANONG\u30000 🌟"}]}],
  ["Filipino",{title:"Quiz",items:[{...item(0),choices:["A","\u00a0","C","D"]}]}],
];
try{
  let valid=0, invalid=0;
  for(const [i,[language,draft]] of cases.entries()){
    const serialized=encodeDraftFile("assessment",language,draft);
    assert.ok(serialized);
    const fn=join(dir,`fixture-${i}.json`);writeFileSync(fn,serialized);
    const expected=!!parseAssessment(draft,draft.items.length);
    const call=(...args)=>{
      const x=spawnSync("java",["-cp",classes,"org.teachmate.offline.QuizReviewContract",...args],{encoding:"utf8",maxBuffer:16*1024*1024});
      assert.equal(x.status,0,x.stderr);return x.stdout;
    };
    assert.equal(call("validate",fn),expected?"valid":"invalid");
    if(expected){
      assert.equal(call("export",fn,"student"),assessmentText(draft,false,language));
      assert.equal(call("export",fn,"teacher"),assessmentText(draft,true,language));
      valid++;
    }else invalid++;
  }
  console.log(`PASS ${valid} desktop-exact student and teacher text pairs, ${invalid} shared review refusals`);
}finally{rmSync(dir,{recursive:true,force:true});}
