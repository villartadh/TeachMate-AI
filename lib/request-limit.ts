export const MAX_GENERATION_BYTES=65536;
// Read incrementally: Content-Length alone is not trustworthy.
export async function boundedGenerationRequest(request:Request,deadlineMs=10000):Promise<Request|Response>{
 // Browser cross-site requests must not consume generation capacity or provider credits.
 const origin=request.headers.get("origin");
 if(request.headers.get("sec-fetch-site")==="cross-site" || (origin!==null && origin!==new URL(request.url).origin))
  return Response.json({success:false,error:"Cross-origin generation is not allowed."},{status:403});
 // Network deployment must explicitly enable a trusted authentication boundary.
 if(process.env.TEACHMATE_NETWORK_MODE==="1")
  return Response.json({success:false,error:"Network AI generation is disabled until authenticated deployment is configured."},{status:503});
 const reject=()=>Response.json({success:false,error:"Request body exceeds 64 KiB."},{status:413});
 const declared=request.headers.get("content-length");
 if(declared!==null&&Number(declared)>MAX_GENERATION_BYTES)return reject();
 if(!request.body)return request;
 const reader=request.body.getReader();
 const chunks:Uint8Array[]=[];let size=0;
 let timer:ReturnType<typeof setTimeout>|undefined;
 const deadline=new Promise<null>(resolve=>{timer=setTimeout(()=>resolve(null),deadlineMs);});
 try{
  while(true){
   const result=await Promise.race([reader.read(),deadline]);
   if(result===null){void reader.cancel().catch(()=>{});return Response.json({success:false,error:"Request body read timed out."},{status:408});}
   const {done,value}=result;
   if(done)break;
   size+=value.byteLength;
   if(size>MAX_GENERATION_BYTES){void reader.cancel().catch(()=>{});return reject();}
   chunks.push(value);
  }
 }catch{return Response.json({success:false,error:"Unable to read request body."},{status:400});}
 finally{clearTimeout(timer);reader.releaseLock();}
 const body=new Uint8Array(size);let offset=0;
 for(const chunk of chunks){body.set(chunk,offset);offset+=chunk.byteLength;}
 const headers=new Headers(request.headers);headers.delete("content-length");
 return new Request(request.url,{method:request.method,headers,body,signal:request.signal});
}
