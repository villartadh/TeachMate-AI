import {parseAssessment, type Assessment} from "./assessment";
import {documentPackage,paragraph} from "./lesson-docx";
export function assessmentDocx(input:Assessment,includeKey=false):Uint8Array {
 const a=parseAssessment(input,input.items.length);
 if(!a)throw new Error("Invalid assessment");
 const body=[paragraph(a.title,true),paragraph("Name: ____________________    Score: ______"),paragraph("Choose the correct answer."),...a.items.flatMap((item,i)=>[paragraph((i+1)+". "+item.question),...item.choices.map((choice,j)=>paragraph("   "+"ABCD"[j]+". "+choice))])];
 if(includeKey)body.push(paragraph("Answer Key",true),...a.items.map((item,i)=>paragraph((i+1)+". "+"ABCD"[item.answer])));
 return documentPackage(body.join(""));
}
