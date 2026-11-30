export type AssessmentItem = { question: string; choices: [string,string,string,string]; answer: number };
export type Assessment = { title: string; items: AssessmentItem[] };
export function parseAssessment(raw: unknown, expectedCount: number): Assessment | null {
  if (!Number.isInteger(expectedCount) || expectedCount < 1 || expectedCount > 50 || !raw || typeof raw !== "object") return null;
  const data = raw as Record<string,unknown>;
  const validText = (v: unknown): v is string => typeof v === "string" && v.trim().length > 0 && v.length <= 4000;
  if (!validText(data.title) || !Array.isArray(data.items) || data.items.length !== expectedCount) return null;
  const items: AssessmentItem[] = [];
  const seen = new Set<string>();
  for (const item of data.items) {
    if (!item || typeof item !== "object" || !validText(item.question) || !Array.isArray(item.choices) || item.choices.length !== 4 || !item.choices.every(validText) || !Number.isInteger(item.answer) || item.answer < 0 || item.answer > 3) return null;
    const question = item.question.trim();
    const key = question.normalize("NFKC").toLowerCase().replace(/\s+/g," ");
    const choices = item.choices.map((v: string)=>v.trim()) as AssessmentItem["choices"];
    if (seen.has(key) || new Set(choices.map(v=>v.normalize("NFKC").toLowerCase().replace(/\s+/g," "))).size !== 4) return null;
    seen.add(key);
    items.push({question,choices,answer:item.answer});
  }
  return {title:data.title.trim(),items};
}
export function assessmentText(assessment: Assessment, includeKey=false,language="English"): string {
  const validated = parseAssessment(assessment, assessment.items.length);
  if (!validated) throw new Error("Invalid assessment");
  const lines = [validated.title, language==="Filipino"?"Pangalan: ____________________    Iskor: ______":"Name: ____________________    Score: ______", "", language==="Filipino"?"Piliin ang tamang sagot.":"Choose the correct answer.", ""];
  validated.items.forEach((item,i)=>{lines.push((i+1)+". "+item.question,...item.choices.map((v,j)=>"   "+"ABCD"[j]+". "+v),"");});
  if (includeKey) lines.push(language==="Filipino"?"Susi sa Pagwawasto":"Answer Key",...validated.items.map((item,i)=>(i+1)+". "+"ABCD"[item.answer]));
  return lines.join("\n");
}
