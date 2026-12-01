// Process-local concurrency protection, not a distributed rate limiter.
export function createGenerationCapacity(max=2){
 let active=0;
 return async function run(work:()=>Promise<Response>):Promise<Response>{
  if(active>=max)return Response.json({success:false,error:"AI generation is busy. Please try again shortly."},{status:429,headers:{"Retry-After":"5"}});
  active++;
  try{return await work();}finally{active--;}
 };
}
export const withGenerationCapacity=createGenerationCapacity();
