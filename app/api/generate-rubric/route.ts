import {withGenerationCapacity} from "@/lib/generation-capacity";
import {withGenerationRequest,networkModelOptions} from "@/lib/request-limit";
import {handleRubricRequest} from "@/lib/rubric";
import OpenAI from "openai";

export async function POST(request:Request){
 return withGenerationCapacity(()=>withGenerationRequest(request,generate));
}
async function generate(request:Request){
 const apiKey=process.env.OPENAI_API_KEY?.trim();
 return handleRubricRequest(request,apiKey?async prompt=>{
  const response=await new OpenAI({apiKey,timeout:90000,maxRetries:0}).responses.create({
   ...networkModelOptions(),max_output_tokens:8192,model:process.env.OPENAI_MODEL?.trim()||"gpt-5.6-luna",input:prompt,
   text:{format:{type:"json_schema",name:"teachmate_rubric",strict:true,schema:{
    type:"object",additionalProperties:false,required:["title","instructions","levels","criteria"],
    properties:{title:{type:"string"},instructions:{type:"string"},levels:{type:"array",items:{type:"string"}},
     criteria:{type:"array",items:{type:"object",additionalProperties:false,required:["name","descriptors"],
      properties:{name:{type:"string"},descriptors:{type:"array",items:{type:"string"}}}}}}
   }}}
  });
  return response.output_text;
 }:undefined);
}
