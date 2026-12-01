const {chromium}=require('playwright');
const assert=require('node:assert/strict');
const {spawnSync}=require('node:child_process');
function validateWord(path){
 const r=spawnSync('python3',['-c',`import sys,zipfile,xml.etree.ElementTree as E
with zipfile.ZipFile(sys.argv[1]) as z:
 assert z.testzip() is None
 assert set(z.namelist()) == {'[Content_Types].xml','_rels/.rels','word/document.xml'}
 for n in z.namelist(): E.fromstring(z.read(n))
 ns={'w':'http://schemas.openxmlformats.org/wordprocessingml/2006/main'}
 s=E.fromstring(z.read('word/document.xml')).find('.//w:pgSz',ns)
 assert s.get('{'+ns['w']+'}w')=='11906'
 assert s.get('{'+ns['w']+'}h')=='16838'
`,path],{encoding:'utf8',timeout:10000});assert.equal(r.status,0,r.stderr||String(r.error||'DOCX validation failed'));
}

async function navigate(page,url,options){
 const acceptExit=async dialog=>{
  if(dialog.type()==='beforeunload')await dialog.accept();
  else await dialog.dismiss();
 };
 page.on('dialog',acceptExit);
 try{return await page.goto(url,options);}
 finally{page.off('dialog',acceptExit);}
}
const exitWarning=page=>page.evaluate(()=>!window.dispatchEvent(new Event('beforeunload',{cancelable:true})));

