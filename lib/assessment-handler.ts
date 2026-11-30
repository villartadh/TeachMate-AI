import { generateAssessment, parseAssessmentRequest } from "./assessment-generation";

export async function handleAssessmentRequest(request: Request, provider?: (prompt:string)=>Promise<string>):Promise<Response>{
 const input=parseAssessmentRequest(await request.json().catch(()=>null));
 if(!input)return Response.json({success:false,error:"Enter valid assessment details and a question count from 1 to 50."},{status:400});
 if(!provider)return Response.json({success:false,error:"AI generation is not configured."},{status:503});
 try{
  const assessment=await generateAssessment(input,provider);
  if(!assessment)return Response.json({success:false,error:"The generated assessment was invalid. Please try again."},{status:502});
  return Response.json({success:true,assessment});
 }catch{
  return Response.json({success:false,error:"Assessment generation failed. Please try again."},{status:500});
 }
}
