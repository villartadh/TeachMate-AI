// This boundary is server-only. A trusted authenticated gateway must sign each
// request. Browser-supplied identities, forwarding headers and IPs are not auth.
import { createHash, createHmac, timingSafeEqual } from "node:crypto";
import { createClient } from "@redis/client";

const ROUTES = new Set(["/api/generate-lesson", "/api/generate-assessment", "/api/generate-reviewer", "/api/generate-worksheet", "/api/generate-rubric"]);
const IDENTITY_HEADER = "x-teachmate-identity";
const LEASE_MS = 180_000; // bounded body read + provider timeout + recovery margin
type Env = Record<string, string | undefined>;
type Limits = {userMinute:number; globalMinute:number; userDay:number; globalDay:number; userConcurrent:number; globalConcurrent:number};
export type NetworkConfig = {origin:URL; secret:Buffer; redisUrl:string; namespace:string; limits:Limits};
export type Identity = {aud:string; sub:string; iat:number; exp:number; nonce:string; method:"POST"; path:string; bodySha256:string};
type Decision = {status:"admitted"} | {status:"replay"} | {status:"limited"; retryAfter:number};
type AdmissionStore = {
  acquire(config:NetworkConfig, identity:Identity):Promise<Decision>;
  release(config:NetworkConfig, identity:Identity):Promise<void>;
};
type Accepted = {verifyBody(request:Request):Promise<boolean>; release():Promise<void>};

function positiveInteger(value:string|undefined, fallback:number, max:number):number {
  if(value===undefined)return fallback;
  if(!/^[1-9][0-9]*$/.test(value)||Number(value)>max)throw new Error("Invalid admission policy");
  return Number(value);
}
export function readNetworkConfig(env:Env):NetworkConfig|null {
  try {
    if(env.TEACHMATE_NETWORK_MODE!=="1" || env.TEACHMATE_NETWORK_ADMISSION!=="1")return null;
    const origin=new URL(env.TEACHMATE_NETWORK_ORIGIN||"");
    if(origin.protocol!=="https:"||origin.origin!==env.TEACHMATE_NETWORK_ORIGIN||origin.username||origin.password)return null;
    const rawSecret=env.TEACHMATE_GATEWAY_HMAC_KEY||"";
    if(!/^[0-9a-f]{64}$/i.test(rawSecret))return null;
    const redisUrl=env.TEACHMATE_NETWORK_REDIS_URL||"";
    const redis=new URL(redisUrl);
    // Remote Redis must use TLS and authenticated access. Plain Redis is restricted
    // to explicit loopback for trusted local infrastructure/test use only.
    const local=["127.0.0.1","localhost","[::1]"].includes(redis.hostname);
    if((redis.protocol!=="rediss:"&&!(redis.protocol==="redis:"&&local))||
       (redis.protocol==="rediss:"&&!redis.password)||redis.search||redis.hash||!redis.hostname||!/^\/(?:[0-9]+)?$/.test(redis.pathname||"/"))return null;
    const namespace=env.TEACHMATE_NETWORK_NAMESPACE||"";
    if(!/^[A-Za-z0-9_-]{1,32}$/.test(namespace))return null;
    const limits={
      userMinute:positiveInteger(env.TEACHMATE_USER_REQUESTS_MINUTE,3,60),
      globalMinute:positiveInteger(env.TEACHMATE_GLOBAL_REQUESTS_MINUTE,15,600),
      userDay:positiveInteger(env.TEACHMATE_USER_REQUESTS_DAY,20,1000),
      globalDay:positiveInteger(env.TEACHMATE_GLOBAL_REQUESTS_DAY,100,10000),
      userConcurrent:positiveInteger(env.TEACHMATE_USER_CONCURRENT,1,8),
      globalConcurrent:positiveInteger(env.TEACHMATE_GLOBAL_CONCURRENT,2,32),
    };
    if(limits.userMinute>limits.globalMinute||limits.userDay>limits.globalDay||
       limits.userConcurrent>limits.globalConcurrent||limits.userMinute>limits.userDay||
       limits.globalMinute>limits.globalDay)return null;
    return {origin,secret:Buffer.from(rawSecret,"hex"),redisUrl,namespace,limits};
  }catch{return null;}
}

