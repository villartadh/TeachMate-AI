import type {Assessment} from "./assessment";
import type {Worksheet} from "./worksheet";
import type {Reviewer} from "./reviewer";
import type {Rubric} from "./rubric";

export const MAX_DRAFT_BYTES=8*1024*1024;
export type DraftKind="assessment"|"worksheet"|"reviewer"|"rubric";
export type DraftLanguage="English"|"Filipino";
export type DraftData=Assessment|Worksheet|Reviewer|Rubric;
type Envelope={schemaVersion:1;language:DraftLanguage};
export type DraftFile=Envelope&({kind:"assessment";draft:Assessment}|{kind:"worksheet";draft:Worksheet}|{kind:"reviewer";draft:Reviewer}|{kind:"rubric";draft:Rubric});
function record(value:unknown,keys:string[]):value is Record<string,unknown>{
 return !!value&&typeof value==="object"&&!Array.isArray(value)&&Object.keys(value).length===keys.length&&keys.every(key=>Object.hasOwn(value,key));
}
const text=(value:unknown,max=4000)=>typeof value==="string"&&value.length<=max;
const list=(value:unknown,min:number,max:number):value is unknown[]=>Array.isArray(value)&&value.length>=min&&value.length<=max;
const fourText=(value:unknown,max:number)=>list(value,4,4)&&value.every(v=>text(v,max));
// Recovery accepts incomplete and duplicate entries, never review authorization.
export function parseDraftFile(raw:unknown):DraftFile|null{
 if(!record(raw,["schemaVersion","kind","language","draft"])||raw.schemaVersion!==1||(raw.language!=="English"&&raw.language!=="Filipino"))return null;
 const d=raw.draft;
 switch(raw.kind){
 case "assessment":
  if(!record(d,["title","items"])||!text(d.title)||!list(d.items,1,50)||!d.items.every(i=>record(i,["question","choices","answer"])&&text(i.question)&&fourText(i.choices,4000)&&typeof i.answer==="number"&&Number.isInteger(i.answer)&&i.answer>=-1&&i.answer<=3))return null;
  break;
 case "worksheet":
  if(!record(d,["title","instructions","items"])||!text(d.title)||!text(d.instructions)||!list(d.items,1,50)||!d.items.every(i=>record(i,["activity","answer"])&&text(i.activity)&&text(i.answer)))return null;
  break;
 case "reviewer":
  if(!record(d,["title","overview","items"])||!text(d.title)||!text(d.overview)||!list(d.items,1,50)||!d.items.every(i=>record(i,["concept","explanation"])&&text(i.concept)&&text(i.explanation)))return null;
  break;
 case "rubric":
  if(!record(d,["title","instructions","levels","criteria"])||!text(d.title,160)||!text(d.instructions,600)||!fourText(d.levels,40)||!list(d.criteria,2,8)||!d.criteria.every(i=>record(i,["name","descriptors"])&&text(i.name,120)&&fourText(i.descriptors,300)))return null;
  break;
 default:return null;
 }
 return raw as DraftFile;
}
export function decodeDraftFile(input:string,kind:DraftKind):DraftFile|null{
 if(input.length>MAX_DRAFT_BYTES||new TextEncoder().encode(input).length>MAX_DRAFT_BYTES)return null;
 try{const value=parseDraftFile(JSON.parse(input));return value?.kind===kind?value:null;}catch{return null;}
}
export function encodeDraftFile(kind:DraftKind,language:string,draft:DraftData):string|null{
 const file=parseDraftFile({schemaVersion:1,kind,language,draft});
 if(!file)return null;
 const serialized=JSON.stringify(file);
 return new TextEncoder().encode(serialized).length<=MAX_DRAFT_BYTES?serialized:null;
}
