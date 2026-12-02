package org.teachmate.offline;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.app.Instrumentation;
import android.app.UiAutomation;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;

/** Uses the real Activity, Android document picker and local Downloads provider. */
public final class OfflineSmokeRunner extends Instrumentation {
    private static final long TIMEOUT = 20000;
    private UiAutomation ui;
    private MainActivity screen;
    private String stage = "startup";
    private int launcherAnrsDismissed;
    private boolean restartPhase;
    @Override public void onCreate(Bundle args) {
        super.onCreate(args);
        restartPhase = "verify-restart".equals(args.getString("phase"));
        start();
    }
    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            QuizDraft sample = new QuizDraft();
            sample.title = "Pagsusulit 🌟";
            expect(sample.title.equals(QuizDraft.decode(sample.encode()).title), "codec");
            Intent intent = new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            screen = (MainActivity) startActivitySync(intent);
            ui = getUiAutomation();
            AccessibilityServiceInfo info = ui.getServiceInfo();
            info.flags |= AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
            ui.setServiceInfo(info);
            if (restartPhase) {
                verifyRestart();
                result.putString("stream", "\nTEACHMATE_ANDROID_RESTART_PASS: new process, private mixed library persists, incomplete and complete quiz and worksheet and complete reviewer and rubric and lesson snapshots recover, review reset\n");
                finish(Activity.RESULT_OK, result);
                return;
            }
            stage = "navigation and cancellation";
            onMain(() -> {
                View root = root();
                EditText title = field(root, "Enter quiz title");
                EditText question = field(root, "Enter a question");
                title.setText("Synthetic test quiz");
                question.setText("First synthetic question");
                button(root, "Add question").performClick();
                expect(text(root, "Question 2 of 2") != null, "add");
                question.setText("Second synthetic question");
                button(root, "Previous").performClick();
                expect(question.getText().toString().equals("First synthetic question"), "retention");
                expect(title.getText().toString().equals("Synthetic test quiz"), "title retention");
                button(root, "Next").performClick();
                expect(question.getText().toString().equals("Second synthetic question"), "next");
                screen.onActivityResult(101, Activity.RESULT_CANCELED, null);
                expect(question.getText().toString().equals("Second synthetic question"), "cancel retained");
                screen.onActivityResult(101, Activity.RESULT_OK, new Intent().setData(Uri.parse("file:///invalid")));
                expect(question.getText().toString().equals("Second synthetic question"), "unsupported URI retained");
                expect(text(root, "Unsupported document location; current draft retained.") != null, "unsafe URI rejected");
                expect(!button(root, "Export student text").isEnabled(), "unreviewed student locked");
                expect(!button(root, "Export teacher text").isEnabled(), "unreviewed teacher locked");
                button(root, "Review completed quiz").performClick();
            });
            clickAppDialog("OK");
            waitStatus("Question 1:");
            stage = "complete and review";
            onMain(() -> {
                completeCurrent("Second synthetic question", 4);
                button(root(), "Previous").performClick();
                completeCurrent("First synthetic question", 2);
            });
            review(false);
            expectLocked(true);
            review(true);
            expectLocked(false);
            onMain(() -> field(root(), "Enter quiz title").setText("Edited title"));
            expectLocked(true);
            onMain(() -> field(root(), "Enter quiz title").setText("Synthetic test quiz"));
            expectLocked(true);
            review(true);
            expectLocked(false);
            stage = "real private draft save";
            saveWithPicker("Save private draft (.json)", "Private draft snapshot saved.");
            expectLocked(false);
            stage = "real student text save";
            saveWithPicker("Export student text", "Student text saved;");
            stage = "real teacher text save";
            saveWithPicker("Export teacher text", "Teacher text saved;");
            stage = "actual quiz Word cancellation and both exports";
            cancelWordPicker("Export student Word");
            saveWithPicker("Export student Word", "Student Word saved;");
            saveWithPicker("Export teacher Word", "Teacher Word saved;");
            stage="actual paired PDF exports";
            saveWithPicker("Export student PDF","Student PDF saved;");
            saveWithPicker("Export teacher PDF","Teacher PDF saved;");
            expectLocked(false);
            stage="reviewed PDF picker cancellation and direct Android print";
            cancelWordPicker("Export student PDF");
            testPrint();
            testPreview();
            testWorkspaceAccessibility();
            stage = "real draft open with replacement cancellation";
            onMain(() -> field(root(), "Enter quiz title").setText("Unsaved replacement"));
            expectLocked(true);
            openWithPicker("teachmate-quiz-draft.json");
            clickAppDialog("Cancel");
            waitStatus("Import cancelled;");
            onMain(() -> expect(field(root(), "Enter quiz title").getText().toString().equals("Unsaved replacement"), "cancelled replacement preserves edits"));
            stage = "real draft open with replacement confirmation";
            openWithPicker("teachmate-quiz-draft.json");
            clickAppDialog("Replace");
            waitStatus("Private draft reopened.");
            expectLocked(true);
            onMain(() -> {
                expect(field(root(), "Enter quiz title").getText().toString().equals("Synthetic test quiz"), "restored title");
                expect(field(root(), "Enter a question").getText().toString().equals("First synthetic question"), "restored first question");
                expect(answerSpinner().getSelectedItemPosition() == 2, "restored first answer");
                button(root(), "Next").performClick();
                expect(field(root(), "Enter a question").getText().toString().equals("Second synthetic question"), "restored second question");
                expect(answerSpinner().getSelectedItemPosition() == 4, "restored second answer");
            });
            review(true);
            expectLocked(false);
            stage = "real invalid import retains reviewed work";
            openWithPicker("teachmate-student-quiz.txt");
            waitStatus("Invalid or unreadable private quiz draft;");
            expectLocked(false);
            onMain(() -> expect(field(root(), "Enter quiz title").getText().toString().equals("Synthetic test quiz"), "invalid import preserves title"));
            stage = "real picker cancellation";
            onMain(() -> button(root(), "Open private quiz draft").performClick());
            cancelDocumentPicker();
            expectLocked(false);
            exerciseLibrary();
            exerciseWorksheet();
            exerciseNewTools();
            exerciseLesson();
            testPageRange();
            exerciseTemplates();
            exerciseSources();
            exerciseDeviceCheck();
            exerciseModelManager();
            result.putString("stream", "\nTEACHMATE_ANDROID_TESTS_PASS: codec, native launch, navigation, retention, review gate, real SAF draft save/open/cancel/replace, real invalid import refusal, separate student/teacher text export, native library save/browse/open/delete, real library backup/restore/cancel/refusal, worksheet native authoring/review/SAF, mixed v2 and legacy v1 restore, reviewer/rubric native authoring/review/SAF, mixed v3 restore, real six Word exports and Word picker cancellation, native lesson authoring and real desktop transfer, lesson text/Word, mixed v4 restore, seven real PDF exports, PDF cancellation, Android print launch/cancel, section jump, page range regression, preview text and paper selection, real alternate paper PDF saves, six paper/orientation renders, rotation and accessible labels, offline template previews/cancel/apply for five tools, five real private template saves, explicit review and export lock, teacher source extraction for five tools, five actual private source saves, source answer isolation and review, device profile and actual bounded CPU baseline, local GGUF header/digest match/mismatch/refusal, real explicit diagnostic report save and draft review retained\nUnrelated Pixel Launcher ANRs dismissed: " + launcherAnrsDismissed + "\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable error) {
            result.putString("stream", "\nTEACHMATE_ANDROID_TESTS_FAIL stage=" + stage + ": " + error
                + "\nActive window: " + hierarchy() + "\n");
            finish(Activity.RESULT_CANCELED, result);
        } finally {
            if (screen != null) screen.finish();
        }
    }
    private void captureScreen(String name)throws Exception{
        android.graphics.Bitmap screenshot=ui.takeScreenshot();
        expect(screenshot!=null,"active screen captured");
        try(java.io.OutputStream out=new java.io.FileOutputStream(new java.io.File(getTargetContext().getNoBackupFilesDir(),name))){
            expect(screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out),"PNG screenshot saved");
        }finally{screenshot.recycle();}
    }
    private void testPrint()throws Exception{
        tapApp("Print student copy");clickAppDialog("Cancel");expectLocked(false);
        tapApp("Print student copy");clickAppDialog("Continue to print");
        long deadline=SystemClock.elapsedRealtime()+TIMEOUT*2;
        boolean opened=false;
        while(SystemClock.elapsedRealtime()<deadline){
            AccessibilityNodeInfo node=ui.getRootInActiveWindow();
            if(node!=null&&String.valueOf(node.getPackageName()).contains("printspooler")){opened=true;break;}
            SystemClock.sleep(200);
        }
        expect(opened,"real Android print spooler opened");
        SystemClock.sleep(1000);captureScreen("teachmate-print-screen.png");
        expect(ui.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK),"cancel direct print");
        deadline=SystemClock.elapsedRealtime()+TIMEOUT;
        while(SystemClock.elapsedRealtime()<deadline){
            AccessibilityNodeInfo node=ui.getRootInActiveWindow();
            if(node!=null&&"org.teachmate.offline".equals(String.valueOf(node.getPackageName()))){expectLocked(false);return;}
            SystemClock.sleep(200);
        }
        throw new AssertionError("return from print spooler");
    }
    private void waitPreview(String status){
        waitNode(false,n->label(n,status),"preview status "+status);
    }
    private void choosePreview(String current,String selected){
        clickAppDialog(current);clickAppDialog(selected);
    }
    private void savePreview(String status){
        clickAppDialog("Save PDF");selectDownloads();
        clickReady(true,n->label(n,"Save")&&idEnds(n,":id/button1"),"preview PDF picker save");
        waitStatus(status);expectLocked(false);
    }
    private void testPreview()throws Exception{
        stage="student preview A4 landscape, accessible text and exact PDF save";
        tapApp("Preview student PDF");waitPreview("Preview page 1 of 1 · Letter · Portrait");
        choosePreview("Letter","A4");waitPreview("Preview page 1 of 1 · A4 · Portrait");
        choosePreview("Portrait","Landscape");waitPreview("Preview page 1 of 1 · A4 · Landscape");
        clickAppDialog("Read page text");
        AccessibilityNodeInfo studentText=waitNode(false,n->String.valueOf(n.getText()).contains("First synthetic question")&&String.valueOf(n.getText()).contains("Second synthetic question"),"student text alternative");
        expect(!String.valueOf(studentText.getText()).contains("Answer Key"),"student preview excludes answer key");
        clickAppDialog("Close text");
        waitPreview("Preview page 1 of 1 · A4 · Landscape");
        captureScreen("teachmate-preview-student.png");
        savePreview("Student PDF saved;");
        stage="teacher preview Legal portrait, private key page and exact PDF save";
        tapApp("Preview teacher PDF");waitPreview("Preview page 1 of 2 · Letter · Portrait");
        choosePreview("Letter","Legal");waitPreview("Preview page 1 of 2 · Legal · Portrait");
        clickAppDialog("Next page");waitPreview("Preview page 2 of 2 · Legal · Portrait");
        clickAppDialog("Read page text");
        AccessibilityNodeInfo key=waitNode(false,n->String.valueOf(n.getText()).contains("Answer Key")&&String.valueOf(n.getText()).contains("1. B")&&String.valueOf(n.getText()).contains("2. D"),"private key text alternative");
        expect(!String.valueOf(key.getText()).contains("First synthetic question"),"key begins on its own page");
        clickAppDialog("Close text");
        waitPreview("Preview page 2 of 2 · Legal · Portrait");
        captureScreen("teachmate-preview-teacher.png");
        clickAppDialog("Previous page");waitPreview("Preview page 1 of 2 · Legal · Portrait");
        savePreview("Teacher PDF saved;");
        stage="preview print settings and cancellation retain authorization";
        tapApp("Preview student PDF");waitPreview("Preview page 1 of 1 · Letter · Portrait");
        choosePreview("Letter","A4");waitPreview("Preview page 1 of 1 · A4 · Portrait");
        clickAppDialog("Print");
        waitNode(false,n->String.valueOf(n.getText()).contains("Initial paper: A4 · Portrait"),"preview print paper confirmation");
        clickAppDialog("Cancel");expectLocked(false);
        tapApp("Preview student PDF");waitPreview("Preview page 1 of 1 · Letter · Portrait");
        clickAppDialog("Close");expectLocked(false);
    }
    private void testWorkspaceAccessibility()throws Exception{
        stage="workspace accessible labels and rotation";
        onMain(()->{
            View titleLabel=text(root(),"Quiz title");
            expect(titleLabel!=null&&titleLabel.getLabelFor()==field(root(),"Enter quiz title").getId(),"associated title label");
            expect(android.os.Build.VERSION.SDK_INT<28||titleLabel.isAccessibilityHeading(),"heading semantics");
            expect(button(root(),"Tools")!=null&&button(root(),"Editor")!=null&&button(root(),"Files")!=null&&button(root(),"Review")!=null,"all workspace shortcuts");
        });
        tapApp("Tools");SystemClock.sleep(400);
        captureScreen("teachmate-tools-screen.png");
        try{
            expect(ui.setRotation(UiAutomation.ROTATION_FREEZE_90),"rotate request");
            long deadline=SystemClock.elapsedRealtime()+TIMEOUT;
            while(SystemClock.elapsedRealtime()<deadline&&screen.getResources().getConfiguration().orientation!=android.content.res.Configuration.ORIENTATION_LANDSCAPE)SystemClock.sleep(200);
            expect(screen.getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE,"landscape configuration");
            onMain(()->expect(field(root(),"Enter quiz title").getText().toString().equals("Synthetic test quiz"),"draft after rotation"));
            expectLocked(false);
            tapApp("Editor");SystemClock.sleep(400);captureScreen("teachmate-landscape-screen.png");
        }finally{
            ui.setRotation(UiAutomation.ROTATION_FREEZE_0);
            long deadline=SystemClock.elapsedRealtime()+TIMEOUT;
            while(SystemClock.elapsedRealtime()<deadline&&screen.getResources().getConfiguration().orientation!=android.content.res.Configuration.ORIENTATION_PORTRAIT)SystemClock.sleep(200);
            ui.setRotation(UiAutomation.ROTATION_UNFREEZE);
        }
        expect(screen.getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_PORTRAIT,"portrait restored");
        expectLocked(false);
    }
    private void testPageRange()throws Exception{
        stage="long PDF wrapping and page range rendering";
        LessonDraft d=new LessonDraft();d.topic="Synthetic pagination test";
        for(int i=0;i<d.itemCount();i++){
            if(LessonDraft.isList(i))d.entries(i).set(0,"List item "+i);
            else {
                StringBuilder line=new StringBuilder();
                for(int j=0;j<(i==5?72:1);j++)line.append("Section "+i+" unique line "+j+" with words to wrap safely across the available width. MMMMMMMMMMMMMMMMMMM.\n");
                d.setSection(i,line.toString());
            }
        }
        ReviewGate gate=new ReviewGate();gate.approve(d);PdfPlan plan=gate.preparePdf(d,false);
        PdfExport.Pages pages=PdfExport.layout(plan,PdfExport.Spec.letter(),null);
        expect(pages.count()>2,"multiple pages");
        java.io.File dir=getTargetContext().getNoBackupFilesDir();
        try(java.io.OutputStream out=new java.io.FileOutputStream(new java.io.File(dir,"pagination-full.pdf"))){
            PdfExport.write(pages,new android.print.PageRange[]{android.print.PageRange.ALL_PAGES},out,null);
        }
        try(java.io.OutputStream out=new java.io.FileOutputStream(new java.io.File(dir,"pagination-range.pdf"))){
            android.print.PageRange[] actual=PdfExport.write(pages,new android.print.PageRange[]{new android.print.PageRange(1,1)},out,null);
            expect(actual.length==1&&actual[0].getStart()==1&&actual[0].getEnd()==1,"selected range only");
        }
        for(PdfPaper.Size size:PdfPaper.Size.values())for(boolean landscape:new boolean[]{false,true}){
            PdfPaper paper=new PdfPaper(size,landscape);
            PdfExport.Spec nativePrint=PdfExport.Spec.print(PdfExport.attributes(paper));
            expect(nativePrint.width==paper.width()&&nativePrint.height==paper.height(),"print and preview media dimensions "+paper.label());
            PdfExport.Pages layout=PdfExport.layout(plan,PdfExport.Spec.paper(paper),null);
            expect(layout.count()>1,"stress pages "+paper.label());
            android.graphics.Bitmap preview=PdfExport.preview(layout,0,null);
            try{expect(preview.getWidth()<=1441&&preview.getHeight()<=1441,"bounded preview bitmap");}
            finally{preview.recycle();}
            expect(PdfExport.pageText(layout,0).contains("Synthetic pagination test"),"text alternative first page");
            try(java.io.OutputStream out=new java.io.FileOutputStream(new java.io.File(dir,paper.filename("paper-stress.pdf")))){
                PdfExport.write(layout,new android.print.PageRange[]{android.print.PageRange.ALL_PAGES},out,null);
            }
        }
    }
    private void tapApp(String name) { onMain(() -> button(root(), name).performClick()); }
    private void selectSnapshot(String label) {
        tapApp("Browse private library");
        clickListRow(label);
    }
    private void clickListRow(String label) {
        long deadline = SystemClock.elapsedRealtime() + TIMEOUT;
        boolean forward = false;
        while (SystemClock.elapsedRealtime() < deadline) {
            AccessibilityNodeInfo root = ui.getRootInActiveWindow();
            if (root != null && "org.teachmate.offline".equals(String.valueOf(root.getPackageName()))) {
                AccessibilityNodeInfo target = findNode(root,n -> label(n,label) && n.isVisibleToUser());
                if (target != null) { if(tryClick(target))return; SystemClock.sleep(250); continue; }
                AccessibilityNodeInfo list = findNode(root,n -> n.isScrollable() && "android.widget.ListView".equals(String.valueOf(n.getClassName())));
                if (list != null && !list.performAction(forward ? AccessibilityNodeInfo.ACTION_SCROLL_FORWARD : AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)) forward=true;
            }
            SystemClock.sleep(300);
        }
        throw new AssertionError("Missing dialog list row "+label);
    }
    private void restoreWithPicker(String file) {
        tapApp("Restore private library");
        selectDownloads();
        clickLocalFile(file);
    }
    private void checkTitle(String expected) {
        onMain(() -> expect(field(root(), "Enter quiz title").getText().toString().equals(expected), "expected editor title: " + expected));
    }
    private static String rowLabel(int index, String title) { return index + ". " + title + " · 2 question(s) · English"; }
    private void exerciseLibrary() {
        stage = "save complete reviewed library snapshot";
        tapApp("Save to private library");
        waitStatus("Private library snapshot saved (1 of 30).");
        expectLocked(false);
        stage = "save incomplete independent snapshot";
        onMain(() -> {
            field(root(), "Enter quiz title").setText("Unfinished synthetic draft");
            field(root(), "Enter a question").setText("");
            answerSpinner().setSelection(0);
        });
        expectLocked(true);
        tapApp("Save to private library");
        waitStatus("Private library snapshot saved (2 of 30).");
        stage = "real library backup";
        saveWithPicker("Backup private library", "Private library backup saved.");
        stage = "browse and cancel library replacement";
        selectSnapshot(rowLabel(2, "Synthetic test quiz"));
        clickAppDialog("Open snapshot");
        clickAppDialog("Cancel");
        waitStatus("Library open cancelled;");
        checkTitle("Unfinished synthetic draft");
        stage = "browse and reopen complete library snapshot";
        selectSnapshot(rowLabel(2, "Synthetic test quiz"));
        clickAppDialog("Open snapshot");
        clickAppDialog("Replace");
        waitStatus("Private library snapshot reopened.");
        checkTitle("Synthetic test quiz");
        expectLocked(true);
        onMain(() -> {
            expect(field(root(), "Enter a question").getText().toString().equals("First synthetic question"), "library first question exact");
            expect(answerSpinner().getSelectedItemPosition() == 2, "library first answer exact");
            button(root(), "Next").performClick();
            expect(field(root(), "Enter a question").getText().toString().equals("Second synthetic question"), "library second question exact");
            expect(answerSpinner().getSelectedItemPosition() == 4, "library second answer exact");
        });
        review(true);
        expectLocked(false);
        stage = "cancel library deletion";
        selectSnapshot(rowLabel(1, "Unfinished synthetic draft"));
        clickAppDialog("Delete snapshot");
        clickAppDialog("Cancel");
        waitStatus("Library deletion cancelled;");
        expectLocked(false);
        stage = "confirm library deletion";
        selectSnapshot(rowLabel(1, "Unfinished synthetic draft"));
        clickAppDialog("Delete snapshot");
        clickAppDialog("Delete");
        waitStatus("Private library snapshot deleted;");
        expectLocked(false);
        selectSnapshot(rowLabel(1, "Synthetic test quiz"));
        clickAppDialog("Cancel");
        waitStatus("Library browsing cancelled;");
        stage = "invalid library restore refuses individual draft";
        restoreWithPicker("teachmate-quiz-draft.json");
        waitStatus("Invalid or unreadable private library backup;");
        expectLocked(false);
        stage = "cancel valid library restore";
        restoreWithPicker("teachmate-private-library.tmlib");
        clickAppDialog("Cancel");
        waitStatus("Library restore cancelled;");
        expectLocked(false);
        selectSnapshot(rowLabel(1, "Synthetic test quiz"));
        clickAppDialog("Cancel");
        waitStatus("Library browsing cancelled;");
        stage = "confirm actual library backup restore";
        restoreWithPicker("teachmate-private-library.tmlib");
        clickAppDialog("Restore library");
        waitStatus("Private library restored (2 snapshots);");
        checkTitle("Synthetic test quiz");
        expectLocked(false);
        stage = "restored incomplete library snapshot";
        selectSnapshot(rowLabel(1, "Unfinished synthetic draft"));
        clickAppDialog("Open snapshot");
        clickAppDialog("Replace");
        waitStatus("Private library snapshot reopened.");
        checkTitle("Unfinished synthetic draft");
        expectLocked(true);
        onMain(() -> {
            button(root(), "Next").performClick();
            expect(field(root(), "Enter a question").getText().toString().isEmpty(), "incomplete question retained");
            expect(answerSpinner().getSelectedItemPosition() == 0, "unselected answer retained");
        });
    }
    private static String worksheetLabel(int index, String title) { return index + ". " + title + " · 2 activities · Filipino"; }
    private void checkWorksheetTitle(String expected) {
        onMain(() -> expect(field(root(), "Enter worksheet title").getText().toString().equals(expected), "expected worksheet title: " + expected));
    }
    private void worksheetReview(boolean confirm) {
        tapApp("Review completed worksheet");
        clickAppDialog(confirm ? "Confirm review" : "Cancel");
        if (confirm) waitStatus("Teacher review confirmed");
    }
    private void openWorksheetFile(String file) {
        tapApp("Open private worksheet draft");
        selectDownloads();
        clickLocalFile(file);
    }
    private void resumeSnapshot(String label) {
        selectSnapshot(label);
        clickAppDialog("Open snapshot");
        clickAppDialog("Replace");
        waitStatus("Private library snapshot reopened.");
        expectLocked(true);
    }
    private void exerciseWorksheet() {
        stage = "cancel workspace switch";
        tapApp("Open worksheet maker");
        clickAppDialog("Cancel");
        checkTitle("Unfinished synthetic draft");
        stage = "open native worksheet editor";
        tapApp("Open worksheet maker");
        clickAppDialog("Switch");
        waitStatus("Blank worksheet ready.");
        checkWorksheetTitle("");
        expectLocked(true);
        tapApp("Review completed worksheet");
        clickAppDialog("OK");
        waitStatus("Enter a worksheet title.");
        stage = "worksheet activity navigation and duplicate review rejection";
        onMain(() -> {
            View root = root();
            field(root, "Enter worksheet title").setText("Synthetic worksheet");
            field(root, "Enter worksheet instructions").setText("Sagutin ang bawat gawain.");
            Spinner language = (Spinner)find(root, v -> v instanceof Spinner && ((Spinner)v).getCount() == 2);
            language.setSelection(1);
            field(root, "Enter activity text").setText("First synthetic activity");
            field(root, "Enter expected answer").setText("Private synthetic answer one");
            button(root, "Add activity").performClick();
            expect(text(root, "Activity 2 of 2") != null, "worksheet add");
            field(root, "Enter activity text").setText("First synthetic activity");
            field(root, "Enter expected answer").setText("Private synthetic answer two");
            button(root, "Previous").performClick();
            expect(field(root, "Enter expected answer").getText().toString().equals("Private synthetic answer one"), "worksheet first answer retained");
            expect(field(root, "Enter worksheet instructions").getText().toString().equals("Sagutin ang bawat gawain."), "instructions retained");
            button(root, "Next").performClick();
            expect(field(root, "Enter expected answer").getText().toString().equals("Private synthetic answer two"), "second worksheet answer retained");
        });
        tapApp("Review completed worksheet");
        clickAppDialog("OK");
        waitStatus("Activity 2:");
        onMain(() -> field(root(), "Enter activity text").setText("Second synthetic activity"));
        stage = "worksheet activity deletion cancellation and confirmation";
        tapApp("Add activity");
        tapApp("Delete activity");
        clickAppDialog("Cancel");
        onMain(() -> expect(text(root(), "Activity 3 of 3") != null, "cancelled worksheet delete"));
        tapApp("Delete activity");
        clickAppDialog("Delete");
        onMain(() -> {
            expect(text(root(), "Activity 2 of 2") != null, "confirmed worksheet delete");
            expect(field(root(), "Enter activity text").getText().toString().equals("Second synthetic activity"), "previous worksheet item retained");
        });
        worksheetReview(false);
        expectLocked(true);
        worksheetReview(true);
        expectLocked(false);
        onMain(() -> field(root(), "Enter worksheet instructions").setText("Edited instructions"));
        expectLocked(true);
        onMain(() -> field(root(), "Enter worksheet instructions").setText("Sagutin ang bawat gawain."));
        expectLocked(true);
        worksheetReview(true);
        stage = "actual worksheet draft and student/teacher exports";
        saveWithPicker("Save private draft (.json)", "Private draft snapshot saved.");
        saveWithPicker("Export student text", "Student text saved;");
        saveWithPicker("Export teacher text", "Teacher text saved;");
        stage = "actual worksheet Word exports";
        saveWithPicker("Export student Word", "Student Word saved;");
        saveWithPicker("Export teacher Word", "Teacher Word saved;");
            stage="actual paired PDF exports";
            saveWithPicker("Export student PDF","Student PDF saved;");
            saveWithPicker("Export teacher PDF","Teacher PDF saved;");
        expectLocked(false);
        stage = "worksheet refuses quiz JSON";
        openWorksheetFile("teachmate-quiz-draft.json");
        waitStatus("Invalid or unreadable private worksheet draft;");
        expectLocked(false);
        checkWorksheetTitle("Synthetic worksheet");
        stage = "worksheet actual reopen cancel and confirm";
        onMain(() -> field(root(), "Enter worksheet title").setText("Unsaved worksheet"));
        expectLocked(true);
        openWorksheetFile("teachmate-worksheet-draft.json");
        clickAppDialog("Cancel");
        waitStatus("Import cancelled;");
        checkWorksheetTitle("Unsaved worksheet");
        openWorksheetFile("teachmate-worksheet-draft.json");
        clickAppDialog("Replace");
        waitStatus("Private draft reopened.");
        expectLocked(true);
        checkWorksheetTitle("Synthetic worksheet");
        onMain(() -> {
            expect(field(root(), "Enter activity text").getText().toString().equals("First synthetic activity"), "reopened activity");
            expect(field(root(), "Enter expected answer").getText().toString().equals("Private synthetic answer one"), "reopened worksheet answer");
            button(root(), "Next").performClick();
            expect(field(root(), "Enter activity text").getText().toString().equals("Second synthetic activity"), "reopened second activity");
            expect(field(root(), "Enter expected answer").getText().toString().equals("Private synthetic answer two"), "reopened second answer");
        });
        worksheetReview(true);
        stage = "save complete worksheet in mixed library";
        tapApp("Save to private library");
        waitStatus("Private library snapshot saved (3 of 30).");
        expectLocked(false);
        stage = "save incomplete worksheet in mixed library";
        onMain(() -> {
            field(root(), "Enter worksheet title").setText("Unfinished worksheet");
            field(root(), "Enter activity text").setText("");
            field(root(), "Enter expected answer").setText("");
        });
        expectLocked(true);
        tapApp("Save to private library");
        waitStatus("Private library snapshot saved (4 of 30).");
        stage = "actual v2 mixed backup";
        saveWithPicker("Backup private library", "Private library backup saved.");
        stage = "actual backwards compatible v1 library restore";
        restoreWithPicker("teachmate-private-library.tmlib");
        clickAppDialog("Restore library");
        waitStatus("Private library restored (2 snapshots);");
        checkWorksheetTitle("Unfinished worksheet");
        selectSnapshot(rowLabel(1, "Unfinished synthetic draft"));
        clickAppDialog("Cancel");
        waitStatus("Library browsing cancelled;");
        stage = "actual mixed v2 library restore";
        restoreWithPicker("teachmate-private-library-v2.tmlib");
        clickAppDialog("Restore library");
        waitStatus("Private library restored (4 snapshots);");
        checkWorksheetTitle("Unfinished worksheet");
        stage = "cross-tool library replacement cancellation and confirmation";
        selectSnapshot(rowLabel(4, "Synthetic test quiz"));
        clickAppDialog("Open snapshot");
        clickAppDialog("Cancel");
        waitStatus("Library open cancelled;");
        checkWorksheetTitle("Unfinished worksheet");
        resumeSnapshot(rowLabel(4, "Synthetic test quiz"));
        checkTitle("Synthetic test quiz");
        resumeSnapshot(worksheetLabel(2,"Synthetic worksheet"));
        checkWorksheetTitle("Synthetic worksheet");
        onMain(() -> expect(field(root(), "Enter expected answer").getText().toString().equals("Private synthetic answer one"), "cross tool worksheet reopened"));
    }
    private void checkToolTitle(String tool,String expected) {
        onMain(() -> expect(field(root(), "Enter "+tool+" title").getText().toString().equals(expected),"expected "+tool+" title: "+expected));
    }
    private void toolReview(String tool) {
        tapApp("Review completed "+tool);clickAppDialog("Confirm review");waitStatus("Teacher review confirmed");expectLocked(false);
    }
    private void openToolFile(String tool,String file) {
        tapApp("Open private "+tool+" draft");selectDownloads();clickLocalFile(file);
    }
    private static String newToolLabel(int position,String title,String plural) {
        return position+". "+title+" · 2 "+plural+" · English";
    }
    private void exerciseNewTools() {
        stage="reviewer native authoring";
        tapApp("Open reviewer maker");clickAppDialog("Switch");waitStatus("Blank reviewer ready.");
        expectLocked(true);
        onMain(() -> {
            field(root(),"Enter reviewer title").setText("Synthetic reviewer");
            field(root(),"Enter reviewer overview").setText("Review the concepts.");
            field(root(),"Enter concept text").setText("First concept");
            field(root(),"Enter explanation").setText("First explanation");
            button(root(),"Add concept").performClick();
            field(root(),"Enter concept text").setText("First concept");
            field(root(),"Enter explanation").setText("Second explanation");
        });
        tapApp("Review completed reviewer");clickAppDialog("OK");waitStatus("Concept 2: concept duplicates");
        expectLocked(true);
        onMain(() -> field(root(),"Enter concept text").setText("Second concept"));
        toolReview("reviewer");
        onMain(() -> field(root(),"Enter explanation").setText("Temporary edit"));expectLocked(true);
        onMain(() -> field(root(),"Enter explanation").setText("Second explanation"));expectLocked(true);
        toolReview("reviewer");
        stage="reviewer actual local JSON/text and wrong-kind refusal";
        saveWithPicker("Save private draft (.json)","Private draft snapshot saved.");
        saveWithPicker("Export reviewer text","Reviewer text saved.");
        stage="actual reviewer Word export";
        saveWithPicker("Export reviewer Word","Reviewer Word saved.");
        saveWithPicker("Export reviewer PDF","Reviewer PDF saved.");
        openToolFile("reviewer","teachmate-worksheet-draft.json");
        waitStatus("Invalid or unreadable private reviewer draft;");expectLocked(false);
        onMain(() -> field(root(),"Enter reviewer title").setText("Unsaved reviewer"));expectLocked(true);
        openToolFile("reviewer","teachmate-reviewer-draft.json");clickAppDialog("Cancel");waitStatus("Import cancelled;");
        checkToolTitle("reviewer","Unsaved reviewer");
        openToolFile("reviewer","teachmate-reviewer-draft.json");clickAppDialog("Replace");waitStatus("Private draft reopened.");
        checkToolTitle("reviewer","Synthetic reviewer");expectLocked(true);
        onMain(() -> {
            expect(field(root(),"Enter concept text").getText().toString().equals("First concept"),"reviewer first concept restored");
            button(root(),"Next").performClick();
            expect(field(root(),"Enter explanation").getText().toString().equals("Second explanation"),"reviewer second explanation restored");
        });
        tapApp("Save to private library");waitStatus("Private library snapshot saved (5 of 30).");
        stage="rubric bounded native authoring and review";
        tapApp("Open rubric maker");clickAppDialog("Switch");waitStatus("Blank rubric ready.");
        expectLocked(true);
        onMain(() -> {
            expect(!button(root(),"Delete criterion").isEnabled(),"minimum two criteria");
            field(root(),"Enter rubric title").setText("Synthetic rubric");
            field(root(),"Enter scoring instructions").setText("Assess the work.");
            field(root(),"Enter criterion name").setText("Criterion one");
            for(int i=4;i>=1;i--)field(root(),"Descriptor ("+i+" points)").setText("First descriptor "+i);
            button(root(),"Next").performClick();
            field(root(),"Enter criterion name").setText("Criterion two");
            for(int i=4;i>=1;i--)field(root(),"Descriptor ("+i+" points)").setText("Second descriptor "+i);
            field(root(),"Descriptor (3 points)").setText("Second descriptor 4");
        });
        tapApp("Review completed rubric");clickAppDialog("OK");waitStatus("Criterion 2: complete four distinct descriptors.");
        expectLocked(true);
        onMain(() -> field(root(),"Descriptor (3 points)").setText("Second descriptor 3"));
        toolReview("rubric");
        onMain(() -> field(root(),"Level 4 label").setText("Changed"));expectLocked(true);
        onMain(() -> field(root(),"Level 4 label").setText("Excellent"));expectLocked(true);
        toolReview("rubric");
        stage="rubric actual local JSON/text and replacement";
        saveWithPicker("Save private draft (.json)","Private draft snapshot saved.");
        saveWithPicker("Export rubric text","Rubric text saved.");
        stage="actual rubric Word export";
        saveWithPicker("Export rubric Word","Rubric Word saved.");
        saveWithPicker("Export rubric PDF","Rubric PDF saved.");
        onMain(() -> field(root(),"Enter rubric title").setText("Unsaved rubric"));
        openToolFile("rubric","teachmate-rubric-draft.json");clickAppDialog("Replace");waitStatus("Private draft reopened.");
        checkToolTitle("rubric","Synthetic rubric");expectLocked(true);
        onMain(() -> {
            expect(field(root(),"Descriptor (4 points)").getText().toString().equals("First descriptor 4"),"rubric first descriptor restored");
            button(root(),"Next").performClick();
            expect(field(root(),"Descriptor (1 points)").getText().toString().equals("Second descriptor 1"),"rubric second descriptor restored");
        });
        tapApp("Save to private library");waitStatus("Private library snapshot saved (6 of 30).");
        stage="v3 actual backup and v2/v3 restore";
        saveWithPicker("Backup private library","Private library backup saved.");
        restoreWithPicker("teachmate-private-library-v2.tmlib");clickAppDialog("Restore library");waitStatus("Private library restored (4 snapshots);");
        checkToolTitle("rubric","Synthetic rubric");
        restoreWithPicker("teachmate-private-library-v3.tmlib");clickAppDialog("Restore library");waitStatus("Private library restored (6 snapshots);");
        resumeSnapshot(newToolLabel(2,"Synthetic reviewer","concepts"));checkToolTitle("reviewer","Synthetic reviewer");
        resumeSnapshot(newToolLabel(1,"Synthetic rubric","criteria"));checkToolTitle("rubric","Synthetic rubric");
    }
    private Spinner lessonSpinner(String first){
        return (Spinner)find(root(),v->v instanceof Spinner&&first.equals(((Spinner)v).getItemAtPosition(0)));
    }
    private void openDesktopLesson(String file){
        tapApp("Import desktop lesson backup");selectDownloads();clickLocalFile(file);
    }
    private void exerciseLesson() throws Exception{
        stage="lesson native fixed-section authoring";
        tapApp("Open lesson maker");clickAppDialog("Switch");waitStatus("Blank lesson ready.");
        expectLocked(true);
        onMain(()->{
            field(root(),"Enter lesson title").setText("Synthetic lesson");
            lessonSpinner("Grade 4").setSelection(2);
            ((Spinner)find(root(),v->v instanceof Spinner&&((Spinner)v).getCount()==6)).setSelection(3);
            lessonSpinner("ILAW").setSelection(1);
            field(root(),"Enter lesson section").setText("Explain the water cycle.");
        });
        tapApp("Review completed lesson");clickAppDialog("OK");waitStatus("Learning Objectives:");expectLocked(true);
        onMain(()->{
            button(root(),"Next").performClick();
            field(root(),"List item 1").setText("Identify evaporation and condensation.");
            button(root(),"Add list item").performClick();
            field(root(),"List item 2").setText("Describe how water returns to Earth.");
            button(root(),"Add list item").performClick();
            field(root(),"List item 3").setText("Temporary item");
        });
        tapApp("Remove last item");clickAppDialog("Remove");
        onMain(()->{
            expect(field(root(),"List item 3").getVisibility()==View.GONE,"last list item removed");
            button(root(),"Next").performClick();
            field(root(),"Enter lesson section").setText("Learners observe everyday changes in water.");
            button(root(),"Next").performClick();
            field(root(),"List item 1").setText("Water cycle diagram");
            button(root(),"Add list item").performClick();
            field(root(),"List item 2").setText("Paper and pencils");
            String[] texts={"Ask learners where puddles go.","Describe evaporation, condensation and precipitation.",
                "Label a diagram together.","Draw and label an individual diagram.",
                "Explain the three stages in a short response.","Observe and record a water-related change at home.",
                "Use picture cards to revisit each stage.","Compare the water cycle in two local settings."};
            for(String value:texts){button(root(),"Next").performClick();field(root(),"Enter lesson section").setText(value);}
            expect(text(root(),"Section 12 of 12")!=null,"last section");
            expect(!button(root(),"Next").isEnabled(),"fixed section boundary");
        });
        toolReview("lesson");
        onMain(()->lessonSpinner("ILAW").setSelection(0));expectLocked(true);
        onMain(()->lessonSpinner("ILAW").setSelection(1));expectLocked(true);
        toolReview("lesson");
        stage="lesson jump navigation retains reviewed snapshot";
        tapApp("Jump to section");clickListRow("1. Learning Competency");
        onMain(()->expect(text(root(),"Section 1 of 12")!=null,"jump first section"));
        expectLocked(false);
        tapApp("Editor");
        SystemClock.sleep(600);
        captureScreen("teachmate-lesson-screen.png");
        stage="lesson actual private JSON, classroom text and Word, private desktop export";
        saveWithPicker("Save private draft (.json)","Private draft snapshot saved.");
        saveWithPicker("Export lesson text","Lesson text saved.");
        cancelWordPicker("Export lesson Word");
        saveWithPicker("Export lesson Word","Lesson Word saved.");
        saveWithPicker("Export lesson PDF","Lesson PDF saved.");
        saveWithPicker("Export desktop lesson backup","Private desktop lesson backup saved.");
        openDesktopLesson("teachmate-private-library-v3.tmlib");waitStatus("Invalid desktop lesson file;");expectLocked(false);
        stage="lesson real desktop import cancel and replace";
        onMain(()->field(root(),"Enter lesson title").setText("Unsaved lesson"));
        openDesktopLesson("teachmate-desktop-lesson.json");clickAppDialog("Cancel");waitStatus("Import cancelled;");
        checkToolTitle("lesson","Unsaved lesson");
        openDesktopLesson("teachmate-desktop-lesson.json");clickAppDialog("Replace");waitStatus("Desktop lesson imported.");
        checkToolTitle("lesson","Synthetic lesson");expectLocked(true);
        onMain(()->{
            expect(lessonSpinner("Grade 4").getSelectedItemPosition()==2,"grade transfer");
            expect(lessonSpinner("ILAW").getSelectedItemPosition()==1,"format transfer");
            expect(field(root(),"Enter lesson section").getText().toString().equals("Explain the water cycle."),"competency transfer");
            button(root(),"Next").performClick();
            expect(field(root(),"List item 2").getText().toString().equals("Describe how water returns to Earth."),"objectives transfer");
        });
        stage="lesson private JSON reopen and mixed library v4";
        openToolFile("lesson","teachmate-lesson-draft.json");clickAppDialog("Replace");waitStatus("Private draft reopened.");expectLocked(true);
        tapApp("Save to private library");waitStatus("Private library snapshot saved (7 of 30).");
        saveWithPicker("Backup private library","Private library backup saved.");
        restoreWithPicker("teachmate-private-library-v3.tmlib");clickAppDialog("Restore library");waitStatus("Private library restored (6 snapshots);");
        checkToolTitle("lesson","Synthetic lesson");
        restoreWithPicker("teachmate-private-library-v4.tmlib");clickAppDialog("Restore library");waitStatus("Private library restored (7 snapshots);");
        resumeSnapshot("1. Synthetic lesson · 12 sections · English");checkToolTitle("lesson","Synthetic lesson");expectLocked(true);
    }
    private void putText(boolean documents,Predicate<AccessibilityNodeInfo> match,String value,String description){
        AccessibilityNodeInfo node=waitNode(documents,n->n.isEditable()&&match.test(n),description);
        Bundle args=new Bundle();args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,value);
        expect(node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,args),"set "+description);
    }
    private void templateTopic(String value){
        putText(false,n->"Enter template topic".equals(String.valueOf(n.getHintText())),value,"template topic");
    }
    private void startTemplate(String topic,boolean filipino){
        tapApp("Start offline template");templateTopic(topic);
        if(filipino){clickAppDialog("English");clickAppDialog("Filipino");}
    }
    private void previewProposal(){
        clickAppDialog("Preview template");
        waitNode(false,n->label(n,"Review template proposal"),"template proposal dialog");
    }
    private void captureTemplateScreen(String title,String file)throws Exception{
        waitNode(false,n->label(n,title),"template dialog visible before screenshot");
        // Wait out platform window/spinner transitions; an accepted accessibility
        // action alone does not mean the new dialog has finished compositing.
        waitForIdleSync();SystemClock.sleep(750);
        waitNode(false,n->label(n,title),"settled template dialog");
        captureScreen(file);
    }
    private void saveNamedTemplate(String filename){
        tapApp("Save private draft (.json)");selectDownloads();
        String tool=filename.substring(filename.indexOf('-')+1,filename.length()-".json".length());
        String suggested="teachmate-"+tool+"-draft";
        // Match the observed app-suggested filename on an editable DocumentsUI control;
        // provider resource IDs vary across API images.
        putText(true,n->label(n,suggested+".json")||label(n,suggested),filename,"private template filename");
        waitNode(true,n->n.isEditable()&&(label(n,filename)||label(n,filename.substring(0,filename.length()-5))),"edited filename");
        clickReady(true,n->label(n,"Save")&&idEnds(n,":id/button1"),"save template private JSON");
        waitStatus("Private draft snapshot saved.");expectLocked(true);
    }
    private void exerciseTemplates()throws Exception{
        stage="template invalid input, settings cancellation, preview cancellation and reviewed draft retained";
        toolReview("lesson");expectLocked(false);
        startTemplate("",false);clickAppDialog("Preview template");
        // The validation error does not dismiss the input or mutate the existing draft.
        waitNode(false,n->label(n,"Offline template · lesson"),"invalid template retains form");
        clickAppDialog("Cancel");checkToolTitle("lesson","Synthetic lesson");expectLocked(false);
        startTemplate("Synthetic template lesson",true);
        putText(false,n->"Enter general learner context".equals(String.valueOf(n.getHintText())),"Mixed readiness; use picture cards.","lesson learner context");
        previewProposal();captureTemplateScreen("Review template proposal","teachmate-template-lesson-preview.png");
        clickAppDialog("Cancel");checkToolTitle("lesson","Synthetic lesson");expectLocked(false);
        onMain(()->expect(field(root(),"Enter lesson section").getText().toString().equals("Explain the water cycle."),"cancelled proposal keeps competency"));
        stage="lesson template explicit apply, metadata, context and export refusal";
        startTemplate("Synthetic template lesson",true);
        putText(false,n->"Enter general learner context".equals(String.valueOf(n.getHintText())),"Mixed readiness; use picture cards.","lesson learner context");
        previewProposal();clickAppDialog("Apply template");waitStatus("Template applied.");
        checkToolTitle("lesson","Synthetic template lesson");expectLocked(true);
        onMain(()->{
            expect(field(root(),"Enter lesson section").getText().length()==0,"competency empty");
            expect(lessonSpinner("Grade 4").getSelectedItemPosition()==2,"template grade preserved");
            expect(lessonSpinner("ILAW").getSelectedItemPosition()==1,"template format preserved");
            button(root(),"Next").performClick();
            expect(field(root(),"List item 1").getText().toString().startsWith("Ipaliwanag"),"Filipino lesson objectives");
            button(root(),"Next").performClick();
            expect(field(root(),"Enter lesson section").getText().toString().equals("Mixed readiness; use picture cards."),"context teacher supplied");
        });
        tapApp("Review completed lesson");clickAppDialog("OK");waitStatus("Learning Competency:");expectLocked(true);
        saveNamedTemplate("template-lesson.json");
        for(String name:new String[]{"quiz","worksheet","reviewer","rubric"}){
            stage="template "+name+" preview, apply, lock, private save";
            tapApp("Open "+name+" maker");clickAppDialog("Switch");waitStatus("Blank "+name+" ready.");
            startTemplate("Synthetic template "+name,name.equals("quiz")||name.equals("reviewer"));
            if(name.equals("quiz"))captureTemplateScreen("Offline template · quiz","teachmate-template-input.png");
            previewProposal();
            if(name.equals("quiz"))captureTemplateScreen("Review template proposal","teachmate-template-quiz-preview.png");
            clickAppDialog("Apply template");waitStatus("Template applied.");expectLocked(true);
            checkToolTitle(name,"Synthetic template "+name);
            onMain(()->{
                if(name.equals("quiz")){
                    expect(field(root(),"Enter a question").getText().toString().startsWith("Alin"),"localized stems");
                    expect(field(root(),"Choice A").getText().length()==0&&answerSpinner().getSelectedItemPosition()==0,"choice and key missing");
                }else if(name.equals("worksheet"))expect(field(root(),"Enter expected answer").getText().length()==0,"expected answer missing");
                else if(name.equals("reviewer"))expect(field(root(),"Enter explanation").getText().length()==0,"explanation missing");
                else expect(field(root(),"Descriptor (4 points)").getText().length()==0,"descriptor missing");
            });
            tapApp("Review completed "+name);clickAppDialog("OK");expectLocked(true);
            saveNamedTemplate("template-"+name+".json");
        }
        stage="template quiz reopen, explicit completion and teacher review";
        tapApp("Open quiz maker");clickAppDialog("Switch");waitStatus("Blank quiz ready.");
        openWithPicker("template-quiz.json");clickAppDialog("Replace");waitStatus("Private draft reopened.");expectLocked(true);
        onMain(()->{
            completeCurrent("Synthetic completed first question",2);
            button(root(),"Next").performClick();
            completeCurrent("Synthetic completed second question",4);
        });
        review(true);expectLocked(false);
        onMain(()->field(root(),"Enter quiz title").setText("Edited template"));
        expectLocked(true);
    }
    private static final String SOURCE_PAIRS="Water | A liquid used by living things.\nAir | A mixture of gases.\nSoil | Material that supports many plants.\nSunlight | Light from the sun.";
    private static final String RUBRIC_PAIRS="Accuracy | Explains each fact correctly.\nClarity | Uses clear language.\nCompleteness | Covers all supplied concepts.\nOrganization | Arranges ideas logically.";
    private void sourceField(String hint,String value){
        Predicate<AccessibilityNodeInfo> match=n->n.isEditable()&&hint.equals(String.valueOf(n.getHintText()));
        // Scroll the form if the input falls outside the current dialog viewport.
        for(int i=0;i<4;i++){
            AccessibilityNodeInfo root=ui.getRootInActiveWindow();
            if(root!=null&&"org.teachmate.offline".equals(String.valueOf(root.getPackageName()))){
                if(findNode(root,match)!=null)break;
                AccessibilityNodeInfo scroll=findNode(root,n->n.isScrollable()&&"android.widget.ScrollView".equals(String.valueOf(n.getClassName())));
                if(scroll!=null)scroll.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
            }
            SystemClock.sleep(350);
        }
        putText(false,match,value,hint);
    }
    private void startSource(String tool,String rows,boolean filipino){
        tapApp("Draft from teacher source");
        waitNode(false,n->label(n,"Teacher source · "+tool),"teacher source input");
        sourceField("Enter source topic","Synthetic source "+tool);
        if(filipino){clickAppDialog("English");clickAppDialog("Filipino");}
        sourceField("Enter teacher source pairs",rows);
    }
    private void previewSource(){
        clickAppDialog("Preview source draft");
        waitNode(false,n->label(n,"Review source proposal"),"source proposal dialog");
    }
    private void applySource(){
        clickAppDialog("Apply source draft");waitStatus("Source draft applied.");expectLocked(true);
    }
    private void saveSourceText(String copy){
        tapApp("Export "+copy+" text");selectDownloads();
        String suggested="teachmate-"+copy+"-quiz";
        String filename="source-"+copy+"-quiz.txt";
        putText(true,n->label(n,suggested+".txt")||label(n,suggested),filename,"source "+copy+" filename");
        waitNode(true,n->n.isEditable()&&(label(n,filename)||label(n,filename.substring(0,filename.length()-4))),"edited source output name");
        clickReady(true,n->label(n,"Save")&&idEnds(n,":id/button1"),"save source text");
        waitStatus(("student".equals(copy)?"Student":"Teacher")+" text saved;");
    }
    private void exerciseSources()throws Exception{
        stage="source quiz malformed input and cancelled preview preserve reviewed draft";
        review(true);expectLocked(false);
        startSource("quiz","Water | A liquid used by living things.",false);
        clickAppDialog("Preview source draft");
        waitNode(false,n->label(n,"Teacher source · quiz"),"invalid source retains input");
        clickAppDialog("Cancel");checkToolTitle("quiz","Edited template");expectLocked(false);
        startSource("quiz",SOURCE_PAIRS,false);
        captureTemplateScreen("Teacher source · quiz","teachmate-source-input.png");
        previewSource();captureTemplateScreen("Review source proposal","teachmate-source-quiz-preview.png");
        clickAppDialog("Cancel");checkToolTitle("quiz","Edited template");expectLocked(false);
        stage="source quiz apply, exact private save, explicit review and separated answer key";
        startSource("quiz",SOURCE_PAIRS,false);previewSource();applySource();
        checkToolTitle("quiz","Synthetic source quiz");
        onMain(()->{
            expect(field(root(),"Enter a question").getText().toString().contains("Water"),"question from source concept");
            expect(field(root(),"Choice A").getText().toString().equals("A liquid used by living things."),"choice from source fact");
            expect(answerSpinner().getSelectedItemPosition()==1,"first proposed answer A");
        });
        saveNamedTemplate("source-quiz.json");
        review(true);expectLocked(false);
        saveSourceText("student");saveSourceText("teacher");expectLocked(false);
        onMain(()->field(root(),"Enter quiz title").setText("Edited source quiz"));expectLocked(true);
        for(String name:new String[]{"worksheet","reviewer","rubric"}){
            stage="source "+name+" preview, apply, lock and private save";
            tapApp("Open "+name+" maker");clickAppDialog("Switch");waitStatus("Blank "+name+" ready.");
            startSource(name,"rubric".equals(name)?RUBRIC_PAIRS:SOURCE_PAIRS,"reviewer".equals(name));
            previewSource();applySource();checkToolTitle(name,"Synthetic source "+name);
            onMain(()->{
                if(name.equals("worksheet"))expect(field(root(),"Enter expected answer").getText().toString().equals("A liquid used by living things."),"worksheet key source");
                else if(name.equals("reviewer"))expect(field(root(),"Enter explanation").getText().toString().equals("A liquid used by living things."),"reviewer exact explanation");
                else expect(field(root(),"Descriptor (4 points)").getText().toString().equals("Explains each fact correctly."),"rubric source descriptor");
            });
            saveNamedTemplate("source-"+name+".json");
            if(name.equals("rubric")){tapApp("Review completed rubric");clickAppDialog("OK");expectLocked(true);}
            else toolReview(name);
        }
        stage="source lesson retains metadata, source facts and missing competency";
        resumeSnapshot("1. Synthetic lesson · 12 sections · English");checkToolTitle("lesson","Synthetic lesson");
        startSource("lesson",SOURCE_PAIRS,true);
        sourceField("Enter general learner context","Mixed readiness.");
        previewSource();captureTemplateScreen("Review source proposal","teachmate-source-lesson-preview.png");
        applySource();checkToolTitle("lesson","Synthetic source lesson");
        onMain(()->{
            expect(lessonSpinner("Grade 4").getSelectedItemPosition()==2,"source grade preserved");
            expect(lessonSpinner("ILAW").getSelectedItemPosition()==1,"source format preserved");
            expect(field(root(),"Enter lesson section").getText().length()==0,"source competency deliberately unset");
        });
        tapApp("Review completed lesson");clickAppDialog("OK");waitStatus("Learning Competency:");expectLocked(true);
        saveNamedTemplate("source-lesson.json");
    }
    private static final String FIXTURE_HASH="c400cca8e38f51da4db6179d82150b54b7a531ca9f67f21b8527a1b7ca35dee1";
    private void deviceTo(Predicate<AccessibilityNodeInfo> wanted,String description){
        // Search through the actual device-check ScrollView, in either direction.
        for(int direction:new int[]{AccessibilityNodeInfo.ACTION_SCROLL_FORWARD,AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD}){
            for(int i=0;i<8;i++){
                AccessibilityNodeInfo active=ui.getRootInActiveWindow();
                if(active!=null&&"org.teachmate.offline".equals(String.valueOf(active.getPackageName()))){
                    if(findNode(active,wanted)!=null)return;
                    AccessibilityNodeInfo scroll=findNode(active,n->n.isScrollable()&&"android.widget.ScrollView".equals(String.valueOf(n.getClassName())));
                    if(scroll==null||!scroll.performAction(direction))break;
                }
                SystemClock.sleep(350);
            }
        }
        waitNode(false,wanted,description);
    }
    private void deviceTap(String label){
        deviceTo(n->label(n,label),label);clickAppDialog(label);
    }
    private void deviceSha(String value){
        Predicate<AccessibilityNodeInfo> wanted=n->n.isEditable()&&"Expected SHA-256 (64 hex characters)".equals(String.valueOf(n.getHintText()));
        deviceTo(wanted,"expected checksum field");putText(false,wanted,value,"expected checksum");
    }
    private void deviceStatus(String prefix){
        Predicate<AccessibilityNodeInfo> wanted=n->n.getText()!=null&&n.getText().toString().startsWith(prefix);
        // Status is near the top of the scroll. Wait for the actual asynchronous result.
        deviceTo(n->label(n,"Return to teaching tools"),"device operation status region");
        waitNode(false,wanted,prefix);
    }
    private void saveDeviceReport(String filename){
        deviceTap("Save device evidence (.json)");selectDownloads();
        if(!filename.equals("teachmate-device-evidence.json")){
            putText(true,n->label(n,"teachmate-device-evidence.json")||label(n,"teachmate-device-evidence"),filename,"device evidence filename");
        }
        clickReady(true,n->label(n,"Save")&&idEnds(n,":id/button1"),"save device evidence");
        deviceStatus("Device evidence saved.");
    }
    private void exerciseDeviceCheck()throws Exception{
        stage="device evidence isolated from reviewed teaching draft";
        resumeSnapshot(rowLabel(7,"Synthetic test quiz"));review(true);expectLocked(false);
        tapApp("Offline AI device check");waitNode(false,n->label(n,"Return to teaching tools"),"device diagnostic screen");
        deviceTo(n->n.getText()!=null&&n.getText().toString().contains("Android API 35")&&n.getText().toString().contains("x86_64"),"actual API and architecture profile");
        captureScreen("teachmate-device-profile.png");
        stage="actual bounded CPU baseline";
        deviceTap("Run short CPU baseline");deviceStatus("CPU baseline complete;");
        deviceTo(n->n.getText()!=null&&n.getText().toString().contains("Checksum: 1496776665"),"measured deterministic CPU baseline");
        stage="real model intake picker cancel and unsupported header";
        deviceSha(FIXTURE_HASH);deviceTap("Inspect local GGUF candidate");
        waitNode(true,n->true,"candidate picker");
        for(int i=0;i<3;i++){
            AccessibilityNodeInfo active=ui.getRootInActiveWindow();
            if(active==null||!String.valueOf(active.getPackageName()).contains("documentsui"))break;
            expect(ui.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK),"candidate picker back");
            SystemClock.sleep(900);
        }
        deviceStatus("Device evidence file operation cancelled.");
        deviceTap("Inspect local GGUF candidate");selectDownloads();clickLocalFile("teachmate-student-quiz.txt");
        deviceStatus("Candidate check stopped, unsupported or unreadable;");
        stage="real local GGUF input and mismatched digest report";
        deviceSha("0000000000000000000000000000000000000000000000000000000000000000");
        deviceTap("Inspect local GGUF candidate");selectDownloads();clickLocalFile("synthetic-model-header.gguf");
        deviceStatus("Candidate digest mismatch;");
        saveDeviceReport("teachmate-device-mismatch.json");
        stage="real local GGUF digest match and actual report save";
        deviceSha(FIXTURE_HASH);deviceTap("Inspect local GGUF candidate");selectDownloads();clickLocalFile("synthetic-model-header.gguf");
        deviceStatus("Candidate digest matched;");
        deviceTo(n->n.getText()!=null&&n.getText().toString().startsWith("Digest matched supplied SHA-256."),"model result with no runtime claim");
        waitForIdleSync();SystemClock.sleep(400);captureScreen("teachmate-device-candidate.png");
        saveDeviceReport("teachmate-device-evidence.json");
        deviceTap("Return to teaching tools");
        waitNode(false,n->label(n,"Draft from teacher source"),"return to previous teaching workspace");
        checkTitle("Synthetic test quiz");expectLocked(false);
    }
    private void exerciseModelManager()throws Exception{
        stage="model manager research-only and reviewed draft retention";
        tapApp("Offline model manager");
        waitNode(false,n->label(n,"Return to teaching tools"),"model manager");
        deviceTo(n->n.getText()!=null&&n.getText().toString().contains("No stored copy."),"empty pinned model store");
        deviceTap("Import local model file");selectDownloads();clickLocalFile("synthetic-model-header.gguf");
        deviceStatus("Operation stopped or failed;");
        deviceTo(n->n.getText()!=null&&n.getText().toString().contains("No stored copy."),"counterfeit model refused");
        deviceTap("Return to teaching tools");
        waitNode(false,n->label(n,"Draft from teacher source"),"return to reviewed teaching workspace");
        checkTitle("Synthetic test quiz");expectLocked(false);
    }
    private void verifyRestart() {
        stage = "new process persistent mixed on-device library";
        checkTitle("");
        expectLocked(true);
        resumeSnapshot(rowLabel(6, "Unfinished synthetic draft"));
        checkTitle("Unfinished synthetic draft");
        onMain(() -> {
            button(root(), "Next").performClick();
            expect(field(root(), "Enter a question").getText().toString().isEmpty(), "incomplete quiz after restart");
        });
        resumeSnapshot(rowLabel(7, "Synthetic test quiz"));
        checkTitle("Synthetic test quiz");
        onMain(() -> {
            expect(answerSpinner().getSelectedItemPosition() == 2, "first answer persisted");
            button(root(), "Next").performClick();
            expect(answerSpinner().getSelectedItemPosition() == 4, "second answer persisted");
        });
        resumeSnapshot(worksheetLabel(4,"Unfinished worksheet"));
        checkWorksheetTitle("Unfinished worksheet");
        onMain(() -> {
            button(root(), "Next").performClick();
            expect(field(root(), "Enter activity text").getText().toString().isEmpty(), "incomplete worksheet after restart");
            expect(field(root(), "Enter expected answer").getText().toString().isEmpty(), "incomplete expected answer after restart");
        });
        resumeSnapshot(worksheetLabel(5,"Synthetic worksheet"));
        checkWorksheetTitle("Synthetic worksheet");
        onMain(() -> {
            expect(field(root(), "Enter worksheet instructions").getText().toString().equals("Sagutin ang bawat gawain."), "worksheet instructions persisted");
            expect(field(root(), "Enter expected answer").getText().toString().equals("Private synthetic answer one"), "worksheet first answer persisted");
            button(root(), "Next").performClick();
            expect(field(root(), "Enter expected answer").getText().toString().equals("Private synthetic answer two"), "worksheet second answer persisted");
        });
        resumeSnapshot(newToolLabel(3,"Synthetic reviewer","concepts"));
        checkToolTitle("reviewer","Synthetic reviewer");
        onMain(() -> {
            expect(field(root(),"Enter reviewer overview").getText().toString().equals("Review the concepts."),"reviewer overview persisted");
            button(root(),"Next").performClick();
            expect(field(root(),"Enter explanation").getText().toString().equals("Second explanation"),"reviewer explanation persisted");
        });
        resumeSnapshot(newToolLabel(2,"Synthetic rubric","criteria"));
        checkToolTitle("rubric","Synthetic rubric");
        onMain(() -> {
            expect(field(root(),"Level 4 label").getText().toString().equals("Excellent"),"rubric levels persisted");
            expect(field(root(),"Descriptor (4 points)").getText().toString().equals("First descriptor 4"),"rubric first descriptor persisted");
            button(root(),"Next").performClick();
            expect(field(root(),"Descriptor (1 points)").getText().toString().equals("Second descriptor 1"),"rubric second descriptor persisted");
        });
        resumeSnapshot("1. Synthetic lesson · 12 sections · English");checkToolTitle("lesson","Synthetic lesson");expectLocked(true);
        onMain(()->{
            expect(field(root(),"Enter lesson section").getText().toString().equals("Explain the water cycle."),"lesson after restart");
            button(root(),"Next").performClick();
            expect(field(root(),"List item 2").getText().toString().equals("Describe how water returns to Earth."),"lesson objective after restart");
        });
    }
    private void onMain(Runnable action) {
        AtomicReference<Throwable> problem = new AtomicReference<>();
        runOnMainSync(() -> {
            try { action.run(); } catch (Throwable e) { problem.set(e); }
        });
        if (problem.get() != null) throw new AssertionError("main thread: " + problem.get(), problem.get());
        waitForIdleSync();
    }
    private View root() { return screen.getWindow().getDecorView(); }
    private Spinner answerSpinner() {
        return (Spinner) find(root(), v -> v instanceof Spinner && ((Spinner) v).getCount() == 5);
    }
    private void completeCurrent(String q, int answerPosition) {
        field(root(), "Enter a question").setText(q);
        for (int i = 0; i < 4; i++) field(root(), "Choice " + (char)('A'+i)).setText("Option " + (char)('A'+i));
        answerSpinner().setSelection(answerPosition);
    }
    private void review(boolean confirm) {
        onMain(() -> button(root(), "Review completed quiz").performClick());
        clickAppDialog(confirm ? "Confirm review" : "Cancel");
        if (confirm) waitStatus("Teacher review confirmed");
    }
    private void expectLocked(boolean locked) {
        onMain(() -> {
            View single = find(root(),v -> v instanceof Button && ("Export reviewer text".equals(((Button)v).getText().toString()) || "Export rubric text".equals(((Button)v).getText().toString()) || "Export lesson text".equals(((Button)v).getText().toString())));
            if(single != null) {
                String name=((Button)single).getText().toString().replace(" text"," Word");
                expect(single.isEnabled()!=locked && button(root(),name).isEnabled()!=locked
                    && button(root(),name.replace(" Word"," PDF")).isEnabled()!=locked
                    && button(root(),name.replace("Export ","Preview ").replace(" Word"," PDF")).isEnabled()!=locked
                    && button(root(),name.replace("Export ","Print ").replace(" Word","")).isEnabled()!=locked,"single text, Word, PDF and print review gate "+locked);
            } else expect(button(root(), "Export student text").isEnabled()!=locked && button(root(), "Export teacher text").isEnabled()!=locked
                && button(root(), "Export student Word").isEnabled()!=locked && button(root(), "Export teacher Word").isEnabled()!=locked
                && button(root(), "Export student PDF").isEnabled()!=locked && button(root(), "Export teacher PDF").isEnabled()!=locked
                && button(root(), "Preview student PDF").isEnabled()!=locked && button(root(), "Preview teacher PDF").isEnabled()!=locked
                && button(root(), "Print student copy").isEnabled()!=locked && button(root(), "Print teacher copy").isEnabled()!=locked,"paired text, Word, PDF and print review gate "+locked);
        });
    }
    private boolean statusStarts(String prefix) {
        AtomicBoolean found = new AtomicBoolean();
        runOnMainSync(() -> found.set(find(root(), v -> v instanceof TextView
            && ((TextView)v).getText().toString().startsWith(prefix)) != null));
        return found.get();
    }
    private void waitStatus(String prefix) {
        long deadline = SystemClock.elapsedRealtime() + TIMEOUT;
        while (SystemClock.elapsedRealtime() < deadline) {
            if (statusStarts(prefix)) return;
            SystemClock.sleep(150);
        }
        throw new AssertionError("Expected app status: " + prefix);
    }
    private void cancelWordPicker(String name) {
        tapApp(name);
        cancelDocumentPicker();expectLocked(false);
    }
    private void cancelDocumentPicker(){
        waitNode(true,n->true,"system document picker");
        // Never send additional Back into TeachMate while waiting for its result callback.
        for(int i=0;i<3;i++){
            AccessibilityNodeInfo root=ui.getRootInActiveWindow();
            if(root==null||!String.valueOf(root.getPackageName()).contains("documentsui"))break;
            expect(ui.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK),"document picker back");
            SystemClock.sleep(900);
        }
        waitStatus("File operation cancelled;");
    }
    private void saveWithPicker(String appButton, String expectedStatus) {
        onMain(() -> button(root(), appButton).performClick());
        selectDownloads();
        clickReady(true, n -> label(n, "Save") && idEnds(n, ":id/button1"), "enabled system Save button");
        waitStatus(expectedStatus);
    }
    private void openWithPicker(String file) {
        onMain(() -> button(root(), "Open private quiz draft").performClick());
        selectDownloads();
        clickLocalFile(file);
    }
    private void clickLocalFile(String file) {
        // The larger mixed-tool fixture set may exceed the viewport. Search the actual
        // accessibility grid, scrolling only when a real visible target is absent.
        long deadline = SystemClock.elapsedRealtime() + TIMEOUT;
        boolean scrollingForward = false;
        while (SystemClock.elapsedRealtime() < deadline) {
            AccessibilityNodeInfo root = ui.getRootInActiveWindow();
            if (root != null && String.valueOf(root.getPackageName()).contains("documentsui")) {
                AccessibilityNodeInfo target = findNode(root, n -> label(n,file) && hasClickableAncestor(n));
                if (target != null) { if(tryClick(target))return; SystemClock.sleep(250); continue; }
                AccessibilityNodeInfo grid = findNode(root, n -> idEnds(n, ":id/dir_list"));
                if (grid != null && grid.isScrollable()) {
                    int direction = scrollingForward ? AccessibilityNodeInfo.ACTION_SCROLL_FORWARD : AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD;
                    if (!grid.performAction(direction)) scrollingForward = true;
                }
            }
            SystemClock.sleep(400);
        }
        throw new AssertionError("Missing local file " + file);
    }
    private void selectDownloads() {
        // DocumentsUI's window may be visible before its toolbar is populated.
        // Wait for the actual location title or navigation control, not a bare root.
        AccessibilityNodeInfo toolbar = waitNode(true, n -> idEnds(n, ":id/toolbar")
            && findNode(n, child -> label(child, "Downloads") || rootMenu(child)) != null,
            "document picker toolbar readiness");
        if (findNode(toolbar, n -> label(n, "Downloads")) != null) return;
        clickReady(true,n -> rootMenu(n),"picker navigation menu");
        clickReady(true,n -> label(n, "Downloads") && !within(n, ":id/toolbar"),"clickable Downloads root");
        waitNode(true, n -> idEnds(n, ":id/toolbar") && findNode(n, child -> label(child, "Downloads")) != null, "Downloads toolbar after selection");
        SystemClock.sleep(400);
    }
    private void clickAppDialog(String label) {
        clickReady(false, n -> label(n, label), "app dialog action " + label);
    }
    private AccessibilityNodeInfo waitNode(boolean documents, Predicate<AccessibilityNodeInfo> match, String description) {
        long deadline = SystemClock.elapsedRealtime() + TIMEOUT;
        while (SystemClock.elapsedRealtime() < deadline) {
            AccessibilityNodeInfo root = ui.getRootInActiveWindow();
            if (root != null) {
                String pkg = String.valueOf(root.getPackageName());
                // A fresh CI image can show a Pixel Launcher ANR over our activity.
                // Close only that observed unrelated system dialog; TeachMate and
                // DocumentsUI ANRs must remain failures.
                if ("android".equals(pkg) && launcherAnrsDismissed < 2
                    && findNode(root, n -> idEnds(n, ":id/alertTitle")
                        && label(n, "Pixel Launcher isn't responding")) != null) {
                    AccessibilityNodeInfo close = findNode(root, n -> idEnds(n, ":id/aerr_close")
                        && label(n, "Close app"));
                    if (close != null) {
                        click(close);
                        launcherAnrsDismissed++;
                        android.util.Log.w("TeachMateSmoke", "Dismissed unrelated Pixel Launcher ANR");
                        SystemClock.sleep(500);
                        continue;
                    }
                }
                if (documents ? pkg.contains("documentsui") : pkg.equals("org.teachmate.offline")) {
                    AccessibilityNodeInfo node = findNode(root, match);
                    if (node != null) return node;
                }
            }
            SystemClock.sleep(200);
        }
        throw new AssertionError("Missing " + description);
    }
    private static AccessibilityNodeInfo findNode(AccessibilityNodeInfo node, Predicate<AccessibilityNodeInfo> match) {
        if (node == null) return null;
        if (node.isVisibleToUser() && match.test(node)) return node;
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo found = findNode(node.getChild(i), match);
            if (found != null) return found;
        }
        return null;
    }
    private static boolean rootMenu(AccessibilityNodeInfo node) {
        return desc(node).equalsIgnoreCase("Show roots")
            || desc(node).equalsIgnoreCase("Open navigation drawer")
            || desc(node).equalsIgnoreCase("Show navigation drawer");
    }
    private static boolean label(AccessibilityNodeInfo node, String wanted) {
        return wanted.equalsIgnoreCase(String.valueOf(node.getText())) || wanted.equalsIgnoreCase(desc(node));
    }
    private static boolean idEnds(AccessibilityNodeInfo node, String ending) {
        return node.getViewIdResourceName() != null && node.getViewIdResourceName().endsWith(ending);
    }
    private static boolean within(AccessibilityNodeInfo node, String ending) {
        for (AccessibilityNodeInfo n = node; n != null; n = n.getParent()) if (idEnds(n, ending)) return true;
        return false;
    }
    private static boolean hasClickableAncestor(AccessibilityNodeInfo node) {
        for (AccessibilityNodeInfo n = node; n != null; n = n.getParent())
            if (n.isClickable() && n.isEnabled()) return true;
        return false;
    }
    private static String desc(AccessibilityNodeInfo node) { return String.valueOf(node.getContentDescription()); }
    private static boolean tryClick(AccessibilityNodeInfo node) {
        for (AccessibilityNodeInfo n = node; n != null; n = n.getParent()) {
            if (n.isVisibleToUser() && n.isClickable() && n.isEnabled() && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
        }
        return false;
    }
    private static void click(AccessibilityNodeInfo node) {
        if(!tryClick(node))throw new AssertionError("Accessibility click unavailable for " + node.getText() + " / " + desc(node));
    }
    // DocumentsUI can expose a visible but disabled/transient Save button before its provider is ready.
    // Retry only rejected accessibility actions; never replay an accepted click.
    private void clickReady(boolean documents,Predicate<AccessibilityNodeInfo> match,String description){
        long deadline=SystemClock.elapsedRealtime()+TIMEOUT;
        while(SystemClock.elapsedRealtime()<deadline){
            AccessibilityNodeInfo node=waitNode(documents,n->match.test(n)&&n.isEnabled()&&hasClickableAncestor(n),description);
            if(tryClick(node))return;
            SystemClock.sleep(250);
        }
        throw new AssertionError("Accessibility action not accepted: "+description);
    }
    private String hierarchy() {
        if (ui == null) return "(automation unavailable)";
        try {
            StringBuilder out = new StringBuilder();
            dump(ui.getRootInActiveWindow(), out, 0);
            return out.toString();
        } catch (Exception e) { return "(hierarchy unavailable: " + e + ")"; }
    }
    private static void dump(AccessibilityNodeInfo n, StringBuilder out, int depth) {
        if (n == null || depth > 24 || out.length() > 30000) return;
        out.append('\n').append(depth).append(' ').append(n.getPackageName()).append(' ').append(n.getClassName())
            .append(" id=").append(n.getViewIdResourceName()).append(" text=").append(n.getText()).append(" desc=").append(n.getContentDescription());
        for (int i = 0; i < n.getChildCount(); i++) dump(n.getChild(i), out, depth+1);
    }
    private static void expect(boolean ok, String name) { if (!ok) throw new AssertionError(name); }
    private static View find(View view, Predicate<View> match) {
        if (match.test(view)) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = find(group.getChildAt(i), match);
                if (child != null) return child;
            }
        }
        return null;
    }
    private static EditText field(View root, String hint) {
        return (EditText) find(root, v -> v instanceof EditText && hint.contentEquals(((EditText) v).getHint()));
    }
    private static Button button(View root, String label) {
        return (Button) find(root, v -> v instanceof Button && label.contentEquals(((Button) v).getText()));
    }
    private static View text(View root, String label) {
        return find(root, v -> v instanceof TextView && label.contentEquals(((TextView) v).getText()));
    }
}
