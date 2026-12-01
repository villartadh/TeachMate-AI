import type { LessonInput } from "./lesson-library";
import { isLessonPlan } from "./lesson-plan";

const encoder = new TextEncoder();
function crc32(bytes:Uint8Array) {
 let crc=0xffffffff;
 for(const b of bytes){crc^=b;for(let i=0;i<8;i++)crc=(crc>>>1)^((crc&1)?0xedb88320:0);}
 return (crc^0xffffffff)>>>0;
}
function zip(files:Record<string,string>):Uint8Array {
 const chunks:Uint8Array[]=[];const directory:Uint8Array[]=[];let offset=0,centralSize=0;
 for(const [name,value] of Object.entries(files)){
  const n=encoder.encode(name),data=encoder.encode(value),crc=crc32(data);
  const local=new Uint8Array(30+n.length),l=new DataView(local.buffer);
  l.setUint32(0,0x04034b50,true);l.setUint16(4,20,true);l.setUint16(12,33,true);l.setUint32(14,crc,true);l.setUint32(18,data.length,true);l.setUint32(22,data.length,true);l.setUint16(26,n.length,true);local.set(n,30);
  const central=new Uint8Array(46+n.length),d=new DataView(central.buffer);
  d.setUint32(0,0x02014b50,true);d.setUint16(4,20,true);d.setUint16(6,20,true);d.setUint16(14,33,true);d.setUint32(16,crc,true);d.setUint32(20,data.length,true);d.setUint32(24,data.length,true);d.setUint16(28,n.length,true);d.setUint32(42,offset,true);central.set(n,46);
  chunks.push(local,data);directory.push(central);offset+=local.length+data.length;centralSize+=central.length;
 }
 const end=new Uint8Array(22),e=new DataView(end.buffer);
 e.setUint32(0,0x06054b50,true);e.setUint16(8,directory.length,true);e.setUint16(10,directory.length,true);e.setUint32(12,centralSize,true);e.setUint32(16,offset,true);
 const result=new Uint8Array(offset+centralSize+22);let pos=0;
 for(const chunk of [...chunks,...directory,end]){result.set(chunk,pos);pos+=chunk.length;}return result;
}
const xml=(s:string)=>s.replace(/[^\u0009\u000A\u000D\u0020-\uD7FF\uE000-\uFFFD\u{10000}-\u{10FFFF}]/gu,"").replace(/[&<>]/g,c=>c==="&"?"&amp;":c==="<"?"&lt;":"&gt;");
export function paragraph(text:string,heading=false){return '<w:p>'+(heading?'<w:pPr><w:keepNext/></w:pPr>':'')+'<w:r>'+(heading?'<w:rPr><w:b/><w:sz w:val="28"/></w:rPr>':'')+text.split(/\r\n|\r|\n/).map(v=>'<w:t xml:space="preserve">'+xml(v)+'</w:t>').join('<w:br/>')+'</w:r></w:p>';}
export function lessonExportDocx(input:LessonInput):Uint8Array {
 if(!isLessonPlan(input.plan)||![input.gradeLevel,input.subject,input.topic,input.format].every(v=>typeof v==="string"&&v.trim()))throw new Error("Invalid lesson export.");
 const sections=[["learningCompetency","Learning Competency"],["objectives","Learning Objectives"],["learnerContext","Learner Context"],["materials","Learning Materials"],["preLesson","Pre-Lesson"],["learningExperience","Learning Experience"],["guidedPractice","Guided Practice"],["independentPractice","Independent Practice"],["assessment","Assessment"],["assignment","Assignment"],["remediation","Remediation"],["enrichment","Enrichment"]] as const;
 const body=paragraph(input.topic,true)+paragraph([input.gradeLevel,input.subject,input.format].join(" · "))+sections.map(([key,label])=>{const value=input.plan[key];return paragraph(label,true)+(Array.isArray(value)?value.map(v=>paragraph("• "+v)).join(""):paragraph(value));}).join("");
 return documentPackage(body);
}
export function documentPackage(body:string):Uint8Array {
 return zip({
 "[Content_Types].xml":'<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>',
 "_rels/.rels":'<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>',
 "word/document.xml":'<?xml version="1.0" encoding="UTF-8"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>'+body+'<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1020" w:right="1020" w:bottom="1020" w:left="1020" w:header="0" w:footer="0" w:gutter="0"/></w:sectPr></w:body></w:document>'
 });
}
