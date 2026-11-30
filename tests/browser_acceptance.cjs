const {chromium}=require('playwright');
const assert=require('node:assert/strict');
(async()=>{
 const browser=await chromium.launch({headless:true});
 try{
 const page=await browser.newPage({viewport:{width:390,height:844},acceptDownloads:true});
 for(let i=0;i<60;i++){try{if((await page.request.get('http://127.0.0.1:3100')).ok())break;}catch{}await new Promise(r=>setTimeout(r,1000));}
 await page.goto('http://127.0.0.1:3100');
 await page.getByRole('link',{name:'Create Quiz'}).click();
 await page.getByRole('heading',{name:'Assessment Generator'}).waitFor();
 await page.getByLabel('Topic',{exact:true}).fill('Pangngalan');
 await page.getByLabel('Learning competency').fill('Identify nouns');
 await page.getByLabel('Question count').fill('1');
 await page.route('**/api/generate-assessment',async route=>{assert.equal(route.request().postDataJSON().count,1);await route.fulfill({json:{success:true,assessment:{title:'Quiz',items:[{question:'Alin?',choices:['Bata','Mabilis','Tumakbo','Maganda'],answer:0}]}}});});
 await page.getByRole('button',{name:'Generate assessment'}).click();
 await page.getByRole('heading',{name:'Quiz',exact:true}).waitFor();
 assert.equal(await page.getByRole('button',{name:'Download student copy'}).isEnabled(),false);
 await page.getByRole('button',{name:'Edit assessment'}).click();
 await page.getByLabel('Question text').fill('Alin ang pangngalan?');
 await page.getByRole('button',{name:'Save edits'}).click();
 await page.getByText('Alin ang pangngalan?',{exact:true}).waitFor();
 await page.getByRole('checkbox').check();
 const pending=page.waitForEvent('download');
 await page.getByRole('button',{name:'Download student copy'}).click();
 const download=await pending;
 assert.equal(download.suggestedFilename(),'assessment-student.txt');
 const fs=require('node:fs');const content=fs.readFileSync(await download.path(),'utf8');assert.ok(content.includes('Alin ang pangngalan?'));assert.ok(!content.includes('Answer Key'));
 const teacher=page.waitForEvent('download');await page.getByRole('button',{name:'Download teacher copy'}).click();assert.ok(fs.readFileSync(await (await teacher).path(),'utf8').includes('Answer Key'));
 const word=page.waitForEvent('download');await page.getByRole('button',{name:'Download student Word'}).click();const w=await word;assert.equal(w.suggestedFilename(),'assessment-student.docx');const bytes=fs.readFileSync(await w.path());assert.equal(bytes.readUInt32LE(0),0x04034b50);assert.ok(bytes.includes(Buffer.from('Alin ang pangngalan?')));assert.ok(!bytes.includes(Buffer.from('Answer Key')));
 const teacherWord=page.waitForEvent('download');await page.getByRole('button',{name:'Download teacher Word'}).click();assert.ok(fs.readFileSync(await (await teacherWord).path()).includes(Buffer.from('Answer Key')));
 assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth));
 console.log('PASS mobile assessment generation, editing, review and downloads');
 }finally{await browser.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});
