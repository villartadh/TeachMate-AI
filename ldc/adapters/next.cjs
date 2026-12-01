const fs=require('node:fs');
const path=require('node:path');
const root=path.resolve(__dirname,'../..');
function testFiles(directory){
 return fs.readdirSync(path.join(root,directory),{withFileTypes:true})
  .filter(entry=>entry.isFile()&&entry.name.endsWith('.test.cjs'))
  .map(entry=>directory+'/'+entry.name).sort();
}
function steps(mode){
 const tests=testFiles('tests');
 const applicationTests=tests.filter(file=>file!=='tests/ldc.test.cjs');
 const ldcTests=[...tests.filter(file=>file==='tests/ldc.test.cjs'),...testFiles('ldc')];
 if(!applicationTests.length||!ldcTests.length)throw Error('Missing regression suites');
 const list=[{name:'api-regression',args:['--test',...applicationTests]},{name:'ldc-regression',args:['--test',...ldcTests]}];
 if(mode==='full') for(const [name,required,...args] of [['typecheck','node_modules/typescript/bin/tsc','--noEmit'],['lint','node_modules/eslint/bin/eslint.js','.'],['build','node_modules/next/dist/bin/next','build']]) list.push({name,required,args:[required,...args]});
 return list;
}
module.exports={steps};