function deny(status:number,error:string, retryAfter?:number){
  return Response.json({success:false,error},{status,headers:retryAfter?{"Retry-After":String(retryAfter)}:undefined});
}
const unauthorized=()=>deny(401,"Authenticated gateway identity required.");
const unavailable=()=>deny(503,"Network AI generation is unavailable.");

export function verifyGatewayIdentity(request:Request, config:NetworkConfig, now=Math.floor(Date.now()/1000)):Identity|Response {
  const url=new URL(request.url);
  const host=request.headers.get("host");
  const forwarded=request.headers.get("x-forwarded-host");
  const forwardedProto=request.headers.get("x-forwarded-proto");
  const origin=request.headers.get("origin");
  if(request.headers.get("sec-fetch-site")==="cross-site"||
     host?.toLowerCase()!==config.origin.host||
     (forwarded!==null&&forwarded.toLowerCase()!==config.origin.host)||
     (forwardedProto!==null&&forwardedProto!=="https")||
     (origin!==null&&origin!==config.origin.origin))return deny(403,"Network request origin is not allowed.");
  if(request.method!=="POST"||!ROUTES.has(url.pathname)||url.search)return unauthorized();
  const token=request.headers.get(IDENTITY_HEADER)||"";
  if(token.length>2048)return unauthorized();
  const match=/^v1\.([A-Za-z0-9_-]{1,1400})\.([0-9a-f]{64})$/.exec(token);
  if(!match)return unauthorized();
  const [, encoded, mac]=match;
  const expected=createHmac("sha256",config.secret).update("v1."+encoded).digest();
  if(!timingSafeEqual(expected,Buffer.from(mac,"hex")))return unauthorized();
  try{
    const bytes=Buffer.from(encoded,"base64url");
    if(bytes.toString("base64url")!==encoded)return unauthorized();
    const id=JSON.parse(bytes.toString("utf8")) as Identity;
    if(!id||typeof id!=="object"||Array.isArray(id)||
       Object.keys(id).sort().join(",")!=="aud,bodySha256,exp,iat,method,nonce,path,sub"||id.aud!==config.origin.origin||
       typeof id.sub!=="string"||!/^[A-Za-z0-9_-]{1,128}$/.test(id.sub)||
       typeof id.nonce!=="string"||!/^[0-9a-f]{32}$/.test(id.nonce)||
       typeof id.bodySha256!=="string"||!/^[0-9a-f]{64}$/.test(id.bodySha256)||
       !Number.isSafeInteger(id.iat)||!Number.isSafeInteger(id.exp)||
       id.iat>now+5||id.exp<=now||id.exp<=id.iat||id.exp-id.iat>30||
       id.method!==request.method||id.path!==url.pathname)return unauthorized();
    return id;
  }catch{return unauthorized();}
}

// One atomic Redis operation uses the store's UTC clock and stable counters.
// All keys share a deployment namespace; raw user IDs never enter Redis.
const ACQUIRE = `
local clock=redis.call('TIME')
local now=tonumber(clock[1])
local nowms=now*1000+math.floor(tonumber(clock[2])/1000)
if not redis.call('SET',KEYS[1],'1','NX','EX',90) then return {-1,0} end
local function count(key,bucket)
 if redis.call('HGET',key,'bucket')==tostring(bucket) then
  return tonumber(redis.call('HGET',key,'count') or '0')
 end
 return 0
end
local minute=math.floor(now/60)
local day=math.floor(now/86400)
local buckets={minute,minute,day,day}
local windows={60,60,86400,86400}
local counts={}
for i=1,4 do
 counts[i]=count(KEYS[i+1],buckets[i])
 if counts[i]>=tonumber(ARGV[i]) then return {0,windows[i]-(now%windows[i])} end
end
redis.call('ZREMRANGEBYSCORE',KEYS[6],'-inf',nowms)
redis.call('ZREMRANGEBYSCORE',KEYS[7],'-inf',nowms)
if redis.call('ZCARD',KEYS[6])>=tonumber(ARGV[5]) or redis.call('ZCARD',KEYS[7])>=tonumber(ARGV[6]) then return {0,5} end
for i=1,4 do
 redis.call('HSET',KEYS[i+1],'bucket',buckets[i],'count',counts[i]+1)
 redis.call('EXPIRE',KEYS[i+1],windows[i]*2)
end
local expires=nowms+tonumber(ARGV[7])
redis.call('ZADD',KEYS[6],expires,ARGV[8])
redis.call('ZADD',KEYS[7],expires,ARGV[8])
redis.call('PEXPIRE',KEYS[6],tonumber(ARGV[7])+1000)
redis.call('PEXPIRE',KEYS[7],tonumber(ARGV[7])+1000)
return {1,0}
`;
const RELEASE = "return redis.call('ZREM',KEYS[1],ARGV[1])+redis.call('ZREM',KEYS[2],ARGV[1])";

