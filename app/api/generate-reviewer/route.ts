import {withGenerationCapacity} from "@/lib/generation-capacity";
import {boundedGenerationRequest} from "@/lib/request-limit";
import OpenAI from "openai";
import {handleReviewerRequest} from "@/lib/reviewer";
export async function POST(request:Request){
 return withGenerationCapacity(()=>generate(request));
}
async function generate(request:Request){
 const bounded=await boundedGenerationRequest(request);
 if(bounded instanceof Response)return bounded;
 request=bounded;
 const apiKey=process.env.OPENAI_API_KEY?.trim();
 return handleReviewerRequest(request,apiKey?async prompt=>{
 const response=await new OpenAI({apiKey, timeout: 90000, maxRetries: 0}).responses.create({model:process.env.OPENAI_MODEL?.trim()||"gpt-5.6-luna",input:prompt,text:{format:{type:"json_schema",name:"teachmate_reviewer",strict:true,schema:{type:"object",additionalProperties:false,required:["title","overview","items"],properties:{title:{type:"string"},overview:{type:"string"},items:{type:"array",items:{type:"object",additionalProperties:false,required:["concept","explanation"],properties:{concept:{type:"string"},explanation:{type:"string"}}}}}}}}});
 return response.output_text;
 }:undefined);
}
