"""Render editable candidate handoff documents with python-docx.

Run using an environment with python-docx; render the resulting DOCX files
with a trusted Word-compatible renderer before packaging the PDFs.
"""
import argparse
import json
from datetime import date
from pathlib import Path
from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor

ROOT=Path(__file__).resolve().parents[1]

def style_doc(label):
    doc=Document()
    sec=doc.sections[0]
    sec.page_width,sec.page_height=Inches(8.5),Inches(11)
    sec.top_margin,sec.bottom_margin=Inches(.72),Inches(.70)
    sec.left_margin=sec.right_margin=Inches(.83)
    for name in ['Normal','Title','Subtitle','Heading 1','Heading 2','List Bullet','List Number']:
        st=doc.styles[name]
        st.font.name='Calibri'
        st.font.color.rgb=RGBColor(0,0,0)
    normal=doc.styles['Normal']
    normal.font.size=Pt(11)
    normal.paragraph_format.line_spacing=1.12
    normal.paragraph_format.space_after=Pt(6)
    title=doc.styles['Title']
    title.font.size=Pt(27);title.font.bold=True
    for border in title.element.xpath('w:pPr/w:pBdr'):
        border.getparent().remove(border)
    title.paragraph_format.space_after=Pt(9)
    for level,size in [(1,17),(2,13)]:
        st=doc.styles[f'Heading {level}'];st.font.size=Pt(size);st.font.bold=True
        st.paragraph_format.space_before=Pt(12);st.paragraph_format.space_after=Pt(5)
    doc.styles['Subtitle'].font.size=Pt(12)
    doc.styles['Subtitle'].paragraph_format.space_after=Pt(10)
    for name in ['List Bullet','List Number']:
        doc.styles[name].font.size=Pt(11);doc.styles[name].paragraph_format.space_after=Pt(5)
    # Mark version and page number on printed handoffs.
    p=sec.footer.paragraphs[0]
    p.alignment=WD_ALIGN_PARAGRAPH.RIGHT
    r=p.add_run(label+'  |  Page ');r.font.size=Pt(9);r.font.color.rgb=RGBColor(90,90,90)
    fld=OxmlElement('w:fldSimple');fld.set(qn('w:instr'),'PAGE');p._p.append(fld)
    doc.core_properties.author='TeachMate AI';doc.core_properties.subject=label
    return doc

def title(doc,t,subtitle):
    doc.add_paragraph(t,'Title');doc.add_paragraph(subtitle,'Subtitle')

def heading(doc,t):doc.add_heading(t,1)
def sub(doc,t):doc.add_heading(t,2)
def body(doc,t): doc.add_paragraph(t)
def numbered(doc,t):
    # Explicit numbers are used in the source for independent procedures.
    doc.add_paragraph(t)
def bullets(doc,lines):
    for line in lines: doc.add_paragraph(line,'List Bullet')

def table(doc,headers,rows,widths,center=()):
    tab=doc.add_table(rows=1,cols=len(headers))
    tab.alignment=WD_TABLE_ALIGNMENT.CENTER
    tab.autofit=False
    for i,w in enumerate(widths):tab.columns[i].width=Inches(w)
    for row in [headers]+rows:
        cells=tab.rows[0].cells if row is headers else tab.add_row().cells
        for i,(cell,value) in enumerate(zip(cells,row)):
            cell.width=Inches(widths[i]);cell.vertical_alignment=WD_CELL_VERTICAL_ALIGNMENT.CENTER
            tcPr=cell._tc.get_or_add_tcPr()
            margin=OxmlElement('w:tcMar')
            for edge in ['top','left','bottom','right']:
                item=OxmlElement('w:'+edge);item.set(qn('w:w'),'100');item.set(qn('w:type'),'dxa');margin.append(item)
            tcPr.append(margin)
            shade=OxmlElement('w:shd');shade.set(qn('w:fill'),'234469' if row is headers else ('F1F5F9' if len(tab.rows)%2==0 else 'FFFFFF'));tcPr.append(shade)
            p=cell.paragraphs[0];p.paragraph_format.space_after=Pt(0);p.paragraph_format.line_spacing=1.05
            if i in center:p.alignment=WD_ALIGN_PARAGRAPH.CENTER
            run=p.add_run(value);run.font.size=Pt(10.5)
            if row is headers:run.font.bold=True;run.font.color.rgb=RGBColor(255,255,255)
    borders=OxmlElement('w:tblBorders')
    for tag in ('top','left','bottom','right','insideH','insideV'):
        el=OxmlElement('w:'+tag);el.set(qn('w:val'),'single');el.set(qn('w:sz'),'5');el.set(qn('w:color'),'D9D9D9');borders.append(el)
    tab._tbl.tblPr.append(borders)
    trPr=tab.rows[0]._tr.get_or_add_trPr();repeat=OxmlElement('w:tblHeader');trPr.append(repeat)
    for row in tab.rows:
        trPr=row._tr.get_or_add_trPr();trPr.append(OxmlElement('w:cantSplit'))
    doc.add_paragraph().paragraph_format.space_after=Pt(0)

