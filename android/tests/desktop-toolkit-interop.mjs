import assert from "node:assert/strict";
import {register} from "node:module";
import {spawnSync} from "node:child_process";
import {mkdtempSync,writeFileSync,rmSync} from "node:fs";
import {tmpdir} from "node:os";
import {join} from "node:path";
import {encodeDraftFile,decodeDraftFile} from "../../lib/draft-file.ts";
register(new URL("./resolve-desktop-ts.mjs",import.meta.url));
const {parseReviewer}=await import("../../lib/reviewer.ts");
const {parseRubric,rubricMaximum}=await import("../../lib/rubric.ts");
const classes=process.argv[2],dir=mkdtempSync(join(tmpdir(),"teachmate-toolkit-"));
const concept=i=>({concept:" Concept "+i+" 🌟 ",explanation:" Explanation "+i+" "});
const reviewer=(n=2)=>({title:" Reviewer 🌟 ",overview:" Review the material. ",items:Array.from({length:n},(_,i)=>concept(i))});
const criterion=i=>({name:" Criterion "+i+" 🌟 ",descriptors:[4,3,2,1].map(n=>" Descriptor "+i+"-"+n+" ")});
const rubric=(n=2)=>({title:" Rubric 🌟 ",instructions:" Assess the work. ",levels:[" Excellent "," Proficient "," Developing "," Beginning "],criteria:Array.from({length:n},(_,i)=>criterion(i))});
const r1=reviewer(),r2=reviewer(),r3=reviewer(),u1=rubric(),u2=rubric(),u3=rubric(),u4=rubric(),u5=rubric();
r1.overview=" ";r2.items[1].concept="ＣＯＮＣＥＰＴ\u30000 🌟";r3.items[1].explanation="";
u1.levels[1]="ＥＸＣＥＬＬＥＮＴ";u2.criteria[1].name="ＣＲＩＴＥＲＩＯＮ\u30000 🌟";u3.criteria[1].descriptors[2]=" ";u4.instructions="Control\u0000";u5.criteria[1].descriptors[1]=u5.criteria[1].descriptors[0];
const cases=[
 ["reviewer","English",reviewer(1)],["reviewer","Filipino",reviewer(50)],...([r1,r2,r3].map(d=>["reviewer","English",d])),
 ["rubric","English",rubric(2)],["rubric","Filipino",rubric(8)],...([u1,u2,u3,u4,u5].map(d=>["rubric","English",d]))
];
const call=(...args)=>{
 const r=spawnSync("java",["-cp",classes,"org.teachmate.offline.ToolkitContract",...args],{encoding:"utf8"});
 assert.equal(r.status,0,r.stderr);return r.stdout;
};
try{
 let validCount=0,refused=0;
 for(const [i,[kind,lang,draft]] of cases.entries()){
  const encoded=encodeDraftFile(kind,lang,draft);assert.ok(encoded,kind+" fixture "+i);
  const path=join(dir,i+".json");writeFileSync(path,encoded);
  assert.deepEqual(decodeDraftFile(call("roundtrip",path),kind),JSON.parse(encoded));
  const valid=kind==="reviewer"?parseReviewer(draft,draft.items.length):parseRubric(draft,draft.criteria.length);
  assert.equal(call("validate",path),valid?"valid":"invalid");
  if(!valid){refused++;continue;}
  let expected;
  if(kind==="reviewer")expected=valid.title+"\n"+valid.overview+"\n"+valid.items.map((v,j)=>"\n"+(j+1)+". "+v.concept+"\n"+v.explanation+"\n").join("");
  else{
   const fil=lang==="Filipino",total=fil?"Kabuuang iskor":"Total score",score=fil?"Iskor":"Score",points=fil?"Puntos":"Points",criterion=fil?"Pamantayan":"Criterion",max=rubricMaximum(valid.criteria.length);
   const lines=[valid.title,(fil?"Pangalan":"Name")+": ______________________________    "+total+": ____ / "+max,valid.instructions];
   for(const [j,c] of valid.criteria.entries()){
    lines.push("",criterion+" "+(j+1)+": "+c.name);
    for(let k=0;k<4;k++)lines.push((4-k)+" "+points+" | "+valid.levels[k]+" | "+c.descriptors[k]);
    lines.push(score+": ____ / 4");
   }
   lines.push("",total+": ____ / "+max);expected=lines.join("\n");
  }
  assert.equal(call("export",path),expected);validCount++;
 }
 console.log("PASS "+cases.length+" desktop reviewer/rubric recovery round trips; "+validCount+" text projections, "+refused+" shared review refusals");
}finally{rmSync(dir,{recursive:true,force:true});}
