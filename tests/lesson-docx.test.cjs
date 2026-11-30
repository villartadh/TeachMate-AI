const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
const ts=require('typescript');
function load(path,deps={}) {
 const exports={};
 const js=ts.transpileModule(fs.readFileSync(path,'utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText;
 vm.runInNewContext(js,{exports,TextEncoder,require:id=>{if(!(id in deps))throw Error(id);return deps[id]}});
 return exports;
}
const {lessonExportDocx}=load('lib/lesson-docx.ts',{'./lesson-plan':load('lib/lesson-plan.ts')});
function fixture(){const plan=Object.fromEntries(['learningCompetency','learnerContext','preLesson','learningExperience','guidedPractice','independentPractice','assessment','assignment','remediation','enrichment'].map(k=>[k,'value-'+k]));plan.objectives=['objective-marker'];plan.materials=['material-marker'];return {gradeLevel:'Grade 5',subject:'Filipino',topic:'Pangngalan',format:'DLL',plan};}
function entries(bytes){const b=Buffer.from(bytes),out={};let p=0;while(b.readUInt32LE(p)===0x04034b50){assert.equal(b.readUInt16LE(p+8),0);const size=b.readUInt32LE(p+18),n=b.readUInt16LE(p+26),extra=b.readUInt16LE(p+28),start=p+30+n+extra;const name=b.subarray(p+30,p+30+n).toString();assert.ok(!Object.hasOwn(out,name));const data=b.subarray(start,start+size);let crc=0xffffffff;for(const x of data){crc^=x;for(let j=0;j<8;j++)crc=(crc>>>1)^((crc&1)?0xedb88320:0)}assert.equal((crc^0xffffffff)>>>0,b.readUInt32LE(p+14));out[name]=data.toString('utf8');p=start+size;}assert.equal(b.readUInt32LE(p),0x02014b50);assert.equal(b.readUInt32LE(b.length-22),0x06054b50);assert.equal(b.readUInt32LE(b.length-6),p);assert.equal(b.readUInt16LE(b.length-12),Object.keys(out).length);return out;}
test('DOCX package contains required parts and valid local CRCs',()=>{const f=fixture(),parts=entries(lessonExportDocx(f));assert.deepEqual(Object.keys(parts).sort(),['[Content_Types].xml','_rels/.rels','word/document.xml'].sort());assert.ok(parts['_rels/.rels'].includes('word/document.xml'));const doc=parts['word/document.xml'];for(const v of Object.values(f.plan).flat())assert.ok(doc.includes(v));for(const k of ['gradeLevel','subject','topic','format'])assert.ok(doc.includes(f[k]));assert.ok(doc.includes('w:w="11906"'))});
test('DOCX preserves Unicode and escapes XML text',()=>{const f=fixture();f.topic='ñ & <tag>';f.plan.assignment='Line 1\nLine 2';const doc=entries(lessonExportDocx(f))['word/document.xml'];assert.ok(doc.includes('ñ &amp; &lt;tag&gt;'));assert.ok(doc.includes('<w:br/>'));assert.ok(!doc.includes('<tag>'))});
test('DOCX rejects invalid lesson',()=>{assert.throws(()=>lessonExportDocx({...fixture(),plan:{}}))});