(async()=>{
 const browser=await chromium.launch({headless:true});
 try{
 // Real local-file browser refresh; the production gate uses the same writer.
 const progressFs=require('node:fs'),progressPath=require('node:path'),progressOs=require('node:os');
 const {pathToFileURL}=require('node:url'),{randomUUID}=require('node:crypto');
 const {writeProgress}=require('../ldc/progress.cjs');
 const progressRoot=progressFs.mkdtempSync(progressPath.join(progressOs.tmpdir(),'tm-browser-progress-'));
 const progressSession={sessionId:randomUUID(),version:progressFs.readFileSync(progressPath.join(__dirname,'../VERSION'),'utf8').trim(),mode:'targeted'};
 const progressStates=(first,second)=>[{name:'api-regression',status:first},{name:'ldc-regression',status:second}];
 const diagnostic=await browser.newPage({viewport:{width:320,height:640}});
 try{
  writeProgress(progressRoot,progressSession,progressStates('RUNNING','PENDING'));
  await diagnostic.goto(pathToFileURL(progressPath.join(progressRoot,progressSession.sessionId,'progress.html')).href);
  await diagnostic.getByText('0 of 2 checks completed',{exact:false}).waitFor();
  writeProgress(progressRoot,progressSession,progressStates('PASS','RUNNING'));
  await diagnostic.getByText('1 of 2 checks completed',{exact:false}).waitFor({timeout:6000});
  assert.ok(await diagnostic.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth));
  writeProgress(progressRoot,progressSession,progressStates('PASS','PASS'),'PASS');
  await diagnostic.getByText('2 of 2 checks completed',{exact:false}).waitFor({timeout:6000});
  assert.equal(await diagnostic.locator('meta[http-equiv="refresh"]').count(),0);
  assert.ok(await diagnostic.getByText('Release readiness: NOT ESTABLISHED',{exact:false}).isVisible());
  console.log('PASS real local file diagnostic progress auto-refresh and final stop');
 }finally{await diagnostic.close();progressFs.rmSync(progressRoot,{recursive:true,force:true});}
 const page=await browser.newPage({viewport:{width:390,height:844},acceptDownloads:true});
 for(let i=0;i<60;i++){try{if((await page.request.get('http://127.0.0.1:3100')).ok())break;}catch{}await new Promise(r=>setTimeout(r,1000));}
 await navigate(page,'http://127.0.0.1:3100');
 assert.equal(await page.title(),'TeachMate AI');
 // Verify real browser-to-server origin handling before any mock provider routes.
 // Invalid input cannot trigger a paid provider call.
 const boundary=await page.evaluate(async()=>{
  const results=[];
  for(const kind of ['lesson','assessment','worksheet','reviewer','rubric']){
   const reply=await fetch('/api/generate-'+kind,{method:'POST',headers:{'Content-Type':'application/json'},body:'{}'});
   results.push({kind,status:reply.status,success:(await reply.json()).success});
  }
  return results;
 });
 assert.deepEqual(boundary,['lesson','assessment','worksheet','reviewer','rubric'].map(kind=>({kind,status:400,success:false})));
 console.log('PASS real browser loopback API boundary');
 assert.ok(await page.getByRole('link',{name:'Lesson Library',exact:true}).isVisible());
 assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth));
 // Verify all six workspace destinations, compact layouts and keyboard navigation.
 const workspace=await browser.newPage({viewport:{width:320,height:844}});
 try{
  const destinations=[['Create Lesson','/lesson-planner'],['Create Worksheet','/worksheet'],['Create Quiz','/assessment'],['Create Reviewer','/reviewer'],['Create Rubric','/rubric'],['Open saved lessons','/lesson-library']];
  await workspace.goto('http://127.0.0.1:3100',{waitUntil:'networkidle'});
  assert.equal(await workspace.getByRole('article').count(),6);
  for(const name of ['Manual authoring','AI-assisted authoring','Keep your work safe'])assert.ok(await workspace.getByRole('heading',{name,exact:true}).isVisible());
  for(const width of [320,390,768,1366]){
   await workspace.setViewportSize({width,height:844});
   assert.ok(await workspace.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth),'workspace overflow at '+width);
   for(const [name,route] of destinations){const link=workspace.getByRole('link',{name,exact:true});assert.equal(await link.getAttribute('href'),route);assert.ok((await link.boundingBox()).height>=44,'short touch target '+name);}
  }
  await workspace.keyboard.press('Tab');
  assert.equal(await workspace.evaluate(()=>document.activeElement?.textContent?.trim()),'Lesson Library');
  for(const [name,route] of destinations){
   await workspace.getByRole('link',{name,exact:true}).click();
   await workspace.waitForURL('**'+route);
   const back=workspace.getByRole('link',{name:'Dashboard',exact:true});
   await back.click();await workspace.waitForURL('http://127.0.0.1:3100/');
   await workspace.getByRole('heading',{name:'Teaching tools',exact:true}).waitFor();
  }
  console.log('PASS workspace all routes, direct return navigation, keyboard and responsive touch targets');
 }finally{await workspace.close();}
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
 await page.getByRole('combobox',{name:'Language',exact:true}).selectOption('English');
 const pending=page.waitForEvent('download');
 await page.getByRole('button',{name:'Download student copy'}).click();
 const download=await pending;
 assert.equal(download.suggestedFilename(),'assessment-student.txt');
 const fs=require('node:fs');const content=fs.readFileSync(await download.path(),'utf8');assert.ok(content.includes('Alin ang pangngalan?'));assert.ok(content.includes('Pangalan:'));assert.ok(content.includes('Piliin ang tamang sagot.'));assert.ok(!content.includes('Susi sa Pagwawasto'));
 const teacher=page.waitForEvent('download');await page.getByRole('button',{name:'Download teacher copy'}).click();assert.ok(fs.readFileSync(await (await teacher).path(),'utf8').includes('Susi sa Pagwawasto'));
 const word=page.waitForEvent('download');await page.getByRole('button',{name:'Download student Word'}).click();const w=await word;assert.equal(w.suggestedFilename(),'assessment-student.docx');await w.path();validateWord(await w.path());const bytes=fs.readFileSync(await w.path());assert.equal(bytes.readUInt32LE(0),0x04034b50);assert.ok(bytes.includes(Buffer.from('Alin ang pangngalan?')));assert.ok(!bytes.includes(Buffer.from('Susi sa Pagwawasto')));
 const teacherWord=page.waitForEvent('download');await page.getByRole('button',{name:'Download teacher Word'}).click();const twPath=await (await teacherWord).path();validateWord(twPath);assert.ok(fs.readFileSync(twPath).includes(Buffer.from('Susi sa Pagwawasto')));
 assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth));
 // A failed replacement must retain reviewed material and its export permission.
 await page.route('**/api/generate-assessment',r=>r.fulfill({status:503,json:{success:false,error:'Synthetic assessment provider failure'}}),{times:1});
 page.once('dialog',d=>d.accept());
 await page.getByRole('button',{name:'Generate assessment'}).click();
 await page.getByText('Synthetic assessment provider failure',{exact:true}).waitFor();
 assert.ok(await page.getByRole('checkbox').isChecked());
 assert.ok(await page.getByRole('button',{name:'Download student Word'}).isEnabled());
 assert.ok(await page.getByText('Alin ang pangngalan?',{exact:true}).isVisible());
 console.log('PASS reviewed assessment preserved after failed replacement');
 console.log('PASS mobile assessment generation, editing, review and downloads');
 const desktop=await browser.newPage({viewport:{width:1366,height:768},acceptDownloads:true});
 const fixture={learningCompetency:'Identify nouns',objectives:['Identify nouns'],learnerContext:'Grade 5 learners',materials:['Paper'],preLesson:'Review',learningExperience:'Discuss nouns',guidedPractice:'Examples',independentPractice:'Exercises',assessment:'Quiz',assignment:'Homework',remediation:'Review examples',enrichment:'More examples'};
 await desktop.route('**/api/generate-lesson',route=>route.fulfill({json:{success:true,lessonPlan:fixture}}));
 await desktop.goto('http://127.0.0.1:3100/lesson-planner');
 for(const name of ['Grade Level','Subject','Topic','Learning Competency','Lesson Plan Format'])assert.ok(await desktop.getByLabel(name,{exact:true}).isVisible());
 const selects=desktop.locator('form select');
 // Select the first available non-placeholder option in each control.
 for(let i=0;i<3;i++){const select=selects.nth(i);const values=await select.locator('option').evaluateAll(options=>options.map(o=>o.value).filter(Boolean));assert.ok(values.length);await select.selectOption(values[0]);}
 await desktop.getByPlaceholder('Example: Pang-abay').fill('Nouns browser fixture');
 await desktop.getByPlaceholder('Enter the learning competency...').fill('Identify nouns');
 await desktop.getByRole('button',{name:'Generate Lesson Plan'}).click();
 await desktop.getByRole('heading',{name:'Generated Lesson Plan'}).waitFor();
 await desktop.getByRole('button',{name:'Save to Lesson Library'}).click();
 await desktop.getByText('Lesson saved to this browser.',{exact:true}).waitFor();
 await desktop.getByRole('link',{name:'Lesson Library'}).click();
 await desktop.getByRole('button',{name:'Load saved lessons'}).click();
 await desktop.getByRole('heading',{name:'Nouns browser fixture'}).waitFor();
 const htmlPending=desktop.waitForEvent('download');await desktop.getByRole('button',{name:'Download printable HTML'}).click();assert.ok(fs.readFileSync(await (await htmlPending).path(),'utf8').includes('Nouns browser fixture'));
 const docPending=desktop.waitForEvent('download');await desktop.getByRole('button',{name:'Download Word',exact:true}).click();assert.equal(fs.readFileSync(await (await docPending).path()).readUInt32LE(0),0x04034b50);
 const backupPending=desktop.waitForEvent('download');await desktop.getByRole('button',{name:'Download backup'}).click();const backup=await backupPending;const backupPath=await backup.path();
 await desktop.getByRole('button',{name:'Duplicate',exact:true}).click();await desktop.locator('article').nth(1).waitFor();
 desktop.once('dialog',d=>d.accept());await desktop.getByRole('button',{name:'Delete',exact:true}).first().click();await desktop.locator('article').nth(1).waitFor({state:'detached'});
 desktop.once('dialog',d=>d.accept());await desktop.getByLabel('Import backup').setInputFiles({name:'backup.json',mimeType:'application/json',buffer:fs.readFileSync(backupPath)});
 await desktop.getByRole('link',{name:'Open in planner'}).first().click();
 await desktop.getByRole('button',{name:'Open selected saved lesson'}).click();
 await desktop.getByRole('heading',{name:'Saved Lesson Plan'}).waitFor();
 await desktop.getByRole('button',{name:'Update saved lesson'}).waitFor();
 console.log('PASS desktop lesson generation, library, exports, backup and reopen');
 // Loaded planner works offline for both formats; existing library schema stays intact.
 const offlineLesson=await browser.newPage({viewport:{width:320,height:844},acceptDownloads:true});
 let lessonRequests=0;
 await offlineLesson.route('**/api/generate-*',route=>{lessonRequests++;return route.abort()});
 const lessonRecords=()=>offlineLesson.evaluate(()=>JSON.parse(localStorage.getItem('teachmate.lessons.v1')||'[]'));
 const fillLessonForm=async(format,topic)=>{
  await offlineLesson.getByLabel('Grade Level',{exact:true}).selectOption('Grade 5');
  await offlineLesson.getByLabel('Subject',{exact:true}).selectOption('Filipino');
  await offlineLesson.getByLabel('Topic',{exact:true}).fill(topic);
  await offlineLesson.getByLabel('Learning Competency',{exact:true}).fill('Identify pangngalan');
  await offlineLesson.getByLabel('Lesson Plan Format').selectOption(format);
 };
 const editFields=['Learner Context','Pre-Lesson Activity','Learning Experience','Guided Practice','Independent Practice','Assessment','Assignment','Remediation','Enrichment'];
 const fillManualPlan=async(format)=>{
  await offlineLesson.getByLabel('Objective 1',{exact:true}).fill('Identify nouns');
  await offlineLesson.getByRole('button',{name:'Add objective',exact:true}).click();
  await offlineLesson.getByLabel('Objective 2',{exact:true}).fill('Classify nouns');
  await offlineLesson.getByRole('button',{name:'Add objective',exact:true}).click();
  await offlineLesson.getByRole('button',{name:'Remove objective 3',exact:true}).click();
  await offlineLesson.getByLabel('Material 1',{exact:true}).fill('Paper and pencil');
  await offlineLesson.getByRole('button',{name:'Add material',exact:true}).click();
  await offlineLesson.getByLabel('Material 2',{exact:true}).fill('Flash cards');
  for(const label of editFields)await offlineLesson.getByLabel('Edit '+label,{exact:true}).fill(format+' '+label+' teacher-authored');
 };
 const manuallyDownload=async(name,filename,fragment)=>{
  const pending=offlineLesson.waitForEvent('download');await offlineLesson.getByRole('button',{name,exact:true}).click();
  const file=await pending;assert.equal(file.suggestedFilename(),filename);const path=await file.path();
  if(filename.endsWith('.docx'))validateWord(path);
  assert.ok(fs.readFileSync(path).includes(Buffer.from(fragment)));
 };
 await navigate(offlineLesson,'http://127.0.0.1:3100/lesson-planner',{waitUntil:'networkidle'});
 await offlineLesson.context().setOffline(true);
 assert.equal(await exitWarning(offlineLesson),false);
 await offlineLesson.getByRole('button',{name:'Create blank lesson'}).click();assert.ok(await offlineLesson.locator('main').getByRole('alert').isVisible());assert.equal((await lessonRecords()).length,0);
 for(const format of ['ILAW','DLL']){
  await fillLessonForm(format,'Manual '+format+' fixture');
  await offlineLesson.getByRole('button',{name:'Create blank lesson'}).click();
  await offlineLesson.getByRole('heading',{name:'Manual Lesson Plan'}).waitFor();
  assert.equal(await exitWarning(offlineLesson),true);
  assert.equal(await offlineLesson.getByLabel('Edit Learning Competency',{exact:true}).inputValue(),'Identify pangngalan');
  assert.equal(await offlineLesson.getByLabel('Edit Assessment',{exact:true}).inputValue(),'');
  assert.equal(await offlineLesson.getByRole('button',{name:'Save to Lesson Library'}).count(),0);
  assert.equal(await offlineLesson.getByRole('button',{name:'Download Word',exact:true}).count(),0);
  await offlineLesson.getByRole('button',{name:'Save Changes',exact:true}).click();
  assert.match(await offlineLesson.locator('main').getByRole('alert').innerText(),/Learning Objectives/);
  if(format==='ILAW'){
   await offlineLesson.getByRole('button',{name:'Cancel',exact:true}).click();
   assert.equal(await offlineLesson.getByRole('heading',{name:'Manual Lesson Plan'}).count(),0);
   assert.equal((await lessonRecords()).length,0);
   await offlineLesson.getByRole('button',{name:'Create blank lesson'}).click();
  }
  await fillManualPlan(format);
  assert.ok(await offlineLesson.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth),'manual lesson mobile overflow');
  await offlineLesson.getByRole('button',{name:'Save Changes',exact:true}).click();
  assert.equal((await lessonRecords()).length,format==='ILAW'?0:1);
  await manuallyDownload('Download Word','teachmate-lesson.docx',format+' Assessment teacher-authored');
  await manuallyDownload('Download printable HTML','teachmate-lesson.html',format+' Assessment teacher-authored');
  await offlineLesson.getByRole('button',{name:'Save to Lesson Library'}).click();
  await offlineLesson.getByText('Lesson saved to this browser.',{exact:true}).waitFor();
  assert.equal(await exitWarning(offlineLesson),false);
  const records=await lessonRecords();assert.equal(records.length,format==='ILAW'?1:2);
  assert.equal(records.at(-1).format,format);assert.equal(records.at(-1).plan.objectives.length,2);
 }
 const savedManual=(await lessonRecords())[1];
 await offlineLesson.context().setOffline(false);
 await navigate(offlineLesson,'http://127.0.0.1:3100/lesson-planner?lesson='+encodeURIComponent(savedManual.id),{waitUntil:'networkidle'});
 await offlineLesson.context().setOffline(true);
 await offlineLesson.getByRole('button',{name:'Open selected saved lesson'}).click();
 await offlineLesson.getByRole('heading',{name:'Saved Lesson Plan'}).waitFor();
 await offlineLesson.getByRole('button',{name:'Edit Lesson Plan'}).click();
 await offlineLesson.getByLabel('Edit Assessment',{exact:true}).fill('');
 await offlineLesson.getByRole('button',{name:'Save Changes',exact:true}).click();assert.match(await offlineLesson.locator('main').getByRole('alert').innerText(),/Assessment/);
 assert.equal((await lessonRecords())[1].plan.assessment,savedManual.plan.assessment);
 await offlineLesson.getByLabel('Edit Assessment',{exact:true}).fill('Revised teacher-owned assessment');
 await offlineLesson.getByRole('button',{name:'Save Changes',exact:true}).click();
 // Dashboard navigation must not discard unsaved manual lesson edits.
 let departureDialog=false;
 offlineLesson.once('dialog',async d=>{departureDialog=true;assert.match(d.message(),/Unsaved changes/);await d.dismiss();});
 await offlineLesson.getByRole('link',{name:'Dashboard',exact:true}).click();
 assert.ok(departureDialog);assert.match(offlineLesson.url(),/lesson-planner/);
 await offlineLesson.getByText('Revised teacher-owned assessment',{exact:true}).waitFor();
 // Decline a replacement without discarding the committed but unsaved edits.
 offlineLesson.once('dialog',d=>d.dismiss());
 await offlineLesson.getByRole('button',{name:'Create blank lesson'}).click();
 await offlineLesson.getByText('Revised teacher-owned assessment',{exact:true}).waitFor();
 await offlineLesson.getByRole('button',{name:'Update saved lesson'}).click();
 const updatedManual=await lessonRecords();assert.equal(updatedManual.length,2);assert.equal(updatedManual[1].id,savedManual.id);assert.equal(updatedManual[1].createdAt,savedManual.createdAt);assert.equal(updatedManual[1].plan.assessment,'Revised teacher-owned assessment');
 await manuallyDownload('Download Word','teachmate-lesson.docx','Revised teacher-owned assessment');
 await manuallyDownload('Download printable HTML','teachmate-lesson.html','Revised teacher-owned assessment');
 assert.equal(lessonRequests,0);
 console.log('PASS manual ILAW/DLL offline authoring, list editing, validation, export, save, reopen and update without generation requests');
 await offlineLesson.close();

 await navigate(page,'http://127.0.0.1:3100');await page.getByRole('link',{name:'Create Worksheet'}).click();
 await page.getByLabel('Topic',{exact:true}).fill('Pangngalan');await page.getByLabel('Learning competency').fill('Identify nouns');await page.getByLabel('Activity count').fill('1');
 await page.route('**/api/generate-worksheet',route=>route.fulfill({json:{success:true,worksheet:{title:'Worksheet',instructions:'Sagutin.',items:[{activity:'Magbigay ng pangngalan.',answer:'Bata'}]}}}));
 await page.getByRole('button',{name:'Generate worksheet'}).click();await page.getByRole('heading',{name:'Review worksheet'}).waitFor();
 await page.getByLabel('Activity text').fill('Magbigay ng dalawang pangngalan.');await page.getByLabel('Expected answer').fill('Bata at guro');
 assert.equal(await page.getByRole('button',{name:'Download student Word'}).isEnabled(),false);await page.getByRole('checkbox').check();
 await page.getByRole('combobox',{name:'Language',exact:true}).selectOption('English');
 const ws=page.waitForEvent('download');await page.getByRole('button',{name:'Download student Word'}).click();const wsPath=await (await ws).path();validateWord(wsPath);const wsBytes=fs.readFileSync(wsPath);assert.ok(wsBytes.includes(Buffer.from('Magbigay ng dalawang pangngalan.')));assert.ok(!wsBytes.includes(Buffer.from('Bata at guro')));assert.ok(wsBytes.includes(Buffer.from('Pangalan:')));assert.ok(!wsBytes.includes(Buffer.from('Susi sa Pagwawasto')));
 const wt=page.waitForEvent('download');await page.getByRole('button',{name:'Download teacher Word'}).click();const wtPath=await (await wt).path();validateWord(wtPath);const wtBytes=fs.readFileSync(wtPath);assert.ok(wtBytes.includes(Buffer.from('Bata at guro')));assert.ok(wtBytes.includes(Buffer.from('Susi sa Pagwawasto')));
 await page.getByLabel('Expected answer').fill('');assert.equal(await page.getByRole('button',{name:'Download teacher Word'}).isEnabled(),false);
 console.log('PASS worksheet editing, review and Word exports');
 await navigate(page,'http://127.0.0.1:3100');await page.getByRole('link',{name:'Create Reviewer'}).click();
 await page.getByLabel('Topic',{exact:true}).fill('Pangngalan');await page.getByLabel('Learning competency').fill('Identify nouns');await page.getByLabel('Concept count').fill('1');
 await page.route('**/api/generate-reviewer',route=>route.fulfill({json:{success:true,reviewer:{title:'Reviewer',overview:'Mga pangngalan',items:[{concept:'Pangngalan',explanation:'Ngalan ng tao.'}]}}}));
 await page.getByRole('button',{name:'Generate reviewer'}).click();await page.getByRole('heading',{name:'Review reviewer'}).waitFor();
 await page.getByRole('textbox',{name:'Explanation',exact:true}).fill('Ngalan ng tao, bagay o lugar.');
 assert.equal(await page.getByRole('button',{name:'Download reviewer Word'}).isEnabled(),false);await page.getByRole('checkbox').check();
 const rv=page.waitForEvent('download');await page.getByRole('button',{name:'Download reviewer Word'}).click();const rvPath=await (await rv).path();validateWord(rvPath);assert.ok(fs.readFileSync(rvPath).includes(Buffer.from('Ngalan ng tao, bagay o lugar.')));
 await page.getByRole('textbox',{name:'Explanation',exact:true}).fill('');assert.equal(await page.getByRole('button',{name:'Download reviewer Word'}).isEnabled(),false);
 console.log('PASS reviewer editing, review and Word export');
 await navigate(page,'http://127.0.0.1:3100');await page.getByRole('link',{name:'Create Rubric'}).click();
 await page.getByRole('heading',{name:'Rubric Creator'}).waitFor();
 await page.getByLabel('Topic',{exact:true}).fill('Oral presentation');await page.getByLabel('Learning competency').fill('Speak clearly');await page.getByLabel('Performance task').fill('Present examples of nouns');await page.getByLabel('Criterion count').fill('2');
 const rubricExport=page.getByRole('button',{name:'Download rubric Word'}),rubricReview=page.getByRole('checkbox');
 let rubricCalls=0;
 const rubricFixture={title:'Pagtatanghal',instructions:'Piliin ang antas.',levels:['Napakahusay','Mahusay','Katamtaman','Nagsisimula'],criteria:[{name:'Nilalaman',descriptors:['Kumpleto','Halos kumpleto','May ilang ideya','Kulang']},{name:'Paglalahad',descriptors:['Malinaw','Karaniwang malinaw','Minsang malinaw','Hindi malinaw']}]};
 await page.route('**/api/generate-rubric',async route=>{rubricCalls++;const request=route.request().postDataJSON();assert.equal(request.count,2);assert.equal(request.task,'Present examples of nouns');assert.equal(request.language,'Filipino');await route.fulfill({json:{success:true,rubric:rubricFixture}})});
 await page.getByRole('combobox',{name:'Language',exact:true}).selectOption('English');
 await page.getByRole('button',{name:'Create blank rubric'}).click();await page.getByRole('heading',{name:'Review rubric'}).waitFor();
 assert.equal(rubricCalls,0);assert.ok(await page.getByText('Maximum score: 8 points').isVisible());
 assert.equal(await rubricReview.isEnabled(),false);assert.equal(await rubricExport.isEnabled(),false);
 for(let i=1;i<=2;i++){
  await page.getByLabel('Criterion '+i+' name',{exact:true}).fill('Criterion '+i+' sample');
  for(let score=4;score>=1;score--)await page.getByLabel('Criterion '+i+' descriptor ('+score+' points)',{exact:true}).fill('Observable level '+score);
 }
 assert.equal(await rubricReview.isEnabled(),true);assert.equal(await rubricExport.isEnabled(),false);
 await rubricReview.check();const blankWord=page.waitForEvent('download');await rubricExport.click();const blankPath=await (await blankWord).path();validateWord(blankPath);assert.ok(fs.readFileSync(blankPath).includes(Buffer.from('Total score: ____ / 8')));
 await page.getByRole('combobox',{name:'Language',exact:true}).selectOption('Filipino');
 page.once('dialog',d=>d.accept());
 await page.getByRole('button',{name:'Generate rubric'}).click();await page.getByLabel('Rubric title').waitFor();
 await page.waitForFunction(()=>document.querySelector('input')&&Array.from(document.querySelectorAll('input')).some(el=>el.value==='Pagtatanghal'));
 assert.equal(rubricCalls,1);assert.equal(await rubricExport.isEnabled(),false);
 await rubricReview.check();
 await page.getByLabel('Level 1 label').fill('Mahusay');assert.equal(await rubricReview.isEnabled(),false);assert.equal(await rubricExport.isEnabled(),false);
 await page.getByLabel('Level 1 label').fill('Nagsisimula');await rubricReview.check();
 await page.getByLabel('Criterion 1 descriptor (4 points)',{exact:true}).fill('Kumpleto at may halimbawa');
 assert.equal(await rubricExport.isEnabled(),false);await rubricReview.check();
 await page.getByRole('combobox',{name:'Language',exact:true}).selectOption('English');
 const rubricWord=page.waitForEvent('download');await rubricExport.click();const rword=await rubricWord;assert.equal(rword.suggestedFilename(),'rubric.docx');const rubPath=await rword.path();validateWord(rubPath);
 const rubricBytes=fs.readFileSync(rubPath);assert.ok(rubricBytes.includes(Buffer.from('Kabuuang iskor: ____ / 8')));assert.ok(rubricBytes.includes(Buffer.from('Kumpleto at may halimbawa')));
 await page.setViewportSize({width:320,height:844});assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth),'populated rubric mobile overflow');
 console.log('PASS offline and mock-generated rubric, scoring validation, teacher review, localized Word and mobile draft');
 // The page is fully loaded before its browser context is taken offline.
 // Manual authoring and Blob downloads must work with *all* networking disabled.
 const manual=await browser.newPage({viewport:{width:320,height:844},acceptDownloads:true});
 let manualRequests=0;
 await manual.route('**/api/generate-*',route=>{manualRequests++;return route.abort()});
 const storage=async()=>manual.evaluate(()=>JSON.stringify(Object.entries(localStorage).sort()));
 const openManual=async(route,countLabel,language)=>{
  await manual.context().setOffline(false);
  await navigate(manual,'http://127.0.0.1:3100'+route,{waitUntil:'networkidle'});
  await manual.context().setOffline(true);
  await manual.getByLabel('Topic',{exact:true}).fill('Manual classroom fixture');
  await manual.getByLabel('Learning competency').fill('Identify word types');
  await manual.getByLabel(countLabel).fill('2');await manual.getByLabel('Language',{exact:true}).selectOption(language);
 };
 const wordDownload=async(name,filename)=>{
  const waiting=manual.waitForEvent('download');await manual.getByRole('button',{name,exact:true}).click();
  const file=await waiting;assert.equal(file.suggestedFilename(),filename);const path=await file.path();validateWord(path);return fs.readFileSync(path);
 };
 const has=(data,value)=>data.includes(Buffer.from(value));
 const group=(name)=>manual.getByRole('group',{name,exact:true});
 const verifyWidth=async()=>assert.ok(await manual.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth),'populated manual mobile overflow');
 await openManual('/assessment','Question count','Filipino');const beforeManual=await storage();
 await manual.getByLabel('Question count').fill('51');await manual.getByRole('button',{name:'Create blank quiz'}).click();assert.ok(await manual.locator('main').getByRole('alert').isVisible());assert.equal(await manual.getByRole('heading',{name:'Review blank assessment'}).count(),0);
 await manual.getByLabel('Question count').fill('2');await manual.getByRole('button',{name:'Create blank quiz'}).click();await manual.getByRole('heading',{name:'Review blank assessment'}).waitFor();
 const quizReview=manual.getByRole('checkbox'),quizStudent=manual.getByRole('button',{name:'Download student Word'}),save=manual.getByRole('button',{name:'Save edits'});
 assert.equal(await quizReview.isEnabled(),false);assert.equal(await quizStudent.isEnabled(),false);
 for(let i=1;i<=2;i++){
  const q=group('Question '+i);assert.equal(await q.getByLabel('Correct answer',{exact:true}).inputValue(),'-1');
  await q.getByLabel('Question text',{exact:true}).fill('Question '+i+' about nouns');
  for(const letter of 'ABCD')await q.getByLabel('Choice '+letter,{exact:true}).fill('Choice '+letter+' for '+i);
 }
 await save.click();assert.ok(await manual.locator('main').getByRole('alert').isVisible());assert.equal(await quizReview.isEnabled(),false);
 await group('Question 1').getByLabel('Correct answer',{exact:true}).selectOption('1');await group('Question 2').getByLabel('Correct answer',{exact:true}).selectOption('2');
 await group('Question 2').getByLabel('Question text',{exact:true}).fill(' question 1 about nouns ');await save.click();assert.ok(await manual.locator('main').getByRole('alert').isVisible());
 await group('Question 2').getByLabel('Question text',{exact:true}).fill('Question 2 about nouns');await verifyWidth();await save.click();
 await manual.getByRole('heading',{name:'Manual classroom fixture'}).waitFor();assert.equal(await quizStudent.isEnabled(),false);await quizReview.check();
 await manual.getByLabel('Language',{exact:true}).selectOption('English');
 const blankStudent=await wordDownload('Download student Word','assessment-student.docx'),blankTeacher=await wordDownload('Download teacher Word','assessment-teacher.docx');
 assert.ok(has(blankStudent,'Pangalan:')&&!has(blankStudent,'Susi sa Pagwawasto'));assert.ok(has(blankTeacher,'Susi sa Pagwawasto')&&has(blankTeacher,'1. B')&&has(blankTeacher,'2. C'));
 const blankText=manual.waitForEvent('download');await manual.getByRole('button',{name:'Download teacher copy',exact:true}).click();assert.match(fs.readFileSync(await (await blankText).path(),'utf8'),/Susi sa Pagwawasto\n1\. B\n2\. C/);
 await manual.getByRole('button',{name:'Edit assessment'}).click();assert.equal(await quizStudent.isEnabled(),false);await group('Question 1').getByLabel('Question text',{exact:true}).fill('Revised question one');await save.click();assert.equal(await quizStudent.isEnabled(),false);
 await quizReview.check();
 // Declining either replacement preserves the reviewed assessment and performs no provider call.
 manual.once('dialog',async d=>{assert.match(d.message(),/Replace the current draft/);await d.dismiss();});
 await manual.getByRole('button',{name:'Create blank quiz'}).click();
 assert.ok(await quizReview.isChecked());assert.ok(await quizStudent.isEnabled());
 manual.once('dialog',d=>d.dismiss());
 await manual.getByRole('button',{name:'Generate assessment'}).click();
 assert.ok(await quizReview.isChecked());assert.ok(await quizStudent.isEnabled());assert.equal(manualRequests,0);
 manual.once('dialog',d=>d.accept());await manual.getByRole('button',{name:'Create blank quiz'}).click();assert.equal(await quizReview.isEnabled(),false);await manual.getByRole('button',{name:'Cancel edits'}).click();assert.equal(await quizStudent.count(),0);assert.equal(await storage(),beforeManual);
 console.log('PASS offline manual quiz, explicit answers, duplicate refusal, review, language and answer-key isolation');

 await openManual('/worksheet','Activity count','English');await manual.getByRole('button',{name:'Create blank worksheet'}).click();
 const wsReview=manual.getByRole('checkbox'),wsStudent=manual.getByRole('button',{name:'Download student Word'});
 assert.equal(await manual.getByLabel('Instructions',{exact:true}).inputValue(),'Complete the following activities.');assert.equal(await wsReview.isEnabled(),false);
 for(let i=1;i<=2;i++){await group('Activity '+i).getByLabel('Activity text',{exact:true}).fill('Manual activity '+i);await group('Activity '+i).getByLabel('Expected answer',{exact:true}).fill('PRIVATE ANSWER '+i)}
 await group('Activity 2').getByLabel('Activity text',{exact:true}).fill(' manual activity 1 ');assert.equal(await wsReview.isEnabled(),false);
 await group('Activity 2').getByLabel('Activity text',{exact:true}).fill('Manual activity 2');await verifyWidth();await wsReview.check();
 await manual.getByLabel('Language',{exact:true}).selectOption('Filipino');const sWord=await wordDownload('Download student Word','worksheet-student.docx'),tWord=await wordDownload('Download teacher Word','worksheet-teacher.docx');
 assert.ok(has(sWord,'Name:')&&!has(sWord,'PRIVATE ANSWER')&&!has(sWord,'Answer Key'));assert.ok(has(tWord,'Answer Key')&&has(tWord,'PRIVATE ANSWER 1')&&has(tWord,'PRIVATE ANSWER 2'));
 await group('Activity 1').getByLabel('Expected answer',{exact:true}).fill('Revised answer');assert.equal(await wsStudent.isEnabled(),false);await wsReview.check();await group('Activity 1').getByLabel('Expected answer',{exact:true}).fill('');assert.equal(await wsReview.isEnabled(),false);assert.equal(await storage(),beforeManual);
 console.log('PASS offline manual worksheet, localized defaults, duplicate and blank refusal, review and answer-key isolation');

 await openManual('/reviewer','Concept count','Filipino');await manual.getByRole('button',{name:'Create blank reviewer'}).click();
 const rvReview=manual.getByRole('checkbox'),rvExport=manual.getByRole('button',{name:'Download reviewer Word'});assert.equal(await rvReview.isEnabled(),false);
 for(let i=1;i<=2;i++){await group('Concept '+i).getByLabel('Concept text',{exact:true}).fill('Konsepto '+i);await group('Concept '+i).getByLabel('Explanation',{exact:true}).fill('Paliwanag '+i)}
 assert.equal(await rvReview.isEnabled(),false);await manual.getByLabel('Overview',{exact:true}).fill('Balik-aral sa pangngalan');await group('Concept 2').getByLabel('Concept text',{exact:true}).fill(' konsepto 1 ');assert.equal(await rvReview.isEnabled(),false);
 await group('Concept 2').getByLabel('Concept text',{exact:true}).fill('Konsepto 2');await verifyWidth();assert.equal(await rvExport.isEnabled(),false);await rvReview.check();
 const rvWord=await wordDownload('Download reviewer Word','reviewer.docx');assert.ok(has(rvWord,'Balik-aral sa pangngalan')&&has(rvWord,'Paliwanag 2'));
 await group('Concept 2').getByLabel('Explanation',{exact:true}).fill('Bagong paliwanag');assert.equal(await rvExport.isEnabled(),false);await rvReview.check();manual.once('dialog',d=>d.accept());await manual.getByRole('button',{name:'Create blank reviewer'}).click();assert.equal(await rvReview.isEnabled(),false);assert.equal(await storage(),beforeManual);
 assert.equal(manualRequests,0);await manual.context().setOffline(false);await manual.close();
 console.log('PASS offline manual reviewer, completeness, duplicate refusal, review reset, Word export and no generation requests or storage writes');
 for(const route of ['/assessment','/worksheet','/reviewer','/rubric']){for(const width of [320,390,1366]){await page.setViewportSize({width,height:844});await navigate(page,'http://127.0.0.1:3100'+route);assert.ok(await page.getByLabel('Grade level').isVisible());assert.ok(await page.getByLabel('Learning competency').isVisible());assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth),route+' overflow at '+width);}}
 console.log('PASS shared teacher form responsive checks');
 // A draft is intentionally volatile: dashboard navigation must offer a safe cancellation.
 const guardPage=await browser.newPage({viewport:{width:320,height:844}});
 try{
  for(const [route,manualLabel,generateLabel,countLabel] of [
   ['/assessment','Create blank quiz','Generate assessment','Question count'],
   ['/worksheet','Create blank worksheet','Generate worksheet','Activity count'],
   ['/reviewer','Create blank reviewer','Generate reviewer','Concept count'],
   ['/rubric','Create blank rubric','Generate rubric','Criterion count']
  ]){
   await navigate(guardPage,'http://127.0.0.1:3100'+route,{waitUntil:'networkidle'});
   assert.equal(await exitWarning(guardPage),false);
   const manual=guardPage.getByRole('button',{name:manualLabel,exact:true});
   const ai=guardPage.getByRole('button',{name:generateLabel,exact:true});
   assert.ok(await guardPage.getByRole('heading',{name:'Choose how to start',exact:true}).isVisible());
   assert.equal(await manual.getAttribute('aria-describedby'),'manual-authoring-help');
   assert.equal(await ai.getAttribute('aria-describedby'),'ai-authoring-help');
   assert.ok((await manual.boundingBox()).height>=44);
   assert.ok((await ai.boundingBox()).height>=44);
   assert.ok(await guardPage.evaluate(()=>document.documentElement.scrollWidth<=innerWidth));
   await guardPage.getByLabel('Topic',{exact:true}).fill('Navigation guard fixture');
   await guardPage.getByLabel('Learning competency').fill('Identify nouns');
   await guardPage.getByLabel(countLabel).fill('2');
   if(route==='/rubric')await guardPage.getByLabel('Performance task').fill('Explain noun types');
   await manual.click();
   const checkbox=guardPage.getByRole('checkbox');await checkbox.waitFor();
   assert.equal(await exitWarning(guardPage),true);
   if(route==='/assessment'){
    // A real user-activated Chromium reload must offer a native warning.
    const prompted=guardPage.waitForEvent('dialog',{timeout:10000});
    await guardPage.evaluate(()=>{setTimeout(()=>window.location.reload(),0);});
    const dialog=await prompted;
    assert.equal(dialog.type(),'beforeunload');
    await dialog.dismiss();
    assert.equal(new URL(guardPage.url()).pathname,route);
    assert.ok(await checkbox.isVisible());
    assert.equal(await exitWarning(guardPage),true);
   }
   if(route!=='/assessment'){
    const title=guardPage.getByLabel(route==='/worksheet'?'Worksheet title':route==='/reviewer'?'Reviewer title':'Rubric title',{exact:true});
    await title.fill('Preserved teacher draft');
    let requests=0;
    await guardPage.route('**/api/generate-*',async r=>{requests++;await r.fulfill({status:503,json:{success:false,error:'Synthetic provider failure'}})});
    guardPage.once('dialog',async d=>{assert.match(d.message(),/Replace the current draft/);await d.dismiss();});
    await manual.click();assert.equal(await title.inputValue(),'Preserved teacher draft');
    guardPage.once('dialog',d=>d.dismiss());
    await ai.click();assert.equal(await title.inputValue(),'Preserved teacher draft');assert.equal(requests,0);
    guardPage.once('dialog',d=>d.accept());
    await ai.click();await guardPage.getByText('Synthetic provider failure',{exact:true}).waitFor();
    assert.equal(requests,1);assert.equal(await title.inputValue(),'Preserved teacher draft');
    await guardPage.unroute('**/api/generate-*');
    guardPage.once('dialog',d=>d.accept());
    await manual.click();assert.notEqual(await title.inputValue(),'Preserved teacher draft');
   }
   let dismissed=false;
   guardPage.once('dialog',async d=>{dismissed=true;assert.match(d.message(),/Drafts are not saved/);await d.dismiss();});
   await guardPage.getByRole('link',{name:'Dashboard',exact:true}).click();
   assert.ok(dismissed);assert.equal(new URL(guardPage.url()).pathname,route);assert.ok(await checkbox.isVisible());
   guardPage.once('dialog',d=>d.accept());
   await guardPage.getByRole('link',{name:'Dashboard',exact:true}).click();
   await guardPage.waitForURL('http://127.0.0.1:3100/');
   await guardPage.getByRole('heading',{name:'Teaching tools',exact:true}).waitFor();
   assert.equal(await exitWarning(guardPage),false);
  }
  console.log('PASS toolkit authoring guidance, mobile touch targets, dashboard guards, browser reload cancellation and beforeunload cleanup');
 }finally{await guardPage.close();}

 // Portable private draft files recover partial content with no storage or provider call.
 const recovery=await browser.newPage({viewport:{width:320,height:844},acceptDownloads:true});
 let recoveryRequests=0;
 await recovery.route('**/api/generate-*',r=>{recoveryRequests++;return r.abort();});
 try{
  for(const [kind,route,manualLabel,countLabel,titleLabel] of [
   ['assessment','/assessment','Create blank quiz','Question count','Assessment title'],
   ['worksheet','/worksheet','Create blank worksheet','Activity count','Worksheet title'],
   ['reviewer','/reviewer','Create blank reviewer','Concept count','Reviewer title'],
   ['rubric','/rubric','Create blank rubric','Criterion count','Rubric title']
  ]){
   await navigate(recovery,'http://127.0.0.1:3100'+route,{waitUntil:'networkidle'});
   const before=await recovery.evaluate(()=>JSON.stringify(Object.entries(localStorage).sort()));
   await recovery.getByLabel('Topic',{exact:true}).fill('Draft file fixture');
   await recovery.getByLabel('Learning competency').fill('Identify nouns');
   await recovery.getByLabel(countLabel).fill('2');
   if(kind==='rubric')await recovery.getByLabel('Performance task').fill('Explain noun types');
   await recovery.getByRole('button',{name:manualLabel,exact:true}).click();
   const title=recovery.getByLabel(titleLabel,{exact:true});
   await title.fill('Unfinished teacher content');
   await recovery.context().setOffline(true);
   const waiting=recovery.waitForEvent('download');
   await recovery.getByRole('button',{name:'Download draft file',exact:true}).click();
   const download=await waiting;assert.equal(download.suggestedFilename(),'teachmate-'+kind+'-draft.json');
   const payload=fs.readFileSync(await download.path());
   const envelope=JSON.parse(payload);assert.equal(envelope.kind,kind);assert.equal(envelope.draft.title,'Unfinished teacher content');assert.equal(envelope.reviewed,undefined);
   await recovery.context().setOffline(false);
   await navigate(recovery,'http://127.0.0.1:3100'+route,{waitUntil:'networkidle'});
   await recovery.context().setOffline(true);
   const picker=recovery.getByLabel('Choose draft file',{exact:true});
   const choose=buffer=>picker.setInputFiles({name:'draft.json',mimeType:'application/json',buffer});
   await choose(payload);await recovery.getByRole('button',{name:'Restore draft',exact:true}).click();
   assert.equal(await title.inputValue(),'Unfinished teacher content');
   assert.equal(await recovery.getByRole('checkbox').isChecked(),false);
   await title.fill('Keep existing edits');
   await choose(Buffer.from(JSON.stringify({...envelope,reviewed:true})));
   await recovery.getByText('Invalid or incompatible draft file. Current work is unchanged.',{exact:true}).waitFor();
   assert.equal(await title.inputValue(),'Keep existing edits');
   await choose(payload);await recovery.getByRole('button',{name:'Restore draft',exact:true}).waitFor();
   recovery.once('dialog',d=>d.dismiss());
   await recovery.getByRole('button',{name:'Restore draft',exact:true}).click();
   assert.equal(await title.inputValue(),'Keep existing edits');
   recovery.once('dialog',d=>d.accept());
   await recovery.getByRole('button',{name:'Restore draft',exact:true}).click();
   assert.equal(await title.inputValue(),'Unfinished teacher content');
   assert.equal(await recovery.getByRole('checkbox').isChecked(),false);
   assert.equal(await recovery.evaluate(()=>JSON.stringify(Object.entries(localStorage).sort())),before);
   assert.ok(await recovery.evaluate(()=>document.documentElement.scrollWidth<=innerWidth));
   await recovery.context().setOffline(false);
  }
  assert.equal(recoveryRequests,0);
  console.log('PASS private draft file download, fresh-page offline restore, invalid import refusal, replacement cancellation and no storage or provider requests');
 }finally{await recovery.close();}
 // Mobile browser emulation uses touch events, not desktop resize alone.
 const touch=await browser.newPage({viewport:{width:360,height:800},deviceScaleFactor:2,isMobile:true,hasTouch:true,acceptDownloads:true});
 try{
  await navigate(touch,'http://127.0.0.1:3100/',{waitUntil:'networkidle'});
  const manifestURL=await touch.locator('link[rel="manifest"]').getAttribute('href');
  assert.equal(manifestURL,'/manifest.webmanifest');
  const manifestResponse=await touch.request.get('http://127.0.0.1:3100'+manifestURL);
  assert.ok(manifestResponse.ok());const manifest=await manifestResponse.json();
  assert.equal(manifest.id,'/');assert.equal(manifest.start_url,'/');assert.equal(manifest.scope,'/');assert.equal(manifest.display,'standalone');
  assert.equal(manifest.name,'TeachMate AI');assert.equal(manifest.icons.length,2);
  for(const size of [192,512]){
   const icon=manifest.icons.find(i=>i.sizes===size+'x'+size);
   assert.equal(icon.type,'image/png');assert.equal(icon.purpose,'any');
   const response=await touch.request.get('http://127.0.0.1:3100'+icon.src);
   assert.ok(response.ok());const png=await response.body();
   assert.equal(png.subarray(0,8).toString('hex'),'89504e470d0a1a0a');
   assert.equal(png.readUInt32BE(16),size);assert.equal(png.readUInt32BE(20),size);
   assert.ok(await touch.evaluate(async ({src,size})=>{const image=new Image();image.src=src;await image.decode();return image.naturalWidth===size&&image.naturalHeight===size;},{src:icon.src,size}));
  }
  assert.ok(await touch.evaluate(()=>matchMedia('(pointer: coarse)').matches&&navigator.maxTouchPoints>0));
  const viewport=await touch.locator('meta[name="viewport"]').getAttribute('content');
  assert.match(viewport,/width=device-width/);assert.match(viewport,/viewport-fit=cover/);assert.doesNotMatch(viewport,/user-scalable=no|maximum-scale=1(?:,|$)/);
  assert.equal(await touch.evaluate(async()=>('serviceWorker' in navigator)?(await navigator.serviceWorker.getRegistrations()).length:0),0);
  assert.ok(await touch.getByRole('heading',{name:'Using TeachMate on mobile',exact:true}).isVisible());
  for(const [action,route] of [['Create Lesson','/lesson-planner'],['Create Quiz','/assessment'],['Create Worksheet','/worksheet'],['Create Reviewer','/reviewer'],['Create Rubric','/rubric'],['Open saved lessons','/lesson-library']]){
   await touch.getByRole('link',{name:action,exact:true}).tap();
   await touch.waitForURL('**'+route);
   assert.ok(await touch.evaluate(()=>document.documentElement.scrollWidth<=innerWidth));
   if(route!=='/lesson-library'){
    const topic=touch.getByLabel('Topic',{exact:true});
    assert.ok(await topic.isVisible());assert.ok(await topic.evaluate(e=>parseFloat(getComputedStyle(e).fontSize)>=16));
   }
   await touch.getByRole('link',{name:'Dashboard',exact:true}).tap();
   await touch.waitForURL('http://127.0.0.1:3100/');
   await touch.getByRole('heading',{name:'Teaching tools',exact:true}).waitFor();
  }
  console.log('PASS mobile touch navigation, viewport, manifest, decoded app icons and no service worker');
 }finally{await touch.close();}
 }finally{await browser.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});