def display_date(c):
    return date.fromisoformat(c['verificationDate']).strftime('%d %B %Y')

def manual(c,out):
    compatible=bool(c.get('crossVersion'))
    rubric=bool(c.get('rubricCreator'))
    blank_toolkit=bool(c.get('blankToolkit'))
    manual_lesson=bool(c.get('manualLessonPlanner'))
    diagnostic_progress=bool(c.get('diagnosticProgress'))
    doc=style_doc('TeachMate AI  |  Operator manual')
    title(doc,'TeachMate AI Operator Manual',f"Engineering candidate {c['version']}  |  Source {c['sourceCommit'][:7]}  |  {display_date(c)}")
    body(doc,"TeachMate AI prepares editable lesson plans, assessments, worksheets, reviewers"+(" and rubrics" if rubric else "")+" for Grades 4–6. This manual explains safe local operation, classroom review and recovery. This candidate has passed hosted engineering tests; it is not a promoted production release.")
    heading(doc,'1  Install and start')
    numbered(doc,'1. Download the Windows x64 or Linux x64 package from the matching successful engineering workflow. The artifact contains the portable ZIP and its SHA-256 checksum. Verify the inner ZIP hash against its supplied checksum before extracting.')
    numbered(doc,'2. Extract the complete ZIP into a new folder. Keep the earlier verified folder intact. Install Node.js 22 LTS if missing. No project npm install is needed.')
    numbered(doc,'3. On Windows, double-click VERIFY-TEACHMATE.cmd. On Linux run sh start-teachmate.sh --verify. A PASS reports the file count, version and source commit. If verification fails, use a fresh extraction; do not bypass the check.')
    numbered(doc,'4. Start START-TEACHMATE.cmd on Windows or sh start-teachmate.sh on Linux. Normal startup verifies the package again. Open http://127.0.0.1:3100 after the server is ready. Keep the terminal open, and use Ctrl+C to stop.')
    heading(doc,'2  Private AI configuration')
    body(doc,'The dashboard and Lesson Library' + (", the blank ILAW/DLL Lesson Planner" if manual_lesson else "") + (", as well as blank quiz, worksheet, reviewer and rubric creation," if blank_toolkit else ", as well as blank rubric creation," if rubric else "") + ' work without an API key. AI generation requires a configured OpenAI key and may incur charges. Only with approved credentials and budget, create a private .env.local file beside start.cjs containing OPENAI_API_KEY=<your key>. Restart the app. Never share this file, enter credentials into lesson fields or expose local mode through a tunnel, proxy or public host.')
    sub(doc,'Offline verification and safe use')
    body(doc,'Offline verification starts no server and does not load private settings. It checks inventoried files, not every cache or extra file, and is not a digital signature. Trust the original download and checksum together. Keep learner identities out of prompts and backups.')
    doc.add_page_break()
    heading(doc,'3  Prepare classroom materials')
    body(doc,'On the dashboard, choose the appropriate tool. Use accurate grade level, subject, topic and learning competency. Check every generated result against your approved curriculum and classroom needs.')
    sub(doc,'Lesson Planner')
    numbered(doc,'1. Select Create Lesson. Choose Grade 4, 5 or 6, a subject, the topic and learning competency, and either ILAW or DLL format.')
    if manual_lesson:
        numbered(doc,'2. Choose Create blank lesson to work without an API key, or Generate Lesson Plan only with approved AI credentials and budget. The loaded planner supports manual authoring when browser networking is disabled. Installation and offline navigation are not guaranteed.')
        numbered(doc,'3. Fill every section. Use the objective and material add/remove controls for 1–20 entries in each list. Explain genuinely inapplicable sections. Choose Save Changes; invalid content stays in the editor until corrected. Cancel keeps the prior committed lesson or discards a new blank draft.')
        numbered(doc,'4. Review the committed plan and choose Download Word (A4 DOCX) or Download printable HTML directly from the planner. These exports are structured lesson documents, not certified official curriculum templates. Open the DOCX in Word and review the print layout.')
        numbered(doc,'5. Choose Save to Lesson Library to persist the lesson in this browser. In Lesson Library, filter or search and choose Open in planner, then Open selected saved lesson. Edit Lesson Plan, Save Changes and Update saved lesson preserve the existing saved ID. Unsaved work is not automatically persisted; confirm replacement only when it is safe to discard.')
        body(doc,'The grade, subject, topic, competency and format are captured with the draft. Changing the selection fields alone does not update the open lesson. A failed AI generation preserves the open plan. Save your work before leaving or replacing it.')
        doc.add_page_break()
        heading(doc,'Classroom assessment and study tools')
    else:
        numbered(doc,'2. Select Generate Lesson Plan. Review the learning objectives, materials, teaching activities, assessment and other sections. Edit the content and save edits before saving to the library.')
        numbered(doc,'3. Select Save to Lesson Library. For a reopened lesson, Update saved lesson preserves its existing identity. The library provides Search topic, Grade, Subject and Format filters; use Load saved lessons or Refresh lessons to display records.')
        numbered(doc,'4. Open in planner, then Open selected saved lesson to continue editing. In the library, Download Word exports an editable DOCX. Download printable HTML opens a document you can print or save as PDF using your browser.')
    sub(doc,'Quiz Maker')
    if blank_toolkit:
        body(doc,'Choose Create Quiz. Fill the grade, subject, topic, competency, language and Question count (1–50). Choose Create blank quiz for manual authoring or Generate assessment with an authorized API key. Fill every question and distinct choice; explicitly select each correct answer. Save edits, check the review box and download the student or teacher text or Word copy. The student copy has no answer key.')
        sub(doc,'Worksheet Maker and Reviewer Maker')
        body(doc,'Choose Create Worksheet or Create Reviewer. Fill the shared fields and Activity count or Concept count (1–50). Choose Create blank worksheet or Create blank reviewer, or use authorized AI generation. Complete the title and instructions or overview, and every activity/expected answer or concept/explanation. Save edits, review and download Word; worksheet student copies omit answers.')
        body(doc,'Load the tool page before disconnecting from the network. Blank drafts require no provider call and remain temporary. Editing clears review; export before leaving or replacing a draft. Only saved lessons persist in Lesson Library. Check the exported Word layout before printing.')
    else:
        body(doc,'Choose Create Quiz, complete the fields, set Question count (1–50) and English or Filipino, then Generate assessment. Edit assessment permits correction of the title, questions, choices and correct answers. Save edits and review the questions and answers before checking the review box. Download student or teacher copies as text or Word. Only the teacher copy contains the answer key.')
        sub(doc,'Worksheet Maker and Reviewer Maker')
        body(doc,'Choose Create Worksheet or Create Reviewer. Complete the shared fields and Activity count or Concept count (1–50), then generate. Carefully check and edit the activities, expected answers, concepts or explanations. Check the applicable review box before exporting Word. Worksheets offer student and teacher copies; reviewers offer a reviewer Word copy.')
        body(doc,'Only saved lessons are stored in Lesson Library. Export quiz, worksheet and reviewer drafts before leaving their pages. Review Word layout before printing, especially student and teacher copies.')
    if diagnostic_progress:
        sub(doc,'Diagnostic progress from a source checkout')
        body(doc,'With locked development dependencies installed, run node ldc/gate.cjs targeted or full. The terminal prints the session ID and local progress.html path before checks begin. Open that file in a browser. It refreshes every second during the gate, shows each actual check state and support ZIP result, and stops refreshing when final reporting finishes. A stale page is not a heartbeat. Verify the completed manifest and support archive separately; no server or raw logs are added. This development tool is not included in the portable runtime.')
    if rubric:
        doc.add_page_break()
        heading(doc,'4  Rubric Creator')
        body(doc,'Use this tool to describe observable performance and prepare a four-level classroom scoring guide. Rubrics use equal weights and are not saved automatically.')
        numbered(doc,'1. Choose Create Rubric. Fill Grade level, Subject, Topic, Learning competency, and Performance task. Set Criterion count from 2 to 8 and select English or Filipino.')
        numbered(doc,'2. Choose Create blank rubric to work without credentials or a provider call. Choose Generate rubric only with approved AI credentials and budget. The generated draft is editable, not a final classroom assessment.')
        numbered(doc,'3. Enter or revise the rubric title, scoring instructions, four performance-level labels, criterion names and all four descriptors for each criterion. Every label and criterion name must be distinct; each criterion must have four different descriptors. Use observable, grade-appropriate language.')
        numbered(doc,'4. Verify the displayed maximum score. Each criterion is worth up to 4 points; 2 criteria total 8 points, and 8 criteria total 32 points. The tool does not offer weighted criteria or zero-point levels.')
        numbered(doc,'5. Check the classroom-use review box once all fields are complete and valid. Editing any draft field clears review. Choose Download rubric Word to export an editable A4 scoring sheet with blank learner and score fields, criterion tables, and a total.')
        sub(doc,'Scoring example')
        body(doc,'For a three-criterion performance task, the maximum is 12. If a learner earns 3, 4 and 2 points, the total is 9 of 12. Choose one level per criterion and apply the descriptors consistently.')
        sub(doc,'Keep a copy and review before classroom use')
        body(doc,'Export the draft before navigating away or replacing it. A later change to the generation language does not translate an existing draft; create a new draft when a different language is required. Review the exported document in Word before use.')
    doc.add_page_break()
    heading(doc,'5  Backup and recovery' if rubric else '4  Backup and recovery')
    numbered(doc,'1. Open Lesson Library and choose Download backup. Keep the readable JSON privately outside the program folder. Verify the browser completed the download.')
    numbered(doc,'2. Before updating, export a backup and preserve the previous verified package. Stop the server; extract and verify the replacement in a new folder. Start it on the same URL and use the same browser profile. Load saved lessons to check the library.')
    numbered(doc,'3. If the new package fails, stop it and start the previous verified folder. Preserve browser data and backups. Do not overwrite programs, edit the manifest or clear browser storage.')
    if compatible:
        numbered(doc,'4. Choose Import backup and select the reviewed JSON. Read the preview: new lessons are added; already-saved IDs stay unchanged. Confirm only if correct, or cancel without changing data. A newer unsupported format is refused; use a compatible version. Repeat imports do not duplicate lessons.')
        body(doc,f"{c['crossVersion']['previousVersion']} and {c['version']} use the same storage and backup schema 1. Hosted tests verified both directions on a shared browser profile and fresh-profile restoration; keep your own prior folder and private backup.")
    else:
        numbered(doc,'4. To recover into a fresh profile, choose Import backup, select the reviewed JSON and confirm. Import adds missing lesson IDs and does not overwrite existing records. Repeated imports do not duplicate them. Invalid backups are rejected.')
    body(doc,'The exact URL and browser profile determine where saved lesson data lives. A different port or browser profile may show an empty library. If current browser data is unreadable, preserve it and restore a reviewed backup in a separate profile.')
    heading(doc,'6  Troubleshooting' if rubric else '5  Troubleshooting')
    table(doc,['Symptom','Safe action'],[
      ['Node.js is missing','Install a compatible Node.js 22 LTS runtime and retry.'],
      ['Integrity check fails','Stop and re-extract the trusted ZIP into a new folder.'],
      ['Port 3100 is occupied','Stop the other instance. Changing the port changes the browser origin. Back up before changing it.'],
      ['AI generation unavailable','Use local tools' + (" or create a blank lesson, quiz, worksheet, reviewer or rubric" if manual_lesson else " or create a blank quiz, worksheet, reviewer or rubric" if blank_toolkit else " or Create blank rubric" if rubric else "") + '; configure a key only with approved budget. Check request fields; never share the key.'],
      ['Word export or layout issue','Keep the file and note the symptom. Native Microsoft Word acceptance is pending.']
    ],[2.0,4.84])
    body(doc,'Physical Windows acceptance, native Microsoft Word layout, live provider acceptance and deployment approval are separate. See the engineering report for the exact source and tests.')
    doc.save(out/'TeachMate-AI-Operator-Manual.docx')

