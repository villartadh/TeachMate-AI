import {documentPackage,paragraph} from "./lesson-docx";
import {parseRubric,RUBRIC_SCORES,rubricMaximum,type Rubric} from "./rubric";

function table(rows:string[][]):string {
 const widths=[900,1900,7066];
 const grid='<w:tblGrid>'+widths.map(w=>'<w:gridCol w:w="'+w+'"/>').join("")+'</w:tblGrid>';
 const border=["top","left","bottom","right","insideH","insideV"].map(edge=>'<w:'+edge+' w:val="single" w:sz="4" w:color="B4C0CC"/>').join("");
 const props='<w:tblPr><w:tblW w:w="9866" w:type="dxa"/><w:tblBorders>'+border+'</w:tblBorders><w:tblLayout w:type="fixed"/></w:tblPr>';
 return '<w:tbl>'+props+grid+rows.map((row,i)=>'<w:tr><w:trPr><w:cantSplit/>'+(i===0?'<w:tblHeader/>':'')+'</w:trPr>'+row.map((value,j)=>'<w:tc><w:tcPr><w:tcW w:w="'+widths[j]+'" w:type="dxa"/>'+(i===0?'<w:shd w:fill="DFE8F3"/>':'')+'</w:tcPr>'+paragraph(value)+'</w:tc>').join("")+'</w:tr>').join("")+'</w:tbl>';
}
export function rubricDocx(draft:Rubric,language:"English"|"Filipino"):Uint8Array {
 const rubric=parseRubric(draft,draft.criteria.length);
 if(!rubric)throw Error("Invalid rubric.");
 const filipino=language==="Filipino";
 const total=rubricMaximum(rubric.criteria.length);
 const labels=filipino?{score:"Puntos",level:"Antas",descriptor:"Paglalarawan",criterion:"Pamantayan",awarded:"Iskor",total:"Kabuuang iskor",name:"Pangalan"}:
  {score:"Points",level:"Level",descriptor:"Descriptor",criterion:"Criterion",awarded:"Score",total:"Total score",name:"Name"};
 return documentPackage([
  paragraph(rubric.title,true),paragraph(labels.name+": ______________________________    "+labels.total+": ____ / "+total),
  paragraph(rubric.instructions),
  ...rubric.criteria.flatMap((criterion,i)=>[
   paragraph(labels.criterion+" "+(i+1)+": "+criterion.name,true),
   table([[labels.score,labels.level,labels.descriptor],...RUBRIC_SCORES.map((score,j)=>[String(score),rubric.levels[j],criterion.descriptors[j]])]),
   paragraph(labels.awarded+": ____ / 4")
  ]),paragraph(labels.total+": ____ / "+total,true)
 ].join(""));
}
