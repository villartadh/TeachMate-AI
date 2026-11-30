const fs=require('node:fs');
const vm=require('node:vm');
const ts=require('typescript');
const crypto=require('node:crypto');
function load(path,deps={},env={}){
 const js=ts.transpileModule(fs.readFileSync(path,'utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022,esModuleInterop:true}}).outputText;
 const exports={};
 vm.runInNewContext(js,{exports,require:id=>{if(!(id in deps))throw Error(id);return deps[id]},Response,Request,Headers,URL,Buffer,Uint8Array,AbortSignal,setTimeout,clearTimeout,process:{env},console:{error(){}}});
 return exports;
}
const env={TEACHMATE_NETWORK_MODE:'1',TEACHMATE_NETWORK_ADMISSION:'1',TEACHMATE_NETWORK_ORIGIN:'https://teachmate.test',
 TEACHMATE_GATEWAY_HMAC_KEY:crypto.randomBytes(32).toString('hex'),TEACHMATE_NETWORK_REDIS_URL:'redis://127.0.0.1:6379',
 TEACHMATE_NETWORK_NAMESPACE:'test-'+crypto.randomBytes(6).toString('hex')};
const network=load('lib/network-admission.ts',{'node:crypto':crypto,'@redis/client':require('@redis/client')},env);
function signed(body='{}',path='/api/generate-lesson',claims={},key=env.TEACHMATE_GATEWAY_HMAC_KEY){
 const iat=Math.floor(Date.now()/1000);
 const identity={aud:env.TEACHMATE_NETWORK_ORIGIN,sub:'teacher_test',iat,exp:iat+25,nonce:crypto.randomBytes(16).toString('hex'),method:'POST',path,bodySha256:crypto.createHash('sha256').update(body).digest('hex'),...claims};
 const encoded=Buffer.from(JSON.stringify(identity)).toString('base64url');
 return 'v1.'+encoded+'.'+crypto.createHmac('sha256',Buffer.from(key,'hex')).update('v1.'+encoded).digest('hex');
}
function headers(token,extra={}){
 return {host:'teachmate.test','x-forwarded-proto':'https',origin:'https://teachmate.test','content-type':'application/json',...(token?{'x-teachmate-identity':token}:{}),...extra};
}
function request(body='{}',path='/api/generate-lesson',token=signed(body,path),extra={}){
 return new Request('http://127.0.0.1:3100'+path,{method:'POST',body,headers:headers(token,extra)});
}
module.exports={load,env,network,signed,headers,request};
