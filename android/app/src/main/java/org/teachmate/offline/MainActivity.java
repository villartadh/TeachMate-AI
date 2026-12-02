package org.teachmate.offline;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.AdapterView;
import android.text.InputType;
import android.view.View;
import android.view.WindowInsets;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Native, offline manual teaching toolkit. File operations require explicit teacher action. */
public final class MainActivity extends Activity {
    private static final int OPEN = 101, SAVE = 102, STUDENT = 103, TEACHER = 104, BACKUP_LIBRARY = 105, RESTORE_LIBRARY = 106, STUDENT_DOCX = 107, TEACHER_DOCX = 108, DESKTOP_LESSON = 109, IMPORT_DESKTOP_LESSON = 110, STUDENT_PDF = 111, TEACHER_PDF = 112, MERGE_DESKTOP_LIBRARY = 113, EXPORT_DESKTOP_LIBRARY = 114, MERGE_PRIVATE_LIBRARY = 115;
    private final ExecutorService files = Executors.newSingleThreadExecutor();
    private final ReviewGate reviewed = new ReviewGate();
    private TeachingDraft draft = new QuizDraft();
    private int index = 0;
    private EditText title, question, instructions, activityText, expectedAnswer;
    private EditText criterionName;
    private final EditText[] levelFields = new EditText[4], descriptorFields = new EditText[4];
    private final EditText[] choices = new EditText[4];
    private Spinner language, answer, grade, subject, lessonFormat;
    private EditText lessonText;
    private final EditText[] lessonEntries = new EditText[LessonDraft.LIST_MAX];
    private TextView lessonSection;
    private Button addEntry, removeEntry, desktopExport, desktopImport;
    private TextView counter, status, reviewState, maximum;
    private Button previous, next, add, remove, open, save, review, student, teacher, studentDocx, teacherDocx;
    private Button studentPdf,teacherPdf,studentPrint,teacherPrint,studentPreview,teacherPreview,jump;
    private PdfPreviewDialog preview;
    private final java.util.List<Button> sectionButtons = new java.util.ArrayList<>();
    private final java.util.List<Button> switchTools = new java.util.ArrayList<>();
    private Button librarySave, libraryBrowse, libraryBackup, libraryRestore, libraryMerge, desktopMerge, desktopBulkExport, template, sourceDraft, deviceCheck, modelManager;
    private LibraryStore library;
    private byte[] pendingSave;
    private int pendingRequest;
    private boolean busy, displaying;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        library = new LibraryStore(getNoBackupFilesDir());
        buildWorkspace();
        if (state != null) report("New blank session after process restart. Reopen a saved private library snapshot or draft file if available.");
    }
    private boolean worksheet() { return "worksheet".equals(draft.kind()); }
    private boolean reviewer() { return "reviewer".equals(draft.kind()); }
    private boolean rubric() { return "rubric".equals(draft.kind()); }
    private boolean lesson() { return "lesson".equals(draft.kind()); }
    private boolean quiz() { return "assessment".equals(draft.kind()); }
    private boolean pairedCopies() { return quiz() || worksheet(); }
    private static boolean pairedCopiesKind(String kind){return "assessment".equals(kind)||"worksheet".equals(kind);}
    private static String toolName(String kind) { return "assessment".equals(kind) ? "quiz" : kind; }
    private String toolName() { return toolName(draft.kind()); }
    private String itemName() { return lesson() ? "section" : worksheet() ? "activity" : reviewer() ? "concept" : rubric() ? "criterion" : "question"; }
    private String itemPlural() { return lesson() ? "sections" : worksheet() ? "activities" : reviewer() ? "concepts" : rubric() ? "criteria" : "questions"; }
    private static String libraryItemLabel(TeachingDraft d) {
        switch(d.kind()) {
            case "worksheet": return " activities";
            case "reviewer": return " concepts";
            case "rubric": return " criteria";
            case "lesson": return " sections";
            default: return " question(s)";
        }
    }
    private String reviewDescription() {
        return lesson() ? " lesson sections, learning objectives and teaching materials" : worksheet() ? " activities and expected answers" : reviewer() ? " concepts and explanations" : rubric() ? " criteria, performance levels and scoring descriptors" : " questions, choices and correct answers";
    }
    private String capitalTool() { String value=toolName(); return Character.toUpperCase(value.charAt(0))+value.substring(1); }
    private void buildWorkspace() {
        question = null; answer = null; instructions = null; activityText = null; expectedAnswer = null; criterionName = null; maximum = null; teacher = null; teacherDocx = null; teacherPdf=null; teacherPrint=null; teacherPreview=null; sectionButtons.clear();
        grade=null;subject=null;lessonFormat=null;lessonText=null;lessonSection=null;
        addEntry=null;removeEntry=null;desktopExport=null;desktopImport=null;
        java.util.Arrays.fill(lessonEntries,null);
        java.util.Arrays.fill(levelFields,null); java.util.Arrays.fill(descriptorFields,null); switchTools.clear();
        java.util.Arrays.fill(choices, null);
        // Never let the platform autosave teacher content in instance-state bundles or Android backups.
        LinearLayout frame=new LinearLayout(this);
        frame.setOrientation(LinearLayout.VERTICAL);frame.setSaveEnabled(false);frame.setFocusableInTouchMode(true);
        frame.setBackgroundColor(Color.rgb(245,248,250));
        frame.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        LinearLayout shortcuts=row(frame);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(245, 248, 250));
        scroll.setSaveEnabled(false);
        scroll.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(18), dp(18), dp(24));
        scroll.addView(content);
        frame.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        frame.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets safe = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            } else {
                v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });

        TextView heading = label(content, "TeachMate AI · Offline " + toolName(), 25);
        heading.setTextColor(Color.rgb(13, 83, 87));
        markHeading(heading);
        label(content, "Manual authoring, local templates and teacher-source drafting • No account, AI connection or network permission.", 15);
        label(content, "Private drafts and backups contain answers. Save explicitly to the private library or a local file before leaving. Unsaved edits are not recovered automatically.", 14);
        LinearLayout tools = row(content);
        for (String kind : new String[]{"assessment","worksheet","reviewer","rubric","lesson"}) {
            if (!kind.equals(draft.kind())) {
                if(switchTools.size()==2)tools=row(content);
                switchTools.add(button(tools, "Open " + toolName(kind) + " maker", () -> switchWorkspace(kind)));
            }
        }
        template=button(content,"Start offline template",this::openTemplate);
        sourceDraft=button(content,"Draft from teacher source",this::openSourceDraft);
        button(content,"Check typed evidence",this::openTypedEvidence);
        modelManager=button(content,"Offline model manager",()->{capture();startActivity(new Intent(this,ModelManagerActivity.class));});
        deviceCheck=button(content,"Offline AI device check",()->{capture();startActivity(new Intent(this,DeviceCheckActivity.class));});
        TextView editorAnchor=label(content, capitalTool() + " title", 16);
        markHeading(editorAnchor);
        title = field(content, "Enter " + toolName() + " title", 1, lesson() ? LessonDraft.CONTEXT_MAX : rubric() ? RubricDraft.TITLE_MAX : QuizDraft.MAX_TEXT);
        label(content, "Draft language", 16);
        language = spinner(content, new String[]{"English", "Filipino"});
        if (lesson()) {
            label(content,"Grade level",16);grade=spinner(content,LessonDraft.GRADES);
            label(content,"Subject",16);subject=spinner(content,LessonDraft.SUBJECTS);
            label(content,"Lesson format",16);lessonFormat=spinner(content,LessonDraft.FORMATS);
            counter=label(content,"",20);
            lessonSection=label(content,"",19);
            lessonText=field(content,"Enter lesson section",5,LessonDraft.SECTION_MAX);
            for(int i=0;i<lessonEntries.length;i++)lessonEntries[i]=field(content,"List item "+(i+1),2,LessonDraft.ITEM_MAX);
            LinearLayout entryActions=row(content);
            addEntry=button(entryActions,"Add list item",()->{
                capture();LessonDraft work=(LessonDraft)draft;
                if(LessonDraft.isList(index)&&work.entries(index).size()<LessonDraft.LIST_MAX){
                    invalidateReview();work.entries(index).add("");showDraft();
                }
            });
            removeEntry=button(entryActions,"Remove last item",()->{
                capture();LessonDraft work=(LessonDraft)draft;
                if(LessonDraft.isList(index)&&work.entries(index).size()>1)new AlertDialog.Builder(this)
                    .setTitle("Remove last list item?").setMessage("This removes only the last item of this section.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Remove",(d,w)->{
                        invalidateReview();work.entries(index).remove(work.entries(index).size()-1);showDraft();
                    }).show();
            });
        } else if (rubric()) {
            label(content, "Scoring instructions", 16);
            instructions = field(content, "Enter scoring instructions", 3, RubricDraft.INSTRUCTIONS_MAX);
            maximum = label(content, "", 16);
            label(content, "Performance levels (4 highest, 1 lowest; equal weight)", 16);
            for (int i=0;i<4;i++) {
                label(content, "Level " + (4-i) + " label", 15);
                levelFields[i]=field(content, "Level " + (4-i) + " label", 1, RubricDraft.LEVEL_MAX);
            }
            counter=label(content,"",20);
            label(content,"Criterion name",16);
            criterionName=field(content,"Enter criterion name",1,RubricDraft.NAME_MAX);
            for (int i=0;i<4;i++) {
                label(content,"Descriptor ("+(4-i)+" points)",16);
                descriptorFields[i]=field(content,"Descriptor ("+(4-i)+" points)",3,RubricDraft.DESCRIPTOR_MAX);
            }
        } else if (reviewer()) {
            label(content,"Overview",16);
            instructions=field(content,"Enter reviewer overview",3);
            counter=label(content,"",20);
            label(content,"Concept text",16);
            activityText=field(content,"Enter concept text",3);
            label(content,"Explanation",16);
            expectedAnswer=field(content,"Enter explanation",3);
        } else if (worksheet()) {
            label(content, "Instructions", 16);
            instructions = field(content, "Enter worksheet instructions", 3);
            counter = label(content, "", 20);
            label(content, "Activity text", 16);
            activityText = field(content, "Enter activity text", 3);
            label(content, "Expected answer (teacher only)", 16);
            expectedAnswer = field(content, "Enter expected answer", 3);
        } else {
            counter = label(content, "", 20);
            label(content, "Question", 16);
            question = field(content, "Enter a question", 3);
            for (int i = 0; i < 4; i++) {
                label(content, "Choice " + (char) ('A' + i), 16);
                choices[i] = field(content, "Choice " + (char) ('A' + i), 2);
            }
            label(content, "Correct answer (optional while drafting)", 16);
            answer = spinner(content, new String[]{"Not selected", "A", "B", "C", "D"});
        }

        LinearLayout navigation = row(content);
        previous = button(navigation, "Previous", () -> navigate(-1));
        next = button(navigation, "Next", () -> navigate(1));
        jump=button(content,"Jump to "+itemName(),()->{
            capture();String[] items=new String[draft.itemCount()];
            for(int i=0;i<items.length;i++)items[i]=(i+1)+". "+(lesson()?((LessonDraft)draft).label(i):itemName());
            new AlertDialog.Builder(this).setTitle("Jump to "+itemName()).setSingleChoiceItems(items,index,(dialog,which)->{
                index=which;showDraft();dialog.dismiss();jumpWorkspace(frame,scroll,counter);
            }).setNegativeButton("Cancel",null).show();
        });
        LinearLayout edit = row(content);
        add = button(edit, "Add " + itemName(), () -> {
            capture();
            if (draft.itemCount() < draft.maxItems()) {
                invalidateReview();
                draft.addBlankItem();
                index = draft.itemCount() - 1;
                showDraft();
            }
        });
        remove = button(edit, "Delete " + itemName(), () -> {
            capture();
            if (draft.itemCount() > draft.minItems()) new AlertDialog.Builder(this)
                .setTitle("Delete this " + itemName() + "?").setMessage("Only this " + itemName() + " will be removed from the current draft.")
                .setNegativeButton("Cancel", null).setPositiveButton("Delete", (d, w) -> {
                    invalidateReview();
                    draft.removeItem(index);
                    index = Math.min(index, draft.itemCount() - 1);
                    showDraft();
                }).show();
        });
        if(lesson())edit.setVisibility(View.GONE);
        TextView filesAnchor=label(content, "Private draft recovery", 19);markHeading(filesAnchor);
        save = button(content, "Save private draft (.json)", this::saveDraft);
        open = button(content, "Open private " + toolName() + " draft", this::openDraft);
        if(lesson()){
            label(content,"Desktop lesson transfer (one lesson per JSON file; private, not a classroom export). Desktop files have no display-language field; import uses your selected language. Repeated unchanged exports are duplicates on desktop; edits create a new copy.",14);
            desktopImport=button(content,"Import desktop lesson backup",()->openFile(IMPORT_DESKTOP_LESSON));
            desktopExport=button(content,"Export desktop lesson backup",this::exportDesktopLesson);
        }
        markHeading(label(content, "On-device private library", 19));
        label(content, "Save up to 30 teaching snapshots (8 MiB total). Back up before uninstalling. Backups are not encrypted; reviewer/rubric backups require Alpha.5 or later; lesson backups require Alpha.7 or later.", 14);
        librarySave = button(content, "Save to private library", this::saveToLibrary);
        libraryBrowse = button(content, "Browse private library", this::browseLibrary);
        libraryBackup = button(content, "Backup private library", this::backupLibrary);
        libraryRestore = button(content, "Restore private library", this::restoreLibrary);
        libraryMerge=button(content,"Merge private library (.tmlib)",()->openFile(MERGE_PRIVATE_LIBRARY));
        label(content,"Windows lesson transfer: merge saved lessons without replacing existing snapshots; export unique saved lessons with a topic. No live sync; other teaching tools are not included.",14);
        desktopMerge=button(content,"Merge Windows lesson backup",()->openFile(MERGE_DESKTOP_LIBRARY));
        desktopBulkExport=button(content,"Export saved lessons to Windows",this::exportDesktopLibrary);
        status = label(content, "Draft not saved. Later edits are never saved automatically.", 14);
        TextView reviewAnchor=label(content, "Review and classroom copies", 19);markHeading(reviewAnchor);
        reviewState = label(content, "Not reviewed. Complete all " + itemPlural() + ", then review.", 16);
        reviewState.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        label(content, pairedCopies() ? "Confirm accuracy and suitability before exporting. The teacher copy contains the answer key; keep it private."
            : "Confirm content and classroom suitability before exporting the reviewed document.", 14);
        review = button(content, "Review completed " + toolName(), this::reviewDraft);
        student = button(content, pairedCopies() ? "Export student text" : "Export " + toolName() + " text", () -> exportDraft(false));
        if (pairedCopies()) teacher = button(content, "Export teacher text", () -> exportDraft(true));
        markHeading(label(content, "Editable Word documents (.docx)", 17));
        studentDocx = button(content, pairedCopies() ? "Export student Word" : "Export " + toolName() + " Word", () -> exportWord(false));
        if (pairedCopies()) teacherDocx = button(content, "Export teacher Word", () -> exportWord(true));
        markHeading(label(content,"Printable PDF and Android print",17));
        label(content,"Quick PDF saves a local Letter-size document. Preview supports Letter, A4 and Legal in either orientation, with a page text alternative. Print opens the system print service for your selected reviewed copy. Choose your own destination; keep teacher keys private.",14);
        studentPreview=button(content,pairedCopies()?"Preview student PDF":"Preview "+toolName()+" PDF",()->previewPdf(false));
        if(pairedCopies())teacherPreview=button(content,"Preview teacher PDF",()->previewPdf(true));
        studentPdf=button(content,pairedCopies()?"Export student PDF":"Export "+toolName()+" PDF",()->exportPdf(false));
        if(pairedCopies())teacherPdf=button(content,"Export teacher PDF",()->exportPdf(true));
        studentPrint=button(content,pairedCopies()?"Print student copy":"Print "+toolName(),()->printDraft(false));
        if(pairedCopies())teacherPrint=button(content,"Print teacher copy",()->printDraft(true));
        sectionButtons.add(button(shortcuts,"Tools",()->jumpWorkspace(frame,scroll,heading)));
        sectionButtons.add(button(shortcuts,"Editor",()->jumpWorkspace(frame,scroll,editorAnchor)));
        sectionButtons.add(button(shortcuts,"Files",()->jumpWorkspace(frame,scroll,filesAnchor)));
        Button reviewShortcut=button(shortcuts,"Review",()->jumpWorkspace(frame,scroll,reviewAnchor));
        reviewShortcut.setContentDescription("Review and export");sectionButtons.add(reviewShortcut);
        markHeading(counter);if(lessonSection!=null)markHeading(lessonSection);
        watchEdits();
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        setContentView(frame);
        frame.requestApplyInsets();
        showDraft();
    }

    private void markHeading(TextView view){if(Build.VERSION.SDK_INT>=28)view.setAccessibilityHeading(true);}
    private void jumpWorkspace(LinearLayout frame,ScrollView scroll,View anchor){
        View focused=getCurrentFocus();
        if(focused!=null){
            android.view.inputmethod.InputMethodManager keyboard=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
            if(keyboard!=null)keyboard.hideSoftInputFromWindow(focused.getWindowToken(),0);
        }
        frame.requestFocus();
        scroll.post(()->scroll.smoothScrollTo(0,anchor.getTop()));
    }
    private void associateLabel(LinearLayout parent,View control){
        control.setId(View.generateViewId());
        if(parent.getChildCount()>0&&parent.getChildAt(parent.getChildCount()-1) instanceof TextView
            &&!(parent.getChildAt(parent.getChildCount()-1) instanceof Button)
            &&!(parent.getChildAt(parent.getChildCount()-1) instanceof EditText)){
            TextView label=(TextView)parent.getChildAt(parent.getChildCount()-1);
            label.setLabelFor(control.getId());
        }
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private void addView(LinearLayout parent, View view, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(top);
        parent.addView(view, p);
    }
    private TextView label(LinearLayout parent, String text, int size) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(size);
        v.setTextColor(Color.rgb(28, 43, 54));
        addView(parent, v, 12);
        return v;
    }
    private EditText field(LinearLayout parent, String hint, int lines) { return field(parent,hint,lines,QuizDraft.MAX_TEXT); }
    private EditText field(LinearLayout parent, String hint, int lines, int max) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextSize(16);
        e.setMinHeight(dp(52));
        e.setMinLines(lines);
        e.setMaxLines(8);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        e.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        e.setSaveEnabled(false);
        associateLabel(parent,e);
        addView(parent, e, 2);
        return e;
    }
    private Spinner spinner(LinearLayout parent, String[] values) {
        Spinner s = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(adapter);
        s.setMinimumHeight(dp(48));
        s.setSaveEnabled(false);
        associateLabel(parent,s);
        addView(parent, s, 2);
        return s;
    }
    private LinearLayout row(LinearLayout parent) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        addView(parent, row, 8);
        return row;
    }
    private Button button(LinearLayout parent, String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setMinHeight(dp(52));
        b.setFilterTouchesWhenObscured(true);
        b.setOnClickListener(v -> { if (!busy) action.run(); });
        if (parent.getOrientation() == LinearLayout.HORIZONTAL) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
            p.setMargins(dp(2), 0, dp(2), 0);
            parent.addView(b, p);
        } else addView(parent, b, 4);
        return b;
    }
    private void openTemplate() {
        capture();
        final String kind=draft.kind();
        // The current editor and library remain independent of the dialog and proposal.
        ScrollView scroller=new ScrollView(this);
        scroller.setSaveEnabled(false);
        LinearLayout form=new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);form.setPadding(dp(20),dp(8),dp(20),dp(16));
        form.setSaveEnabled(false);form.setFocusableInTouchMode(true);form.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        scroller.addView(form);
        label(form,"Local rule-based scaffold, not AI inference. It starts a new "+toolName()+". Do not enter private student information.",15);
        label(form,"Topic (required)",16);
        EditText topic=field(form,"Enter template topic",1,OfflineTemplates.TOPIC_MAX);
        if(draft.getTitle().length()<=OfflineTemplates.TOPIC_MAX)topic.setText(draft.getTitle());
        label(form,"Template language",16);
        Spinner lang=spinner(form,new String[]{"English","Filipino"});
        lang.setSelection("Filipino".equals(draft.getLanguage())?1:0);
        final Spinner size;
        final EditText context;
        final String templateGrade,templateSubject,templateFormat;
        if(lesson()){
            LessonDraft l=(LessonDraft)draft;templateGrade=l.gradeLevel;templateSubject=l.subject;templateFormat=l.format;
            label(form,"Uses current lesson selections: "+l.metadata(),15);
            label(form,"Learner context (optional, no names)",16);
            context=field(form,"Enter general learner context",2,OfflineTemplates.CONTEXT_MAX);
            size=null;
        }else{
            templateGrade=templateSubject=templateFormat="";context=null;
            String[] counts=new String[OfflineTemplates.maximum(kind)-OfflineTemplates.minimum(kind)+1];
            for(int i=0;i<counts.length;i++)counts[i]=String.valueOf(OfflineTemplates.minimum(kind)+i);
            label(form,"Number of "+itemPlural(),16);size=spinner(form,counts);
            size.setSelection(2-OfflineTemplates.minimum(kind));
        }
        TextView validation=label(form,"",14);
        validation.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        AlertDialog input=new AlertDialog.Builder(this).setTitle("Offline template · "+toolName()).setView(scroller)
            .setNegativeButton("Cancel",null).setPositiveButton("Preview template",null).create();
        input.setOnShowListener(ignored->{
            form.requestFocus();
            input.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            try{
                DraftProposal proposal=OfflineTemplates.create(kind,topic.getText().toString(),
                    (String)lang.getSelectedItem(),size==null?12:Integer.parseInt((String)size.getSelectedItem()),
                    templateGrade,templateSubject,templateFormat,context==null?"":context.getText().toString());
                android.view.inputmethod.InputMethodManager keyboard=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
                if(keyboard!=null)keyboard.hideSoftInputFromWindow(topic.getWindowToken(),0);
                input.dismiss();
                previewTemplate(proposal);
            }catch(IllegalArgumentException invalid){
                validation.setText("Enter a valid topic and template options. Current draft retained.");
                topic.setError("Enter a valid nonblank topic");
            }
            });
        });
        if(input.getWindow()!=null)input.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN | android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        input.show();
    }
    private void openTypedEvidence(){
        capture();
        ScrollView scroll=new ScrollView(this);scroll.setSaveEnabled(false);
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20),dp(8),dp(20),dp(12));form.setSaveEnabled(false);
        form.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        scroll.addView(form);
        label(form,"Private evidence check. Use teacher-verified facts only. No AI inference, classroom approval or automatic saving.",16);
        label(form,"Operation",16);
        Spinner operation=spinner(form,new String[]{"Lookup","Add","Subtract"});
        label(form,"Evidence rows: source ID | value (lookup), or source ID | first number | second number (arithmetic). Enter matching facts from up to eight sources.",15);
        EditText rows=field(form,"S1 | value",4,4000);
        TextView result=label(form,"Enter evidence to check.",16);result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final EvidenceDraftProposal[] pending={null};
        final Button[] apply={null};
        Runnable clear=()->{pending[0]=null;if(apply[0]!=null)apply[0].setEnabled(false);result.setText("Evidence changed. Check again.");};
        rows.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){clear.run();}
            public void afterTextChanged(Editable e){}
        });
        operation.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> parent,View view,int position,long id){clear.run();}
            public void onNothingSelected(AdapterView<?> parent){clear.run();}
        });
        button(form,"Check evidence",()->{
            clear.run();
            try{
                String raw=rows.getText().toString();int op=operation.getSelectedItemPosition();
                result.setText(TypedEvidenceCheck.evaluate(raw,op));
                if(worksheet()||reviewer()){
                    capture();
                    pending[0]=EvidenceDraftProposal.preview(draft,index,raw,op);
                    apply[0].setEnabled(true);
                }
            }
            catch(IllegalArgumentException invalid){result.setText(invalid.getMessage());}
        });
        AlertDialog input=new AlertDialog.Builder(this).setTitle("Typed evidence check").setView(scroll).setPositiveButton("Close",null).create();
        if(worksheet()||reviewer()){
            apply[0]=button(form,"Preview draft change",()->{
                EvidenceDraftProposal proposal=pending[0];
                if(proposal==null)return;
                new AlertDialog.Builder(this).setTitle("Apply unreviewed evidence?")
                    .setMessage(proposal.description()+"\n\nOnly this field changes. Teacher review is cleared; saved snapshots are unchanged. Confirm that the source matches the item.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Apply to draft",(d,w)->{
                        try{
                            if(pending[0]!=proposal)throw new IllegalArgumentException("Evidence changed. Check again.");
                            capture();
                            TeachingDraft candidate=proposal.apply(draft,index,rows.getText().toString(),operation.getSelectedItemPosition());
                            reviewed.invalidate();draft=candidate;showDraft();input.dismiss();
                            report("Evidence applied to private draft. Review again before classroom export.");
                        }catch(IllegalArgumentException invalid){clear.run();result.setText(invalid.getMessage());}
                    }).show();
            });
            apply[0].setEnabled(false);
        }
        input.show();
    }
    private void openSourceDraft(){
        capture();
        final String kind=draft.kind();
        ScrollView scroller=new ScrollView(this);scroller.setSaveEnabled(false);
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20),dp(8),dp(20),dp(16));form.setSaveEnabled(false);
        form.setFocusableInTouchMode(true);form.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        scroller.addView(form);
        label(form,"Offline, rule-based extraction. Enter verified teacher material only; no student names or private records. Source text is copied, not translated or fact-checked.",15);
        label(form,"Topic (required)",16);
        EditText topic=field(form,"Enter source topic",1,OfflineTemplates.TOPIC_MAX);
        if(draft.getTitle().length()<=OfflineTemplates.TOPIC_MAX)topic.setText(draft.getTitle());
        label(form,"Draft language",16);
        Spinner lang=spinner(form,new String[]{"English","Filipino"});
        lang.setSelection("Filipino".equals(draft.getLanguage())?1:0);
        String pair=rubric()?"criterion | descriptor for highest performance":"concept | explanation";
        label(form,"One "+pair+" per line ("+SourceDrafts.minimum(kind)+"–8 rows).",16);
        EditText rows=field(form,"Enter teacher source pairs",3,SourceDrafts.MAX_SOURCE);
        String g="",sub="",fmt="";
        EditText learner=null;
        if(lesson()){
            LessonDraft l=(LessonDraft)draft;g=l.gradeLevel;sub=l.subject;fmt=l.format;
            label(form,"Uses current lesson selections: "+l.metadata(),15);
            label(form,"Learner context (optional, no names)",16);
            learner=field(form,"Enter general learner context",2,OfflineTemplates.CONTEXT_MAX);
        }
        final String grade=g,subject=sub,format=fmt;final EditText context=learner;
        TextView validation=label(form,"",14);validation.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        AlertDialog input=new AlertDialog.Builder(this).setTitle("Teacher source · "+toolName()).setView(scroller)
            .setNegativeButton("Cancel",null).setPositiveButton("Preview source draft",null).create();
        input.setOnShowListener(ignored->{
            form.requestFocus();
            input.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                try{
                    DraftProposal proposal=SourceDrafts.create(kind,topic.getText().toString(),(String)lang.getSelectedItem(),
                        rows.getText().toString(),grade,subject,format,context==null?"":context.getText().toString());
                    android.view.inputmethod.InputMethodManager keyboard=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
                    if(keyboard!=null)keyboard.hideSoftInputFromWindow(rows.getWindowToken(),0);
                    input.dismiss();previewTemplate(proposal);
                }catch(IllegalArgumentException invalid){
                    validation.setText(invalid.getMessage()+" Current draft retained.");
                    rows.setError(invalid.getMessage());
                }
            });
        });
        if(input.getWindow()!=null)input.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN | android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        input.show();
    }
    private void previewTemplate(DraftProposal proposal){
        ScrollView scroll=new ScrollView(this);scroll.setSaveEnabled(false);
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20),dp(8),dp(20),dp(12));scroll.addView(body);
        label(body,proposal.sourceBased()?"Private draft preview. Facts and proposed answers come only from your source pairs. Check accuracy, ambiguity, language and suitability; not independently verified. Complete any missing fields.":"Not classroom-ready. Blank fields need teacher content; no facts, answers or official competency are generated.",16);
        label(body,"Applying replaces the current unsaved draft and clears review. Saved library snapshots are unchanged.",16);
        TextView details=label(body,proposal.preview(),16);details.setTextIsSelectable(true);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(proposal.sourceBased()?"Review source proposal":"Review template proposal").setView(scroll)
            .setNegativeButton("Cancel",null).setPositiveButton(proposal.sourceBased()?"Apply source draft":"Apply template",(d,w)->{
                try{
                    TeachingDraft next=proposal.newDraft();
                    if(!next.kind().equals(draft.kind()))throw new IllegalArgumentException("Wrong template kind");
                    replaceCurrent(next);report(proposal.sourceBased()?"Source draft applied. Verify all content and explicitly review before classroom export.":"Template applied. Complete missing fields and review before classroom export.");
                }catch(IllegalArgumentException invalid){report("Invalid template. Current draft retained.");}
            }).create();
        dialog.show();
    }
    private void switchWorkspace(String kind) {
        capture();
        final TeachingDraft blank;
        switch(kind) {
            case "assessment": blank=new QuizDraft(); break;
            case "worksheet": blank=new WorksheetDraft(); break;
            case "reviewer": blank=new ReviewerDraft(); break;
            case "rubric": blank=new RubricDraft(); break;
            case "lesson": blank=new LessonDraft(); break;
            default: throw new IllegalArgumentException("Unsupported tool");
        }
        new AlertDialog.Builder(this).setTitle("Switch teaching workspace?")
            .setMessage("Switching opens a blank " + toolName(blank.kind())
                + ". Save a private snapshot first if needed; unsaved editor changes will be replaced.")
            .setNegativeButton("Cancel", null).setPositiveButton("Switch", (d, w) -> {
                replaceCurrent(blank);
                report("Blank " + toolName() + " ready. Previous saved snapshots remain in the private library.");
            }).show();
    }
    private void replaceCurrent(TeachingDraft candidate) {
        boolean changed = !draft.kind().equals(candidate.kind());
        reviewed.invalidate(); draft = candidate; index = 0; busy = false;
        if (changed) buildWorkspace();
        else showDraft();
    }
    private void capture() {
        draft.setTitle(title.getText().toString());
        draft.setLanguage(language.getSelectedItemPosition() == 1 ? "Filipino" : "English");
        if (lesson()) {
            LessonDraft work=(LessonDraft)draft;
            work.gradeLevel=(String)grade.getSelectedItem();work.subject=(String)subject.getSelectedItem();
            work.format=(String)lessonFormat.getSelectedItem();
            if(LessonDraft.isList(index)){
                java.util.List<String> entries=work.entries(index);
                for(int i=0;i<entries.size();i++)entries.set(i,lessonEntries[i].getText().toString());
            }else work.setSection(index,lessonText.getText().toString());
        } else if (rubric()) {
            RubricDraft work=(RubricDraft)draft;
            work.instructions=instructions.getText().toString();
            RubricDraft.Criterion c=work.criteria.get(index);
            c.name=criterionName.getText().toString();
            for(int i=0;i<4;i++) { work.levels[i]=levelFields[i].getText().toString(); c.descriptors[i]=descriptorFields[i].getText().toString(); }
        } else if (reviewer()) {
            ReviewerDraft work=(ReviewerDraft)draft;
            work.overview=instructions.getText().toString();
            ReviewerDraft.Item item=work.items.get(index);
            item.concept=activityText.getText().toString();
            item.explanation=expectedAnswer.getText().toString();
        } else if (worksheet()) {
            WorksheetDraft work = (WorksheetDraft) draft;
            work.instructions = instructions.getText().toString();
            WorksheetDraft.Item item = work.items.get(index);
            item.activity = activityText.getText().toString();
            item.answer = expectedAnswer.getText().toString();
        } else {
            QuizDraft.Item item = ((QuizDraft) draft).items.get(index);
            item.question = question.getText().toString();
            for (int i = 0; i < 4; i++) item.choices[i] = choices[i].getText().toString();
            item.answer = answer.getSelectedItemPosition() - 1;
        }
        if (reviewed.isReviewed() && !reviewed.authorized(draft)) refreshControls();
    }
    private void navigate(int delta) {
        capture();
        index = Math.max(0, Math.min(draft.itemCount() - 1, index + delta));
        showDraft();
    }
    private void showDraft() {
        displaying = true;
        title.setText(draft.getTitle());
        language.setSelection("Filipino".equals(draft.getLanguage()) ? 1 : 0);
        if (lesson()) {
            LessonDraft work=(LessonDraft)draft;
            grade.setSelection(java.util.Arrays.asList(LessonDraft.GRADES).indexOf(work.gradeLevel));
            subject.setSelection(java.util.Arrays.asList(LessonDraft.SUBJECTS).indexOf(work.subject));
            lessonFormat.setSelection(java.util.Arrays.asList(LessonDraft.FORMATS).indexOf(work.format));
            // Keep UI labels in English for predictability, while export headings use selected language.
            lessonSection.setText(LessonDraft.EN[index]);
            boolean list=LessonDraft.isList(index);
            lessonText.setVisibility(list?View.GONE:View.VISIBLE);
            lessonText.setFilters(new InputFilter[]{new InputFilter.LengthFilter(LessonDraft.limit(index))});
            lessonText.setText(list?"":work.section(index));
            int count=list?work.entries(index).size():0;
            for(int i=0;i<lessonEntries.length;i++){
                lessonEntries[i].setVisibility(i<count?View.VISIBLE:View.GONE);
                lessonEntries[i].setText(i<count?work.entries(index).get(i):"");
            }
            addEntry.setVisibility(list?View.VISIBLE:View.GONE);removeEntry.setVisibility(list?View.VISIBLE:View.GONE);
        } else if (rubric()) {
            RubricDraft work=(RubricDraft)draft;
            instructions.setText(work.instructions);
            RubricDraft.Criterion c=work.criteria.get(index);
            criterionName.setText(c.name);
            for(int i=0;i<4;i++) { levelFields[i].setText(work.levels[i]); descriptorFields[i].setText(c.descriptors[i]); }
            maximum.setText("Maximum score: " + work.maximumScore() + " points");
        } else if (reviewer()) {
            ReviewerDraft work=(ReviewerDraft)draft;
            instructions.setText(work.overview);
            ReviewerDraft.Item item=work.items.get(index);
            activityText.setText(item.concept);
            expectedAnswer.setText(item.explanation);
        } else if (worksheet()) {
            WorksheetDraft work = (WorksheetDraft) draft;
            instructions.setText(work.instructions);
            WorksheetDraft.Item item = work.items.get(index);
            activityText.setText(item.activity);
            expectedAnswer.setText(item.answer);
        } else {
            QuizDraft.Item item = ((QuizDraft) draft).items.get(index);
            question.setText(item.question);
            for (int i = 0; i < 4; i++) choices[i].setText(item.choices[i]);
            answer.setSelection(item.answer + 1);
        }
        counter.setText(Character.toUpperCase(itemName().charAt(0)) + itemName().substring(1) + " " + (index + 1) + " of " + draft.itemCount());
        displaying = false;
        refreshControls();
    }
    private void refreshControls() {
        for (Button tool : switchTools) tool.setEnabled(!busy);
        for(Button shortcut:sectionButtons)shortcut.setEnabled(!busy);
        jump.setEnabled(!busy);
        template.setEnabled(!busy); sourceDraft.setEnabled(!busy); deviceCheck.setEnabled(!busy); modelManager.setEnabled(!busy);
        previous.setEnabled(!busy && index > 0);
        next.setEnabled(!busy && index + 1 < draft.itemCount());
        add.setEnabled(!busy && draft.itemCount() < draft.maxItems());
        remove.setEnabled(!busy && draft.itemCount() > draft.minItems());
        open.setEnabled(!busy);
        save.setEnabled(!busy);
        librarySave.setEnabled(!busy);
        libraryBrowse.setEnabled(!busy);
        libraryBackup.setEnabled(!busy);
        libraryRestore.setEnabled(!busy); libraryMerge.setEnabled(!busy); desktopMerge.setEnabled(!busy); desktopBulkExport.setEnabled(!busy);
        review.setEnabled(!busy);
        student.setEnabled(!busy && reviewed.isReviewed());
        if (teacher != null) teacher.setEnabled(!busy && reviewed.isReviewed());
        studentDocx.setEnabled(!busy && reviewed.isReviewed());
        if (teacherDocx != null) teacherDocx.setEnabled(!busy && reviewed.isReviewed());
        studentPreview.setEnabled(!busy&&reviewed.isReviewed());
        if(teacherPreview!=null)teacherPreview.setEnabled(!busy&&reviewed.isReviewed());
        studentPdf.setEnabled(!busy&&reviewed.isReviewed());
        studentPrint.setEnabled(!busy&&reviewed.isReviewed());
        if(teacherPdf!=null)teacherPdf.setEnabled(!busy&&reviewed.isReviewed());
        if(teacherPrint!=null)teacherPrint.setEnabled(!busy&&reviewed.isReviewed());
        reviewState.setText(reviewed.isReviewed() ? "Reviewed — classroom exports unlocked." : "Not reviewed. Complete all " + itemPlural() + ", then review.");
        title.setEnabled(!busy);
        language.setEnabled(!busy);
        if(lesson()){
            LessonDraft work=(LessonDraft)draft;boolean list=LessonDraft.isList(index);
            grade.setEnabled(!busy);subject.setEnabled(!busy);lessonFormat.setEnabled(!busy);lessonText.setEnabled(!busy);
            for(EditText entry:lessonEntries)entry.setEnabled(!busy);
            addEntry.setEnabled(!busy&&list&&work.entries(index).size()<LessonDraft.LIST_MAX);
            removeEntry.setEnabled(!busy&&list&&work.entries(index).size()>1);
            desktopImport.setEnabled(!busy);desktopExport.setEnabled(!busy);
        } else if (rubric()) {
            instructions.setEnabled(!busy); criterionName.setEnabled(!busy);
            for (int i=0;i<4;i++){levelFields[i].setEnabled(!busy);descriptorFields[i].setEnabled(!busy);}
        } else if (worksheet() || reviewer()) {
            instructions.setEnabled(!busy); activityText.setEnabled(!busy); expectedAnswer.setEnabled(!busy);
        } else {
            question.setEnabled(!busy); answer.setEnabled(!busy);
            for (EditText choice : choices) choice.setEnabled(!busy);
        }
    }
    private void setBusy(boolean value) {
        busy = value;
        refreshControls();
    }
    private void report(String message) { status.setText(message); }
    private Intent documentIntent(String action, String mime) {
        Intent i = new Intent(action).addCategory(Intent.CATEGORY_OPENABLE).setType(mime);
        i.putExtra(Intent.EXTRA_LOCAL_ONLY, true);
        return i;
    }
    private void invalidateReview() {
        if (reviewed.isReviewed()) {
            reviewed.invalidate();
            refreshControls();
        }
    }
    private void watchEdits() {
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable e) { if (!displaying) invalidateReview(); }
        };
        title.addTextChangedListener(watcher);
        if(lesson()){
            lessonText.addTextChangedListener(watcher);
            for(EditText entry:lessonEntries)entry.addTextChangedListener(watcher);
        } else if (rubric()) {
            instructions.addTextChangedListener(watcher); criterionName.addTextChangedListener(watcher);
            for(int i=0;i<4;i++){levelFields[i].addTextChangedListener(watcher);descriptorFields[i].addTextChangedListener(watcher);}
        } else if (worksheet() || reviewer()) {
            instructions.addTextChangedListener(watcher);
            activityText.addTextChangedListener(watcher);
            expectedAnswer.addTextChangedListener(watcher);
        } else {
            question.addTextChangedListener(watcher);
            for (EditText choice : choices) choice.addTextChangedListener(watcher);
        }
        AdapterView.OnItemSelectedListener selection = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (displaying) return;
                if (parent == language && position != ("Filipino".equals(draft.getLanguage()) ? 1 : 0))
                    invalidateReview();
                if(lesson()){
                    LessonDraft work=(LessonDraft)draft;
                    if(parent==grade&&!LessonDraft.GRADES[position].equals(work.gradeLevel)
                        ||parent==subject&&!LessonDraft.SUBJECTS[position].equals(work.subject)
                        ||parent==lessonFormat&&!LessonDraft.FORMATS[position].equals(work.format))invalidateReview();
                }
                if (quiz() && parent == answer && position != ((QuizDraft) draft).items.get(index).answer + 1)
                    invalidateReview();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        };
        language.setOnItemSelectedListener(selection);
        if (answer != null) answer.setOnItemSelectedListener(selection);
        if(lesson()){grade.setOnItemSelectedListener(selection);subject.setOnItemSelectedListener(selection);lessonFormat.setOnItemSelectedListener(selection);}
    }
    private void reviewDraft() {
        capture();
        String problem = draft.reviewProblem();
        if (problem != null) {
            invalidateReview();
            report(problem);
            new AlertDialog.Builder(this).setTitle(capitalTool() + " is not ready").setMessage(problem)
                .setPositiveButton("OK", null).show();
            return;
        }
        new AlertDialog.Builder(this).setTitle("Confirm teacher review?")
            .setMessage("You are responsible for checking all " + draft.itemCount()
                + reviewDescription() + ", language and curriculum suitability. Review unlocks classroom exports only for this exact draft. Editing or reopening a file clears review.")
            .setNegativeButton("Cancel", null).setPositiveButton("Confirm review", (dialog, which) -> {
                try { capture(); reviewed.approve(draft); refreshControls(); report("Teacher review confirmed for the current draft."); }
                catch (IllegalArgumentException invalid) { invalidateReview(); refreshControls(); report("Draft changed or invalid. Review again."); }
            }).show();
    }
    private void exportDraft(boolean includeKey) {
        capture();
        try {
            byte[] snapshot = reviewed.export(draft, includeKey);
            startWrite(includeKey ? TEACHER : STUDENT, snapshot, "text/plain",
                "teachmate-" + (pairedCopies() ? (includeKey ? "teacher-" : "student-") : "") + toolName() + ".txt");
        } catch (IllegalStateException | IllegalArgumentException invalid) {
            reviewed.invalidate(); refreshControls(); report("Complete and review the exact draft before exporting.");
        }
    }
    private void exportWord(boolean includeKey) {
        capture();
        final java.util.function.Supplier<byte[]> prepared;
        try { prepared = reviewed.prepareDocx(draft, includeKey); }
        catch (IllegalStateException | IllegalArgumentException invalid) {
            reviewed.invalidate(); refreshControls(); report("Complete and review the exact draft before exporting."); return;
        }
        final String filename = "teachmate-" + (pairedCopies() ? (includeKey ? "teacher-" : "student-") : "") + toolName() + ".docx";
        setBusy(true);
        report("Preparing Word document…");
        files.execute(() -> {
            try {
                byte[] docx = prepared.get();
                runOnUiThread(() -> { if (active()) startWrite(includeKey ? TEACHER_DOCX : STUDENT_DOCX, docx, DocxExport.MIME, filename); });
            } catch (DocxExport.InvalidXmlText invalid) {
                runOnUiThread(() -> { if (active()) libraryResult("Word cannot represent one or more control characters. Edit the affected text and review again; current draft retained."); });
            } catch (RuntimeException failure) {
                runOnUiThread(() -> { if (active()) libraryResult("Word generation failed; current draft retained."); });
            }
        });
    }
    private PdfPlan preparePdf(boolean includeKey){
        capture();
        try{return reviewed.preparePdf(draft,includeKey);}
        catch(IllegalStateException invalid){
            reviewed.invalidate();refreshControls();report("Complete and review the exact draft before exporting or printing.");
        }catch(IllegalArgumentException unsupported){
            report("PDF cannot represent the text or exceeds its limits. Edit and review again, or use an existing export format; draft retained.");
        }
        return null;
    }
    private void previewPdf(boolean includeKey){
        if(preview!=null)return;
        PdfPlan plan=preparePdf(includeKey);if(plan==null)return;
        String copy=pairedCopies()?(includeKey?"Teacher copy (private key)":"Student copy"):capitalTool();
        preview=new PdfPreviewDialog(this,plan,copy,new PdfPreviewDialog.Actions(){
            @Override public void save(PdfExport.Pages pages,PdfPaper paper){
                if(active()&&reviewed.authorized(draft))savePdf(plan,includeKey,pages,paper.filename(plan.filename));
            }
            @Override public void print(PdfPaper paper){
                if(active()&&reviewed.authorized(draft))confirmPrint(plan,includeKey,paper);
            }
            @Override public void closed(){preview=null;}
        });
    }
    private void exportPdf(boolean includeKey){
        PdfPlan plan=preparePdf(includeKey);if(plan==null)return;
        savePdf(plan,includeKey,null,plan.filename);
    }
    private void savePdf(PdfPlan plan,boolean includeKey,PdfExport.Pages pages,String filename){
        setBusy(true);report("Preparing PDF…");
        files.execute(()->{
            try{
                byte[] bytes=pages==null?PdfExport.bytes(plan):PdfExport.bytes(pages);
                runOnUiThread(()->{if(active())startWrite(includeKey?TEACHER_PDF:STUDENT_PDF,bytes,"application/pdf",filename);});
            }catch(Exception failure){
                runOnUiThread(()->{if(active())libraryResult("PDF generation failed or exceeded page/size limits; current draft retained.");});
            }
        });
    }
    private void printDraft(boolean includeKey){
        PdfPlan plan=preparePdf(includeKey);if(plan==null)return;
        confirmPrint(plan,includeKey,PdfPaper.letter());
    }
    private void confirmPrint(PdfPlan plan,boolean includeKey,PdfPaper paper){
        new AlertDialog.Builder(this).setTitle("Open Android print?")
            .setMessage((pairedCopies()&&includeKey?"The teacher copy includes the private answer key. ":"")+
                "Android and your selected print service will receive only this reviewed copy. Initial paper: "+paper.label()+". Choose the printer or Save as PDF yourself; the service may change layout.")
            .setNegativeButton("Cancel",null).setPositiveButton("Continue to print",(d,w)->{
                try{
                    android.print.PrintManager manager=(android.print.PrintManager)getSystemService(PRINT_SERVICE);
                    if(manager==null)throw new IllegalStateException("Print unavailable");
                    manager.print(plan.filename,new PdfPrintAdapter(plan),PdfExport.attributes(paper));
                    report("Opened Android print; confirmation and destination are controlled by the print service.");
                }catch(RuntimeException unavailable){report("Android print unavailable; use local PDF export. Current draft retained.");}
            }).show();
    }
    private void saveDraft() {
        capture();
        try { startWrite(SAVE, draft.encode(), "application/json", "teachmate-" + toolName() + "-draft.json"); }
        catch (IllegalArgumentException invalid) {
            report("Unable to save: invalid draft text or size. Keep the current draft and correct the fields.");
        }
    }
    private boolean active() { return !isDestroyed() && !isFinishing(); }
    private void libraryResult(String message) {
        if (active()) { setBusy(false); report(message); }
    }
    private void saveToLibrary() {
        capture();
        final TeachingDraft snapshot;
        try { snapshot = TeachingDraft.decode(draft.encode()); }
        catch (IllegalArgumentException invalid) { report("Invalid draft text; current draft retained."); return; }
        setBusy(true);
        report("Saving a private library snapshot…");
        files.execute(() -> {
            String outcome;
            try {
                DraftLibrary next = library.append(snapshot);
                outcome = "Private library snapshot saved (" + next.size() + " of " + DraftLibrary.MAX_ENTRIES
                    + "). Later edits are not saved automatically.";
            } catch (IllegalArgumentException limit) {
                outcome = "Private library capacity reached. Back up and remove snapshots before saving again.";
            } catch (Exception failed) {
                outcome = "Library save failed; current draft and previous library retained. Restore a valid backup if the library is corrupt.";
            }
            final String message = outcome;
            runOnUiThread(() -> libraryResult(message));
        });
    }
    private void browseLibrary() {
        capture();
        setBusy(true);
        files.execute(() -> {
            try {
                LibraryStore.Current current = library.inspect();
                if (current.corrupt()) {
                    runOnUiThread(() -> libraryResult("Private library is corrupt. Restore a valid backup to replace it.")); return;
                }
                if (current.library.size() == 0) {
                    runOnUiThread(() -> libraryResult("Private library is empty. Save a snapshot first.")); return;
                }
                String[] labels = new String[current.library.size()];
                for (int i = 0; i < labels.length; i++) {
                    TeachingDraft entry = current.library.openDraft(i);
                    labels[i] = (i + 1) + ". " + snapshotTitle(entry) + " · " + entry.itemCount() + libraryItemLabel(entry) + " · " + entry.getLanguage();
                }
                runOnUiThread(() -> {
                    if (!active()) return;
                    new AlertDialog.Builder(this).setTitle("Private library (newest first)")
                        .setItems(labels, (d, position) -> snapshotActions(current, position))
                        .setNegativeButton("Cancel", (d, w) -> libraryResult("Library browsing cancelled; current draft retained."))
                        .setOnCancelListener(d -> libraryResult("Library browsing cancelled; current draft retained.")).show();
                });
            } catch (Exception failed) { runOnUiThread(() -> libraryResult("Unable to read the private library; current draft retained.")); }
        });
    }
    private static String snapshotTitle(TeachingDraft entry) {
        String title = entry.getTitle().replaceAll("[\\p{C}\\s]+", " ").trim();
        if (title.isEmpty()) return "(untitled)";
        int count = title.codePointCount(0, title.length());
        return count > 100 ? title.substring(0, title.offsetByCodePoints(0, 100)) + "…" : title;
    }
    private void snapshotActions(LibraryStore.Current current, int position) {
        files.execute(() -> {
            try {
                TeachingDraft candidate = current.library.openDraft(position);
                runOnUiThread(() -> { if (active()) showSnapshotActions(current, position, candidate); });
            } catch (Exception failed) { runOnUiThread(() -> libraryResult("Unable to open snapshot; current draft retained.")); }
        });
    }
    private void showSnapshotActions(LibraryStore.Current current, int position, TeachingDraft candidate) {
        new AlertDialog.Builder(this).setTitle(snapshotTitle(candidate))
            .setMessage(toolName(candidate.kind()) + ": " + candidate.itemCount() + libraryItemLabel(candidate) + "\nLanguage: " + candidate.getLanguage()
                + "\nOpening replaces the current in-memory draft and clears teacher review. Deletion removes only this saved snapshot.")
            .setNeutralButton("Delete snapshot", (d, w) -> confirmDelete(current, position, candidate))
            .setNegativeButton("Cancel", (d, w) -> libraryResult("Library browsing cancelled; current draft retained."))
            .setPositiveButton("Open snapshot", (d, w) -> confirmSnapshotOpen(candidate))
            .setOnCancelListener(d -> libraryResult("Library browsing cancelled; current draft retained.")).show();
    }
    private void confirmSnapshotOpen(TeachingDraft candidate) {
        new AlertDialog.Builder(this).setTitle("Replace current " + toolName() + " draft?")
            .setMessage("Open saved " + toolName(candidate.kind()) + " snapshot: " + snapshotTitle(candidate) + "? Unsaved current changes will be replaced. Review is not imported.")
            .setNegativeButton("Cancel", (d, w) -> libraryResult("Library open cancelled; current draft retained."))
            .setPositiveButton("Replace", (d, w) -> {
                replaceCurrent(candidate);
                report("Private library snapshot reopened. Teacher review is required before classroom export.");
            }).setOnCancelListener(d -> libraryResult("Library open cancelled; current draft retained.")).show();
    }
    private void confirmDelete(LibraryStore.Current current, int position, TeachingDraft candidate) {
        new AlertDialog.Builder(this).setTitle("Delete saved snapshot?")
            .setMessage("Delete " + snapshotTitle(candidate) + " from the private library? This does not change the current editor or external backups.")
            .setNegativeButton("Cancel", (d, w) -> libraryResult("Library deletion cancelled; snapshot retained."))
            .setPositiveButton("Delete", (d, w) -> {
                files.execute(() -> {
                    String outcome;
                    try { library.replace(current, current.library.remove(position)); outcome = "Private library snapshot deleted; current draft retained."; }
                    catch (Exception failed) { outcome = "Library deletion failed or library changed; reopen the library and try again."; }
                    final String message = outcome;
                    runOnUiThread(() -> libraryResult(message));
                });
            }).setOnCancelListener(d -> libraryResult("Library deletion cancelled; snapshot retained.")).show();
    }
    private void backupLibrary() {
        capture();
        setBusy(true);
        files.execute(() -> {
            try {
                LibraryStore.Current current = library.inspect();
                if (current.corrupt()) throw new java.io.IOException("Corrupt library");
                byte[] snapshot = current.library.encode();
                String filename = current.library.formatVersion() == 1 ? "teachmate-private-library.tmlib" : "teachmate-private-library-v" + current.library.formatVersion() + ".tmlib";
                runOnUiThread(() -> {
                    if (active()) startWrite(BACKUP_LIBRARY, snapshot, "application/octet-stream", filename);
                });
            } catch (Exception failed) { runOnUiThread(() -> libraryResult("Unable to back up the private library; existing data retained.")); }
        });
    }
    private void restoreLibrary() {
        capture();
        pendingRequest = RESTORE_LIBRARY;
        setBusy(true);
        try { startActivityForResult(documentIntent(Intent.ACTION_OPEN_DOCUMENT, "*/*"), RESTORE_LIBRARY); }
        catch (ActivityNotFoundException | SecurityException unavailable) {
            pendingRequest = 0; libraryResult("No document picker available.");
        }
    }
    private void readLibraryBackup(Uri uri, boolean merge) {
        files.execute(() -> {
            final DraftLibrary candidate;
            final LibraryStore.Current current;
            final DraftLibrary merged;
            try {
                try (InputStream input = getContentResolver().openInputStream(uri)) {
                    if (input == null) throw new java.io.IOException("No input");
                    candidate = DraftLibrary.decode(DraftLibrary.readBounded(input));
                }
                current = library.inspect();
                if(merge&&current.corrupt())throw new java.io.IOException("Corrupt library");
                merged=merge?current.library.merge(candidate):candidate;
            } catch (Exception invalid) {
                runOnUiThread(() -> libraryResult("Invalid or unreadable private library backup; current library and draft retained."));
                return;
            }
            runOnUiThread(() -> {
                if (!active()) return;
                if(merge){
                    int added=merged.size()-current.library.size();
                    if(added==0){libraryResult("No new snapshots. Current library and draft retained.");return;}
                    new AlertDialog.Builder(this).setTitle("Merge private library?")
                        .setMessage("Incoming snapshots: "+candidate.size()+"\nNew copies: "+added+"\nIdentical snapshots skipped: "+(candidate.size()-added)+"\nNo existing snapshots or current draft will be changed.")
                        .setNegativeButton("Cancel",(d,w)->libraryResult("Merge cancelled. No changes made."))
                        .setPositiveButton("Merge snapshots",(d,w)->files.execute(()->{
                            String outcome;
                            try{library.replace(current,merged);outcome="Private snapshots merged: "+added+". Current draft retained.";}
                            catch(Exception failed){outcome="Library changed or merge failed. No changes made.";}
                            final String message=outcome;runOnUiThread(()->libraryResult(message));
                        })).setOnCancelListener(d->libraryResult("Merge cancelled. No changes made.")).show();
                    return;
                }
                String existing = current.corrupt() ? "The current private library is corrupt."
                    : "The current private library contains " + current.library.size() + " snapshot(s).";
                new AlertDialog.Builder(this).setTitle("Replace entire private library?")
                    .setMessage(existing + "\nBackup contains " + candidate.size()
                        + " snapshot(s). Restoring replaces the whole saved library; it does not merge or change the current editor. Backup your existing library first if needed.")
                    .setNegativeButton("Cancel", (d, w) -> libraryResult("Library restore cancelled; current library and draft retained."))
                    .setPositiveButton("Restore library", (d, w) -> {
                        files.execute(() -> {
                            String outcome;
                            try { library.replace(current, candidate); outcome = "Private library restored (" + candidate.size() + " snapshots); current draft retained."; }
                            catch (Exception failed) { outcome = "Library restore failed or library changed; existing library and draft retained."; }
                            final String message = outcome;
                            runOnUiThread(() -> libraryResult(message));
                        });
                    }).setOnCancelListener(d -> libraryResult("Library restore cancelled; current library and draft retained.")).show();
            });
        });
    }
    private void exportDesktopLibrary(){
        capture();setBusy(true);
        files.execute(()->{
            try{
                LibraryStore.Current current=library.inspect();
                if(current.corrupt())throw new java.io.IOException("Corrupt library");
                byte[] bytes=LessonInterchange.exportLibrary(current.library);
                runOnUiThread(()->{if(active())startWrite(EXPORT_DESKTOP_LIBRARY,bytes,"application/json","teachmate-windows-lessons.json");});
            }catch(Exception failed){runOnUiThread(()->libraryResult("Unable to export saved lessons. Existing data retained."));}
        });
    }
    private void mergeDesktopLibrary(Uri uri){
        final String language=draft.getLanguage();
        files.execute(()->{
            final LibraryStore.Current current;
            final LessonInterchange.Merge merge;
            try{
                current=library.inspect();
                if(current.corrupt())throw new java.io.IOException("Corrupt library");
                try(InputStream input=getContentResolver().openInputStream(uri)){
                    if(input==null)throw new java.io.IOException("No input");
                    merge=LessonInterchange.previewMerge(current.library,QuizDraft.readBounded(input),language);
                }
            }catch(Exception invalid){runOnUiThread(()->libraryResult("Windows backup invalid, too large, or library capacity exceeded. No changes made."));return;}
            runOnUiThread(()->{
                if(!active())return;
                if(merge.added==0){libraryResult("No new lessons. Existing library and draft retained.");return;}
                new AlertDialog.Builder(this).setTitle("Merge Windows lessons?")
                    .setMessage("Incoming lessons: "+merge.total+"\nNew copies: "+merge.added+"\nIdentical content skipped: "+(merge.total-merge.added)+"\nExisting snapshots and the current draft are retained. Imported lessons use "+language+" display language and require teacher review.")
                    .setNegativeButton("Cancel",(d,w)->libraryResult("Windows merge cancelled. No changes made."))
                    .setPositiveButton("Merge lessons",(d,w)->files.execute(()->{
                        String result;
                        try{library.replace(current,merge.candidate);result="Windows lessons merged: "+merge.added+". Current draft retained.";}
                        catch(Exception failed){result="Library changed or merge failed. No changes made.";}
                        final String message=result;runOnUiThread(()->libraryResult(message));
                    }))
                    .setOnCancelListener(d->libraryResult("Windows merge cancelled. No changes made.")).show();
            });
        });
    }
    private void startWrite(int request, byte[] snapshot, String mime, String filename) {
        pendingSave = snapshot;
        pendingRequest = request;
        Intent intent = documentIntent(Intent.ACTION_CREATE_DOCUMENT, mime);
        intent.putExtra(Intent.EXTRA_TITLE, filename);
        setBusy(true);
        try { startActivityForResult(intent, request); }
        catch (ActivityNotFoundException | SecurityException unavailable) {
            pendingSave = null; pendingRequest = 0; setBusy(false); report("No document picker available.");
        }
    }
    private void exportDesktopLesson(){
        capture();
        try{startWrite(DESKTOP_LESSON,LessonInterchange.exportBackup((LessonDraft)draft),"application/json","teachmate-desktop-lesson.json");}
        catch(IllegalArgumentException invalid){report("Enter a lesson topic and valid context before desktop transfer. Current draft retained.");}
    }
    private void openDraft() { openFile(OPEN); }
    private void openFile(int request) {
        capture();
        pendingRequest = request;
        setBusy(true);
        try { startActivityForResult(documentIntent(Intent.ACTION_OPEN_DOCUMENT, "*/*"), request); }
        catch (ActivityNotFoundException | SecurityException unavailable) {
            pendingRequest = 0; setBusy(false); report("No document picker available.");
        }
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != OPEN && request != SAVE && request != STUDENT && request != TEACHER && request != BACKUP_LIBRARY && request != RESTORE_LIBRARY && request != STUDENT_DOCX && request != TEACHER_DOCX && request != DESKTOP_LESSON && request != IMPORT_DESKTOP_LESSON && request != STUDENT_PDF && request != TEACHER_PDF && request != MERGE_DESKTOP_LIBRARY && request != EXPORT_DESKTOP_LIBRARY && request != MERGE_PRIVATE_LIBRARY) return;
        if (pendingRequest != 0 && request != pendingRequest) return;
        Uri uri = data == null ? null : data.getData();
        byte[] snapshot = pendingSave;
        int activeRequest = pendingRequest;
        pendingSave = null;
        pendingRequest = 0;
        if (result != RESULT_OK || uri == null) {
            setBusy(false); report("File operation cancelled; current draft retained."); return;
        }
        if (!"content".equals(uri.getScheme())) {
            setBusy(false); report("Unsupported document location; current draft retained."); return;
        }
        if (activeRequest != request || (request != OPEN && request != IMPORT_DESKTOP_LESSON && request != RESTORE_LIBRARY && request != MERGE_DESKTOP_LIBRARY && request != MERGE_PRIVATE_LIBRARY && snapshot == null)) {
            setBusy(false); report("File operation interrupted. Reopen or save again."); return;
        }
        setBusy(true);
        report(request == OPEN || request == IMPORT_DESKTOP_LESSON || request == RESTORE_LIBRARY || request == MERGE_DESKTOP_LIBRARY || request == MERGE_PRIVATE_LIBRARY ? "Validating selected file…" : "Writing selected file…");
        if (request == RESTORE_LIBRARY || request == MERGE_PRIVATE_LIBRARY) { readLibraryBackup(uri,request==MERGE_PRIVATE_LIBRARY); return; }
        if(request==MERGE_DESKTOP_LIBRARY){mergeDesktopLibrary(uri);return;}
        final String currentKind = draft.kind(), currentLanguage=draft.getLanguage();
        files.execute(() -> {
            if (request != OPEN && request != IMPORT_DESKTOP_LESSON) {
                String message;
                try (OutputStream output = getContentResolver().openOutputStream(uri, "wt")) {
                    if (output == null) throw new java.io.IOException("No output");
                    output.write(snapshot);
                    output.flush();
                    message = request == SAVE
                        ? "Private draft snapshot saved. Later edits are not saved automatically. Keep the file private; it includes answers."
                        : request == BACKUP_LIBRARY ? "Private library backup saved. Keep it private; it contains answers."
                        : request == EXPORT_DESKTOP_LIBRARY ? "Saved lessons exported to Windows backup. Keep it private."
                        : request == DESKTOP_LESSON ? "Private desktop lesson backup saved."
                        : request == STUDENT_DOCX ? ("lesson".equals(currentKind) ? "Lesson Word saved." : "reviewer".equals(currentKind) ? "Reviewer Word saved." : "rubric".equals(currentKind) ? "Rubric Word saved." : "Student Word saved; no answer key appended.")
                        : request == STUDENT_PDF ? (pairedCopiesKind(currentKind)?"Student PDF saved; no answer key appended.":("lesson".equals(currentKind)?"Lesson PDF saved.":"reviewer".equals(currentKind)?"Reviewer PDF saved.":"Rubric PDF saved."))
                        : request == TEACHER_PDF ? "Teacher PDF saved; keep the answer key private."
                        : request == TEACHER_DOCX ? "Teacher Word saved; keep the answer key private."
                        : request == STUDENT ? ("lesson".equals(currentKind) ? "Lesson text saved." : "reviewer".equals(currentKind) ? "Reviewer text saved." : "rubric".equals(currentKind) ? "Rubric text saved." : "Student text saved; no answer key appended.")
                        : "Teacher text saved; keep the answer key private.";
                } catch (Exception failed) { message = "Save failed; current draft retained. The selected output may be incomplete."; }
                final String outcome = message;
                runOnUiThread(() -> { if (!isDestroyed() && !isFinishing()) { setBusy(false); report(outcome); } });
            } else {
                final TeachingDraft candidate;
                try (InputStream input = getContentResolver().openInputStream(uri)) {
                    if (input == null) throw new java.io.IOException("No input");
                    byte[] bytes=QuizDraft.readBounded(input);
                    candidate = request==IMPORT_DESKTOP_LESSON?LessonInterchange.importBackup(bytes,currentLanguage):TeachingDraft.decode(bytes);
                    if (!currentKind.equals(candidate.kind())) throw new IllegalArgumentException("Wrong draft kind");
                } catch (Exception invalid) {
                    runOnUiThread(() -> { if (!isDestroyed() && !isFinishing()) {
                        setBusy(false); report(request==IMPORT_DESKTOP_LESSON?"Invalid desktop lesson file; select a supported one-lesson schema-1 backup. Current draft retained.":"Invalid or unreadable private " + toolName() + " draft; current draft retained.");
                    } });
                    return;
                }
                runOnUiThread(() -> {
                    if (isDestroyed() || isFinishing()) return;
                    new AlertDialog.Builder(this).setTitle("Replace current " + toolName() + " draft?")
                        .setMessage("Selected draft: " + snapshotTitle(candidate)
                            + "\n" + candidate.itemCount() + libraryItemLabel(candidate) + "\nLanguage: " + candidate.getLanguage()
                            + "\nThis replaces your current in-memory draft. Review authorization is not imported.")
                        .setNegativeButton("Cancel", (d, w) -> { setBusy(false); report("Import cancelled; current draft retained."); })
                        .setPositiveButton("Replace", (d, w) -> {
                            replaceCurrent(candidate);
                            report(request==IMPORT_DESKTOP_LESSON?"Desktop lesson imported. Teacher review required; selected display language retained.":"Private draft reopened. Teacher review is required before classroom export.");
                        })
                        .setOnCancelListener(d -> { setBusy(false); report("Import cancelled; current draft retained."); }).show();
                });
            }
        });
    }
    @Override public void onBackPressed() {
        if (busy) { report("Wait for the current file operation."); return; }
        new AlertDialog.Builder(this).setTitle("Leave offline " + toolName() + "?")
            .setMessage("Unsaved changes are not recovered after leaving. Save a private library snapshot or draft file first if needed.")
            .setNegativeButton("Stay", null).setPositiveButton("Leave", (d, w) -> finish()).show();
    }
    @Override protected void onDestroy() {
        if(preview!=null)preview.close();
        super.onDestroy();
        files.shutdownNow();
    }
}