function keys(config:NetworkConfig,identity:Identity){
  const base="teachmate:{"+config.namespace+"}:";
  const user=createHash("sha256").update(identity.sub).digest("hex");
  return [base+"nonce:"+identity.nonce,base+"user:"+user+":minute",base+"global:minute",
    base+"user:"+user+":day",base+"global:day",base+"user:"+user+":active",base+"global:active"];
}
async function redisCommand(config:NetworkConfig, script:string, keys:string[], args:string[]):Promise<unknown>{
  const client=createClient({url:config.redisUrl,disableOfflineQueue:true,
    socket:{connectTimeout:1500,socketTimeout:2500,reconnectStrategy:false}});
  // Error messages can contain endpoint details; never print them.
  client.on("error",()=>{});
  let timer:ReturnType<typeof setTimeout>|undefined;
  try{
    await Promise.race([client.connect(),new Promise<never>((_,reject)=>{
      timer=setTimeout(()=>reject(new Error("Redis connection deadline")),2500);
    })]);
    return await client.withAbortSignal(AbortSignal.timeout(2500)).eval(script,{keys,arguments:args});
  }finally{
    clearTimeout(timer);
    if(client.isOpen)client.destroy();
  }
}
export const redisAdmissionStore:AdmissionStore={
  async acquire(config,identity){
    const l=config.limits;
    const result=await redisCommand(config,ACQUIRE,keys(config,identity),
      [l.userMinute,l.globalMinute,l.userDay,l.globalDay,l.userConcurrent,l.globalConcurrent,LEASE_MS,identity.nonce].map(String));
    if(!Array.isArray(result)||result.length!==2)throw new Error("Unexpected admission result");
    if(result[0]===1&&result[1]===0)return {status:"admitted"};
    if(result[0]===-1&&result[1]===0)return {status:"replay"};
    if(result[0]===0&&Number.isSafeInteger(result[1])&&result[1]>0&&result[1]<=86400)
      return {status:"limited",retryAfter:result[1]};
    throw new Error("Unexpected admission result");
  },
  async release(config,identity){
    await redisCommand(config,RELEASE,keys(config,identity).slice(5),[identity.nonce]);
  }
};

export async function admitNetworkGeneration(request:Request,env:Env=process.env,store:AdmissionStore=redisAdmissionStore):Promise<Accepted|Response>{
  const config=readNetworkConfig(env);
  if(!config)return unavailable();
  const identity=verifyGatewayIdentity(request,config);
  if(identity instanceof Response)return identity;
  let result:Decision;
  try{result=await store.acquire(config,identity);}catch{return unavailable();}
  if(!result||typeof result!=="object")return unavailable();
  if(result.status==="replay")return unauthorized();
  if(result.status==="limited")return Number.isSafeInteger(result.retryAfter)&&result.retryAfter>0&&result.retryAfter<=86400
    ?deny(429,"AI generation allowance is currently exhausted.",result.retryAfter):unavailable();
  if(result.status!=="admitted")return unavailable();
  let released=false;
  return {
    async verifyBody(bounded){
      try{
        const digest=createHash("sha256").update(Buffer.from(await bounded.clone().arrayBuffer())).digest("hex");
        return timingSafeEqual(Buffer.from(digest,"hex"),Buffer.from(identity.bodySha256,"hex"));
      }catch{return false;}
    },
    async release(){
      if(released)return;
      released=true;
      // On uncertain store failure the lease expires automatically.
      try{await store.release(config,identity);}catch{}
    }
  };
}
