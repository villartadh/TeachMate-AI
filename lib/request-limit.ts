export const MAX_GENERATION_BYTES=65536;

// The local server must not accept a public browser hostname (DNS rebinding), even
// if an attacker makes that hostname resolve to loopback. Forwarded host data is
// never a substitute for authentication or proof of network origin.
function isLocalAuthority(authority:string):boolean {
 const match=/^(localhost|127\.0\.0\.1|\[::1\])(?::([0-9]{1,5}))?$/i.exec(authority);
 return !!match && (match[2]===undefined || (Number(match[2])>=1 && Number(match[2])<=65535));
}
// Read incrementally: Content-Length alone is not trustworthy.
export async function boundedGenerationRequest(request:Request,deadlineMs=10000):Promise<Request|Response>{
 // Cross-site browser requests must not reach the provider.
 const crossOrigin=()=>Response.json({success:false,error:"Cross-origin generation is not allowed."},{status:403});
 if(request.headers.get("sec-fetch-site")==="cross-site")return crossOrigin();
 // Network deployment must explicitly enable a trusted authentication boundary.
 if(process.env.TEACHMATE_NETWORK_MODE==="1")
  return Response.json({success:false,error:"Network AI generation is disabled until authenticated deployment is configured."},{status:503});
 const url=new URL(request.url);
 const host=request.headers.get("host");
 const hostHeaders=[host,request.headers.get("x-forwarded-host")];
 if(!isLocalAuthority(url.host) || hostHeaders.some(value=>value!==null&&!isLocalAuthority(value)))
  return Response.json({success:false,error:"AI generation requires a loopback hostname in local mode."},{status:403});
 // Next may normalize 127.0.0.1 to localhost internally. The validated HTTP
 // Host represents the browser-facing authority; never derive it from a proxy.
 const origin=request.headers.get("origin");
 const localOrigin=new URL(url.protocol+"//"+(host??url.host)).origin;
 if(origin!==null&&origin!==localOrigin)return crossOrigin();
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
