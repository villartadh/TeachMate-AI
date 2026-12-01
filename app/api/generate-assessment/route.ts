import {withGenerationCapacity} from "@/lib/generation-capacity";
import {withGenerationRequest,networkModelOptions} from "@/lib/request-limit";
import OpenAI from "openai";
import { handleAssessmentRequest } from "@/lib/assessment-handler";

export async function POST(request:Request){
 return withGenerationCapacity(()=>withGenerationRequest(request,generate));
}
async function generate(request:Request){
 const apiKey=process.env.OPENAI_API_KEY?.trim();
 return handleAssessmentRequest(request,apiKey ? async prompt=>{
  const client=new OpenAI({apiKey, timeout: 90000, maxRetries: 0});
  const response=await client.responses.create({...networkModelOptions(),
   model:process.env.OPENAI_MODEL?.trim() || "gpt-5.6-luna",
   input:prompt,
   text:{format:{type:"json_schema",name:"teachmate_assessment",strict:true,schema:{
    type:"object",additionalProperties:false,required:["title","items"],
    properties:{title:{type:"string"},items:{type:"array",items:{type:"object",additionalProperties:false,required:["question","choices","answer"],properties:{question:{type:"string"},choices:{type:"array",items:{type:"string"}},answer:{type:"integer"}}}}}
   }}}
  });
  return response.output_text;
 }:undefined);
}