def report(c,out):
    compatible=bool(c.get('crossVersion'))
    rubric=bool(c.get('rubricCreator'))
    blank_toolkit=bool(c.get('blankToolkit'))
    manual_lesson=bool(c.get('manualLessonPlanner'))
    diagnostic_progress=bool(c.get('diagnosticProgress'))
    def split_hash(value): return value[:32]+'\n'+value[32:]
    doc=style_doc('TeachMate AI  |  Engineering report')
    title(doc,'TeachMate AI Engineering Report',f"IMRAD  |  Engineering candidate {c['version']}  |  {display_date(c)}")
    body(doc,'Engineering verification passed on the exact candidate identified below. This report records the tested behavior and separates automated verification from operator and deployment acceptance. It does not promote the protected baseline.')
    table(doc,['Identity','Recorded value'],[
      ['Source commit',c['sourceCommit']],['Source tree',c['sourceTree']],['Protected main',c['protectedMain']],['GitHub run',str(c['runId'])],['Candidate status','ENGINEERING PASS / NOT PROMOTED']
    ],[1.62,5.22])
    heading(doc,'Introduction')
    if diagnostic_progress:
        body(doc,'TeachMate AI is a local-first classroom preparation application. Alpha.16 adds a browser-readable provisional diagnostic view driven by actual LDC gate transitions, with automatic refresh and final archive status. It preserves the existing verified manifest and support ZIP boundaries, and the prior manual ILAW/DLL and assessment workflows.')
    elif manual_lesson:
        body(doc,'TeachMate AI is a local-first classroom preparation application. Alpha.15 extends key-free authoring to editable ILAW and DLL lesson plans, with required-section validation, list editing, explicit browser-library persistence, stable record identity and direct A4 Word and HTML export. The prior assessment and rubric toolkit and storage/backup schema 1 remain intact.')
    elif blank_toolkit:
        body(doc,'TeachMate AI is a local-first application for classroom material preparation. Alpha.14 extends key-free authoring to quizzes, worksheets and reviewers, with editable drafts, explicit correct answers, validation, review and localized student/teacher exports. Existing rubric creation and Lesson Library storage and backup schema 1 remain intact.')
    elif rubric:
        body(doc,'TeachMate AI is a local-first application for classroom material preparation. Alpha.13 adds an analytic rubric creator with AI-assisted and key-free blank drafts, editable criteria and four levels, equal-weight scoring, review before export, and A4 Word scoring sheets. The milestone extends the teacher toolkit without changing Lesson Library storage or backup schema 1.')
    else:
        body(doc,'TeachMate AI is a local-first web application for teachers preparing lesson plans, multiple-choice assessments, worksheets and study reviewers. The development objective is reliable local operation, recoverable teacher data, reviewed output and a traceable continuation process. The current milestone adds portable package integrity checks and an automated recovery rehearsal to a previously verified generation security boundary.' if not compatible else 'TeachMate AI is a local-first web application for teachers preparing lesson plans, assessments, worksheets and study reviewers. Alpha.12 adds a non-destructive backup preview, clear newer-format refusal, and a distinct-version compatibility rehearsal while retaining localStorage schema 1.')
    heading(doc,'Methods')
    body(doc,'The protected alpha.11 baseline was preserved. The development candidate was built from locked dependencies in GitHub Actions on Node.js 22. Linux hosted tests include API/LDC regressions, real isolated Redis, independent DOCX package checks, archive verification, relocated production HTTP, Chromium browser workflows and persistent browser recovery. Windows hosted tests build and relocate a separate x64 package, verify its inventoried files, exercise HTTP/assets and stop the process.')
    if compatible:
        body(doc,f"The cross-version gate rebuilt verified {c['crossVersion']['previousVersion']} {c['crossVersion']['previousCommit'][:7]} from pinned source and compared its {c['crossVersion']['previousVerifiedFiles']:,}-file portable package with clean {c['version']} on persistent Chromium profiles. Synthetic lessons, mock/no provider credentials and isolated Redis were used; no paid calls or deployment.")
    else:
        body(doc,'Tests use mock responses or no provider credentials. The Redis service is isolated. The recovery rehearsal uses synthetic lesson records and two independent extractions of the same candidate, plus a fresh browser profile. No paid AI call, public deployment, real learner record or physical-device approval is part of these checks.')
    doc.add_page_break()
    heading(doc,'Results')
    table(doc,['Engineering gate','Evidence','Result'],[
      ['Node application and LDC',f"{c['nodeRegressions']}/{c['nodeRegressions']} regressions",'PASS'],
      ['Python contracts',f"{c['pythonRegressions']}/{c['pythonRegressions']} ({c['pythonRuntimeContracts']} runtime + {c['pythonHandoffContracts']} handoff)" if compatible else f"{c['pythonRegressions']}/{c['pythonRegressions']} tests",'PASS'],
      ['Redis admission',f"{c['redisIntegration']}/{c['redisIntegration']} integration tests",'PASS'],
      ['Production dependency audit','0 vulnerabilities reported at run time','PASS'],
      ['Type checking / lint / build','Locked exact-source Linux build','PASS'],
      ['Linux candidate',f"{c['linux']['verifiedFiles']:,} inventoried files; HTTP, signed mock network, browser",'PASS'],
      ['Windows candidate',f"{c['windows']['verifiedFiles']:,} inventoried files; HTTP/assets, shutdown",'PASS'],
      ['Extracted integrity','Offline check and startup refusal after corruption; post-use check','PASS'],
      ['Browser recovery','Distinct-version upgrade, preview/cancel, schema refusal, reverse restore and rollback' if compatible else 'Profile persistence, fallback, import, duplicate/conflict preservation','PASS'],
      *([['Local diagnostic progress','Actual Chromium file refresh, final stop; existing manual lesson and toolkit regressions','PASS']] if diagnostic_progress else [['Manual lesson and toolkit','Disconnected loaded-page ILAW/DLL, validation, list editing, save/update, direct exports; prior toolkit regression','PASS']] if manual_lesson else [['Manual toolkit','Actual offline Chromium blank quiz, worksheet and reviewer; edit, review, localized exports and rubric regression','PASS']] if blank_toolkit else [['Rubric workflow','Blank and mock AI draft; scoring, review, localized Word and mobile','PASS']] if rubric else [])
    ],[2.12,3.82,.90],center=(2,))
    sub(doc,'Candidate artifacts')
    table(doc,['Artifact','ID','Outer archive SHA-256'],[
      ['Linux x64',str(c['linux']['artifactId']),split_hash(c['linux']['artifactSha256'])],
      ['Windows x64',str(c['windows']['artifactId']),split_hash(c['windows']['artifactSha256'])],
    ],[1.11,1.23,4.50])
    body(doc,'The artifact-level SHA-256 is distinct from the inner portable ZIP sidecar hash. Download from the successful workflow below; verify the inner ZIP and the extracted manifest. CI-generated artifacts have limited retention.')
    body(doc,'https://github.com/villartadh/TeachMate-AI/actions/runs/'+str(c['runId']))
    doc.add_page_break()
    heading(doc,'Discussion')
    body(doc,'The results support controlled local engineering use of the exact candidate. The integrity verifier detects changes to inventoried files before starting the server, but it does not provide digital signature validation or anti-malware scanning. Browser-origin storage remains unencrypted; backups must be kept private. The signed gateway and Redis admission path were validated in an isolated environment, not an operational public network.')
    if compatible:
        if diagnostic_progress:
            body(doc,'Run 46444362175 passed the new diagnostic progress tests and real Chromium file refresh without reload, final stop and responsive layout. The full local gate advanced through actual check completion and archive creation; the support ZIP contains only the allowlisted events and checksum. No raw logs or listener added. Prior offline planner, toolkit and distinct alpha.11 to alpha.16 rollback with schema 1 passed. A provisional view is not a heartbeat, native Word or physical device acceptance.')
        elif manual_lesson:
            body(doc,'Run 46437010413 passed on the first candidate. Actual Chromium with networking disabled tested manual ILAW and DLL creation, required sections, objective/material lists, cancellation, direct exports, 320px layout, explicit save and stable ID/createdAt on update. No generation requests or storage writes before explicit save. Prior toolkit and mock generation workflows passed. Alpha.11 to alpha.15 upgrade, rollback and reverse restore passed with schema 1 unchanged. This does not establish official curriculum template compliance, offline installation, physical device acceptance or native Word layout.')
        elif blank_toolkit:
            body(doc,'Run 46431555566 passed on the first candidate. Hosted Chromium tested loaded pages with networking disabled: blank quiz, worksheet and reviewer creation, explicit answer selection, validation, review reset and localized Word/text downloads with student/teacher answer isolation. No generation requests or browser storage writes occurred in the manual flows. Existing mock AI and rubric workflows passed. Actual alpha.11 to alpha.14 upgrade, rollback and reverse restores retained schema 1. These tests do not establish full offline installation, physical Windows use, native Word layout or curriculum suitability.')
        elif rubric:
            body(doc,'Initial run 46425910102 stopped at the populated descriptor exact-label lookup. Stable accessible names for descriptors and scoring instructions corrected the issue; run 46426438369 passed the complete browser sequence. Local Python checks validate A4 rubric structure, four score rows and total fields; hosted mock generation confirmed language persistence, duplicate refusal and review reset. The actual alpha.11 to alpha.13 compatibility rehearsal retained schema 1. Native Word layout and curriculum suitability are not established by these tests.')
        else:
            body(doc,'Initial run 46417153563 failed because the test awaited a permanent Next.js route announcer. The locator was scoped to the application alert; exact-source run 46417660589 passed all gates. The old and new packages preserved existing data, supported preview and cancel, refused a future schema, restored both ways and passed integrity again. Schema 1 was retained, not converted. These results do not establish physical Windows or native Word acceptance.')
    else:
        body(doc,'The local workspace could not run Chromium because of runtime restrictions. Hosted Chromium completed both browser acceptance and the recovery rehearsal. The rehearsal does not establish cross-version schema migration or use on the intended physical Windows PC. The independent Word-package checks validate document structure, not actual native Microsoft Word layout.')
    heading(doc,'Acceptance matrix')
    table(doc,['Remaining gate','Status'],[
      ('Physical Windows operator use','NOT RUN'),('Native Microsoft Word layout','NOT RUN'),*([('Classroom curriculum and scoring suitability','NOT RUN')] if rubric else []),*([] if compatible else [('Cross-version migration','NOT RUN')]),('Live AI provider and billing','NOT RUN'),('Production gateway/login, TLS, Redis operational durability, monitoring and spending controls','NOT RUN')
    ],[5.36,1.48],center=(1,))
    heading(doc,'Conclusion and continuation')
    body(doc,'Preserve the exact candidate folders and verified source. Keep protected main unchanged. Use the operator manual and recovery procedures, and reconcile all applicable manual acceptance evidence before any promotion. Live provider access and public deployment require authorization. The existing scheduled development workflow can continue source-level verification without routine operator intervention.')
    sub(doc,'Evidence')
    body(doc,'GitHub Actions run '+str(c['runId'])+' (Linux job '+str(c['linux']['jobId'])+'; Windows job '+str(c['windows']['jobId'])+'). Repository '+(c.get('evidencePath') or ('docs/evidence/alpha12-compatibility-local-2026-11-30.md' if compatible else 'docs/evidence/operator-recovery-local-2026-11-30.md'))+' records supplemental local LDC and package verification.')
    doc.save(out/'TeachMate-AI-Engineering-Report.docx')

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('candidate',type=Path)
    args=p.parse_args()
    c=json.loads((args.candidate/'candidate.json').read_text(encoding='utf-8'))
    manual(c,args.candidate);report(c,args.candidate)
