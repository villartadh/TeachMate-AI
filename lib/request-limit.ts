export const MAX_GENERATION_BYTES=65536;
// Read incrementally: Content-Length alone is not trustworthy.
export async function boundedGenerationRequest(request:Request):Promise<Request|Response>{
 const reject=()=>Response.json({success:false,error:"Request body exceeds 64 KiB."},{status:413});
 const declared=request.headers.get("content-length");
 if(declared!==null&&Number(declared)>MAX_GENERATION_BYTES)return reject();
 if(!request.body)return request;
 const reader=request.body.getReader();
 const chunks:Uint8Array[]=[];let size=0;
 try{
  while(true){
   const {done,value}=await reader.read();
   if(done)break;
   size+=value.byteLength;
   if(size>MAX_GENERATION_BYTES){void reader.cancel().catch(()=>{});return reject();}
   chunks.push(value);
  }
 }catch{return Response.json({success:false,error:"Unable to read request body."},{status:400});}
 finally{reader.releaseLock();}
 const body=new Uint8Array(size);let offset=0;
 for(const chunk of chunks){body.set(chunk,offset);offset+=chunk.byteLength;}
 const headers=new Headers(request.headers);headers.delete("content-length");
 return new Request(request.url,{method:request.method,headers,body,signal:request.signal});
}
