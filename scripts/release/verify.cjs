// Offline integrity verification for a trusted, extracted candidate.
// This is not a digital signature or a sandbox for untrusted executable code.
const fs=require('node:fs');
const path=require('node:path');
const {createHash}=require('node:crypto');
const INTEGRITY_ERROR='Package integrity check failed. Re-extract a verified ZIP into a new folder; preserve your backups and private settings.';
const RUNTIME_ERROR='This package requires a compatible Node.js version and matching operating system/architecture.';
const REQUIRED=['server.js','package.json','.next/BUILD_ID','node_modules/next/package.json','start.cjs',
 'verify.cjs','START-TEACHMATE.cmd','VERIFY-TEACHMATE.cmd','start-teachmate.sh','START-HERE.txt'];
const fail=()=>{throw Error(INTEGRITY_ERROR)};
function safePath(name){
 if(typeof name!=='string'||!name||name.length>1024)return false;
 return name.split('/').every(part=>part&&part!=='.'&&part!=='..'&&
  !/[<>:"\\|?*\x00-\x1f\x7f]/.test(part)&&!/[ .]$/.test(part)&&
  !/^(?:con|prn|aux|nul|com[1-9]|lpt[1-9])(?:\.|$)/i.test(part)&&
  !/^\.env/i.test(part)&&!/^\.(?:git|npmrc|netrc)$/i.test(part)&&
  !/\.(?:pem|key|pfx|p12)$/i.test(part));
}
function isObject(value){return !!value&&typeof value==='object'&&!Array.isArray(value)}
function readManifest(root){
 const filename=path.join(root,'package-manifest.json');
 const info=fs.lstatSync(filename);
 if(!info.isFile()||info.isSymbolicLink()||info.size>4*1024*1024)fail();
 const m=JSON.parse(fs.readFileSync(filename,'utf8'));
 if(!isObject(m)||m.schemaVersion!==1||typeof m.sourceCommit!=='string'||!/^[a-f0-9]{40}$/.test(m.sourceCommit)||typeof m.sourceDirty!=='boolean'||
    typeof m.version!=='string'||!/^[0-9]+\.[0-9]+\.[0-9]+(?:[-+][A-Za-z0-9.-]+)?$/.test(m.version)||
    m.minimumNodeMajor!==22||!['linux','win32','darwin'].includes(m.platform)||!['x64','arm64'].includes(m.architecture)||
    typeof m.nodeVersion!=='string'||!/^v[0-9]+\.[0-9]+\.[0-9]+$/.test(m.nodeVersion)||!isObject(m.files))fail();
 return m;
}
function verifyPackage(root){
 let m;
 try{m=readManifest(root)}catch{fail()}
 if(Number(process.versions.node.split('.')[0])<m.minimumNodeMajor||m.platform!==process.platform||m.architecture!==process.arch)
  throw Error(RUNTIME_ERROR);
 try{
  const names=Object.keys(m.files);
  if(names.length>50000||!REQUIRED.every(name=>Object.hasOwn(m.files,name))||
     !names.some(n=>n.startsWith('.next/static/'))||!names.some(n=>n.startsWith('public/')))fail();
  const seen=new Set(),verifiedParents=new Set(),buffer=Buffer.allocUnsafe(64*1024);
  for(const name of names){
   const folded=name.toLowerCase().normalize('NFC');
   if(!safePath(name)||folded==='package-manifest.json'||seen.has(folded))fail();
   seen.add(folded);
   const expected=m.files[name];
   if(!isObject(expected)||Object.keys(expected).sort().join(',')!=='sha256,size'||
      typeof expected.sha256!=='string'||!/^[a-f0-9]{64}$/.test(expected.sha256)||
      !Number.isSafeInteger(expected.size)||expected.size<0)fail();
   const parts=name.split('/');
   let parent=root;
   for(const component of parts.slice(0,-1)){
    parent=path.join(parent,component);
    if(!verifiedParents.has(parent)){
     const info=fs.lstatSync(parent);
     if(!info.isDirectory()||info.isSymbolicLink())fail();
     verifiedParents.add(parent);
    }
   }
   const filepath=path.join(parent,parts.at(-1));
   const info=fs.lstatSync(filepath);
   if(!info.isFile()||info.isSymbolicLink()||info.size!==expected.size)fail();
   const fd=fs.openSync(filepath,'r');
   try{
    const current=fs.fstatSync(fd);
    if(!current.isFile()||current.size!==expected.size)fail();
    const hash=createHash('sha256');let total=0,read;
    while((read=fs.readSync(fd,buffer,0,buffer.length,null))!==0){
     total+=read;
     if(total>expected.size)fail();
     hash.update(buffer.subarray(0,read));
    }
    if(total!==expected.size||hash.digest('hex')!==expected.sha256)fail();
   }finally{fs.closeSync(fd)}
  }
  return m;
 }catch{fail()}
}
module.exports={verifyPackage,INTEGRITY_ERROR,RUNTIME_ERROR};
