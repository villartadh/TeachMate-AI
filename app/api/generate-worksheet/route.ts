import {withGenerationCapacity} from "@/lib/generation-capacity";
import {withGenerationRequest,networkModelOptions} from "@/lib/request-limit";
import OpenAI from "openai";
import {handleWorksheetRequest} from "@/lib/worksheet";
export async function POST(request:Request){
 return withGenerationCapacity(()=>withGenerationRequest(request,generate));
}
async function generate(request:Request){
 const apiKey=process.env.OPENAI_API_KEY?.trim();
 return handleWorksheetRequest(request,apiKey?async prompt=>{
 const response=await new OpenAI({apiKey, timeout: 90000, maxRetries: 0}).responses.create({...networkModelOptions(),model:process.env.OPENAI_MODEL?.trim()||"gpt-5.6-luna",input:prompt,text:{format:{type:"json_schema",name:"teachmate_worksheet",strict:true,schema:{type:"object",additionalProperties:false,required:["title","instructions","items"],properties:{title:{type:"string"},instructions:{type:"string"},items:{type:"array",items:{type:"object",additionalProperties:false,required:["activity","answer"],properties:{activity:{type:"string"},answer:{type:"string"}}}}}}}}});
 return response.output_text;
 }:undefined);
}
