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

/** Native, offline manual quiz workspace. File operations require explicit teacher action. */
public final class MainActivity extends Activity {
    private static final int OPEN = 101, SAVE = 102;
    private final ExecutorService files = Executors.newSingleThreadExecutor();
    private QuizDraft draft = new QuizDraft();
    private int index = 0;
    private EditText title, question;
    private final EditText[] choices = new EditText[4];
    private Spinner language, answer;
    private TextView counter, status;
    private Button previous, next, add, remove, open, save;
    private byte[] pendingSave;
    private boolean busy;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        // Never let the platform autosave teacher content in instance-state bundles or Android backups.
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(245, 248, 250));
        scroll.setSaveEnabled(false);
        scroll.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(18), dp(18), dp(24));
        scroll.addView(content);
        scroll.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets safe = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            } else {
                v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });

        TextView heading = label(content, "TeachMate AI · Offline quiz", 25);
        heading.setTextColor(Color.rgb(13, 83, 87));
        label(content, "Manual authoring • No account, AI connection or network permission.", 15);
        label(content, "Private draft files contain answers. Save explicitly before leaving; no automatic recovery after process termination. Choose a local file location.", 14);
        label(content, "Quiz title", 16);
        title = field(content, "Enter quiz title", 1);
        label(content, "Draft language", 16);
        language = spinner(content, new String[]{"English", "Filipino"});
        counter = label(content, "", 20);
        label(content, "Question", 16);
        question = field(content, "Enter a question", 3);
        for (int i = 0; i < 4; i++) {
            label(content, "Choice " + (char) ('A' + i), 16);
            choices[i] = field(content, "Choice " + (char) ('A' + i), 2);
        }
        label(content, "Correct answer (optional while drafting)", 16);
        answer = spinner(content, new String[]{"Not selected", "A", "B", "C", "D"});

        LinearLayout navigation = row(content);
        previous = button(navigation, "Previous", () -> navigate(-1));
        next = button(navigation, "Next", () -> navigate(1));
        LinearLayout edit = row(content);
        add = button(edit, "Add question", () -> {
            capture();
            if (draft.items.size() < QuizDraft.MAX_ITEMS) {
                draft.items.add(new QuizDraft.Item());
                index = draft.items.size() - 1;
                showDraft();
            }
        });
        remove = button(edit, "Delete question", () -> {
            capture();
            if (draft.items.size() > 1) new AlertDialog.Builder(this)
                .setTitle("Delete this question?").setMessage("Only this question will be removed from the current draft.")
                .setNegativeButton("Cancel", null).setPositiveButton("Delete", (d, w) -> {
                    draft.items.remove(index);
                    index = Math.min(index, draft.items.size() - 1);
                    showDraft();
                }).show();
        });
        label(content, "Private draft recovery", 19);
        save = button(content, "Save private draft (.json)", this::saveDraft);
        open = button(content, "Open private quiz draft", this::openDraft);
        status = label(content, "Draft not saved. Teacher review is required in the desktop app before classroom export.", 14);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        setContentView(scroll);
        scroll.requestApplyInsets();
        showDraft();
        if (state != null) report("New blank session after process restart. Reopen a saved private draft if available.");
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
    private EditText field(LinearLayout parent, String hint, int lines) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextSize(16);
        e.setMinHeight(dp(52));
        e.setMinLines(lines);
        e.setMaxLines(8);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        e.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(QuizDraft.MAX_TEXT)});
        e.setSaveEnabled(false);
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
    private void capture() {
        draft.title = title.getText().toString();
        draft.language = language.getSelectedItemPosition() == 1 ? "Filipino" : "English";
        QuizDraft.Item item = draft.items.get(index);
        item.question = question.getText().toString();
        for (int i = 0; i < 4; i++) item.choices[i] = choices[i].getText().toString();
        item.answer = answer.getSelectedItemPosition() - 1;
    }
    private void navigate(int delta) {
        capture();
        index = Math.max(0, Math.min(draft.items.size() - 1, index + delta));
        showDraft();
    }
    private void showDraft() {
        title.setText(draft.title);
        language.setSelection("Filipino".equals(draft.language) ? 1 : 0);
        QuizDraft.Item item = draft.items.get(index);
        question.setText(item.question);
        for (int i = 0; i < 4; i++) choices[i].setText(item.choices[i]);
        answer.setSelection(item.answer + 1);
        counter.setText("Question " + (index + 1) + " of " + draft.items.size());
        refreshControls();
    }
    private void refreshControls() {
        previous.setEnabled(!busy && index > 0);
        next.setEnabled(!busy && index + 1 < draft.items.size());
        add.setEnabled(!busy && draft.items.size() < QuizDraft.MAX_ITEMS);
        remove.setEnabled(!busy && draft.items.size() > 1);
        open.setEnabled(!busy);
        save.setEnabled(!busy);
        title.setEnabled(!busy);
        language.setEnabled(!busy);
        question.setEnabled(!busy);
        answer.setEnabled(!busy);
        for (EditText choice : choices) choice.setEnabled(!busy);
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
    private void saveDraft() {
        capture();
        try { pendingSave = draft.encode(); }
        catch (IllegalArgumentException invalid) {
            report("Unable to save: invalid draft text or size. Keep the current draft and correct the fields.");
            return;
        }
        Intent intent = documentIntent(Intent.ACTION_CREATE_DOCUMENT, "application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "teachmate-quiz-draft.json");
        setBusy(true);
        try { startActivityForResult(intent, SAVE); }
        catch (ActivityNotFoundException unavailable) {
            pendingSave = null; setBusy(false); report("No document picker available.");
        }
    }
    private void openDraft() {
        capture();
        setBusy(true);
        try { startActivityForResult(documentIntent(Intent.ACTION_OPEN_DOCUMENT, "*/*"), OPEN); }
        catch (ActivityNotFoundException unavailable) {
            setBusy(false); report("No document picker available.");
        }
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != OPEN && request != SAVE) return;
        Uri uri = data == null ? null : data.getData();
        byte[] snapshot = pendingSave;
        pendingSave = null;
        if (result != RESULT_OK || uri == null) {
            setBusy(false); report("File operation cancelled; current draft retained."); return;
        }
        if (!"content".equals(uri.getScheme())) {
            setBusy(false); report("Unsupported document location; current draft retained."); return;
        }
        if (request == SAVE && snapshot == null) {
            setBusy(false); report("Save interrupted by process restart. Reopen your prior saved draft."); return;
        }
        setBusy(true);
        report(request == OPEN ? "Validating selected file…" : "Writing private draft…");
        files.execute(() -> {
            if (request == SAVE) {
                String message;
                try (OutputStream output = getContentResolver().openOutputStream(uri, "wt")) {
                    if (output == null) throw new java.io.IOException("No output");
                    output.write(snapshot);
                    output.flush();
                    message = "Private draft snapshot saved. Later edits are not saved automatically. Keep the file private; it includes answers.";
                } catch (Exception failed) { message = "Save failed; current draft retained. The selected output may be incomplete."; }
                final String outcome = message;
                runOnUiThread(() -> { if (!isDestroyed() && !isFinishing()) { setBusy(false); report(outcome); } });
            } else {
                try (InputStream input = getContentResolver().openInputStream(uri)) {
                    if (input == null) throw new java.io.IOException("No input");
                    QuizDraft candidate = QuizDraft.decode(QuizDraft.readBounded(input));
                    runOnUiThread(() -> {
                        if (isDestroyed() || isFinishing()) return;
                        new AlertDialog.Builder(this).setTitle("Replace current quiz draft?")
                            .setMessage("Selected draft: " + (candidate.title.isEmpty() ? "(untitled)" : candidate.title)
                                + "\nQuestions: " + candidate.items.size() + "\nLanguage: " + candidate.language
                                + "\nThis replaces your current in-memory draft. Review authorization is not imported.")
                            .setNegativeButton("Cancel", (d, w) -> { setBusy(false); report("Import cancelled; current draft retained."); })
                            .setPositiveButton("Replace", (d, w) -> {
                                draft = candidate; index = 0; setBusy(false); showDraft();
                                report("Private draft reopened. Teacher review is still required before classroom export.");
                            })
                            .setOnCancelListener(d -> { setBusy(false); report("Import cancelled; current draft retained."); }).show();
                    });
                } catch (Exception invalid) {
                    runOnUiThread(() -> { if (!isDestroyed() && !isFinishing()) {
                        setBusy(false); report("Invalid or unreadable private quiz draft; current draft retained.");
                    } });
                }
            }
        });
    }
    @Override public void onBackPressed() {
        if (busy) { report("Wait for the current file operation."); return; }
        new AlertDialog.Builder(this).setTitle("Leave offline quiz?")
            .setMessage("Unsaved changes are not recovered after leaving. Save a private draft first if needed.")
            .setNegativeButton("Stay", null).setPositiveButton("Leave", (d, w) -> finish()).show();
    }
    @Override protected void onDestroy() {
        super.onDestroy();
        files.shutdownNow();
    }
}
