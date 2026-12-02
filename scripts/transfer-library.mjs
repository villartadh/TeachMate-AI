// Private offline desktop library converter. Node 22+ with type stripping.
import {createHash,timingSafeEqual} from "node:crypto";
import {readFileSync,statSync,writeFileSync,mkdirSync,rmSync} from "node:fs";
import {join,resolve} from "node:path";
import {pathToFileURL} from "node:url";
import {parseDraftFile} from "../lib/draft-file.ts";

const MAGIC=Buffer.from("TEACHMATE-LIBRARY"), MAX_PAYLOAD=8*1024*1024, MAX_COUNT=30;
const MAX_BYTES=MAGIC.length+8+MAX_COUNT*4+MAX_PAYLOAD+32;
const decoder=new TextDecoder("utf-8",{fatal:true,ignoreBOM:true});
const require=(ok)=>{if(!ok)throw new Error("Invalid or oversized private library/draft");};
const keys=(v,k)=>v&&typeof v==="object"&&!Array.isArray(v)&&Object.keys(v).length===k.length&&k.every(x=>Object.hasOwn(v,x));
const text=(v,n)=>typeof v==="string"&&v.length<=n&&v.isWellFormed();
const PLAN=["learningCompetency","objectives","learnerContext","materials","preLesson","learningExperience","guidedPractice","independentPractice","assessment","assignment","remediation","enrichment"];
function lesson(v){
 const d=v.draft;
 return keys(v,["schemaVersion","kind","language","draft"])&&v.schemaVersion===1&&["English","Filipino"].includes(v.language)&&
 keys(d,["gradeLevel","subject","topic","format","plan"])&&["Grade 4","Grade 5","Grade 6"].includes(d.gradeLevel)&&
 ["English","Filipino","Mathematics","Science","Araling Panlipunan","GMRC"].includes(d.subject)&&["ILAW","DLL"].includes(d.format)&&
 text(d.topic,2000)&&keys(d.plan,PLAN)&&PLAN.every(k=>["objectives","materials"].includes(k)
 ?Array.isArray(d.plan[k])&&d.plan[k].length>=1&&d.plan[k].length<=20&&d.plan[k].every(x=>text(x,2000))
 :text(d.plan[k],k==="learningCompetency"?2000:8000));
}
function stringsWellFormed(v){
 if(typeof v==="string")return v.isWellFormed();
 if(v&&typeof v==="object")return Object.entries(v).every(([k,x])=>k.isWellFormed()&&stringsWellFormed(x));
 return true;
}
// JSON.parse alone accepts duplicate keys; reject ambiguity before normalization.
function uniqueKeys(raw){
 let i=0;
 const ws=()=>{while(i<raw.length&&/\s/.test(raw[i]))i++;};
 const string=()=>{
  const start=i++;while(i<raw.length){
   if(raw[i]==='\\'){i+=2;continue;}
   if(raw[i++]==='"')return JSON.parse(raw.slice(start,i));
  }
  throw new Error("Invalid JSON string");
 };
 const value=depth=>{
  require(depth<=32);ws();
  if(raw[i]==='{'){
   i++;ws();const names=new Set();
   if(raw[i]==='}'){i++;return;}
   while(true){
    ws();require(raw[i]==='"');const key=string();require(!names.has(key));names.add(key);
    ws();require(raw[i++]===':');value(depth+1);ws();
    if(raw[i]==='}'){i++;return;}require(raw[i++]===',');
   }
  }else if(raw[i]==='['){
   i++;ws();if(raw[i]===']'){i++;return;}
   while(true){value(depth+1);ws();if(raw[i]===']'){i++;return;}require(raw[i++]===',');}
  }else if(raw[i]==='"')string();
  else {const start=i;while(i<raw.length&&!/[\s,}\]]/.test(raw[i]))i++;require(i>start);}
 };
 value(0);ws();require(i===raw.length);
}
function parse(bytes){
 require(bytes.length>0&&bytes.length<=MAX_PAYLOAD);
 const raw=decoder.decode(bytes);uniqueKeys(raw);
 const v=JSON.parse(raw);
 require(v?.kind==="lesson"?lesson(v):!!parseDraftFile(v));
 require(stringsWellFormed(v));
 return v;
}
function version(values){
 return values.some(x=>x.kind==="lesson")?4:values.some(x=>["reviewer","rubric"].includes(x.kind))?3:values.some(x=>x.kind==="worksheet")?2:1;
}
const hash=b=>createHash("sha256").update(b).digest();
const int=n=>{const b=Buffer.alloc(4);b.writeUInt32BE(n);return b;};
export function pack(entries){
 require(entries.length<=MAX_COUNT);
 const values=entries.map(parse);
 const normalized=values.map(v=>Buffer.from(JSON.stringify(v)));
 require(normalized.reduce((sum,b)=>sum+b.length,0)<=MAX_PAYLOAD);
 const body=Buffer.concat([MAGIC,int(version(values)),int(normalized.length),...normalized.flatMap(b=>[int(b.length),b])]);
 return Buffer.concat([body,hash(body)]);
}
export function unpack(bytes){
 require(bytes.length>=MAGIC.length+8+32&&bytes.length<=MAX_BYTES);
 const body=bytes.subarray(0,-32);
 require(timingSafeEqual(hash(body),bytes.subarray(-32))&&body.subarray(0,MAGIC.length).equals(MAGIC));
 const v=body.readUInt32BE(MAGIC.length),count=body.readUInt32BE(MAGIC.length+4);
 require(count<=MAX_COUNT);
 let offset=MAGIC.length+8,payload=0;
 const values=[];
 for(let i=0;i<count;i++){
  require(offset+4<=body.length);
  const length=body.readUInt32BE(offset);offset+=4;
  require(length>0&&length<=MAX_PAYLOAD-payload&&offset+length<=body.length);
  values.push(parse(body.subarray(offset,offset+length)));offset+=length;payload+=length;
 }
 require(offset===body.length&&v===version(values));
 return values;
}
function readBounded(path,max){
 require(statSync(path).isFile()&&statSync(path).size<=max);
 const b=readFileSync(path);require(b.length<=max);return b;
}
export function main(args){
 const [op,target,...paths]=args;
 if(op==="pack"&&target&&paths.length>0&&paths.length<=MAX_COUNT){
  const entries=[];let total=0;
  for(const p of paths){const b=readBounded(p,MAX_PAYLOAD-total);entries.push(b);total+=b.length;}
  writeFileSync(target,pack(entries),{flag:"wx",mode:0o600});
  console.log("Private library written: "+entries.length+" snapshots.");
 }else if(op==="unpack"&&target&&paths.length===1){
  const records=unpack(readBounded(target,MAX_BYTES)),dir=paths[0];
  mkdirSync(dir,{mode:0o700});
  try{
   records.forEach((r,i)=>writeFileSync(join(dir,String(i+1).padStart(2,"0")+"-"+r.kind+".json"),JSON.stringify(r),{flag:"wx",mode:0o600}));
  }catch(err){rmSync(dir,{recursive:true,force:true});throw err;}
  console.log("Private drafts extracted: "+records.length+" snapshots.");
 }else throw new Error("Usage: pack OUTPUT.tmlib DRAFT.json... | unpack INPUT.tmlib NEW_DIRECTORY");
}
if(process.argv[1]&&import.meta.url===pathToFileURL(resolve(process.argv[1])).href){
 try{main(process.argv.slice(2));}catch(err){console.error("Transfer refused: "+err.message);process.exitCode=1;}
}
