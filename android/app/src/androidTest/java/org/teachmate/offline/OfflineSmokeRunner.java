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
    @Override public void onCreate(Bundle args) { super.onCreate(args); start(); }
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
            waitNode(true, node -> true, "open system picker");
            for (int i = 0; i < 3 && !statusStarts("File operation cancelled;"); i++) {
                expect(ui.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK), "system back");
                SystemClock.sleep(400);
            }
            waitStatus("File operation cancelled;");
            expectLocked(false);
            result.putString("stream", "\nTEACHMATE_ANDROID_TESTS_PASS: codec, native launch, navigation, retention, review gate, real SAF draft save/open/cancel/replace, real invalid import refusal, separate student/teacher text export\nUnrelated Pixel Launcher ANRs dismissed: " + launcherAnrsDismissed + "\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable error) {
            result.putString("stream", "\nTEACHMATE_ANDROID_TESTS_FAIL stage=" + stage + ": " + error
                + "\nActive window: " + hierarchy() + "\n");
            finish(Activity.RESULT_CANCELED, result);
        } finally {
            if (screen != null) screen.finish();
        }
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
        onMain(() -> expect(button(root(), "Export student text").isEnabled() != locked
            && button(root(), "Export teacher text").isEnabled() != locked, "review gate state " + locked));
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
    private void saveWithPicker(String appButton, String expectedStatus) {
        onMain(() -> button(root(), appButton).performClick());
        selectDownloads();
        click(waitNode(true, n -> label(n, "Save"), "system Save button"));
        waitStatus(expectedStatus);
    }
    private void openWithPicker(String file) {
        onMain(() -> button(root(), "Open private quiz draft").performClick());
        selectDownloads();
        click(waitNode(true, n -> label(n, file), "local file " + file));
    }
    private void selectDownloads() {
        // DocumentsUI's window may be visible before its toolbar is populated.
        // Wait for the actual location title or navigation control, not a bare root.
        AccessibilityNodeInfo toolbar = waitNode(true, n -> idEnds(n, ":id/toolbar")
            && findNode(n, child -> label(child, "Downloads") || rootMenu(child)) != null,
            "document picker toolbar readiness");
        if (findNode(toolbar, n -> label(n, "Downloads")) != null) return;
        AccessibilityNodeInfo menu = waitNode(true, n -> rootMenu(n) && hasClickableAncestor(n), "picker navigation menu");
        click(menu);
        click(waitNode(true, n -> label(n, "Downloads") && !within(n, ":id/toolbar") && hasClickableAncestor(n), "clickable Downloads root"));
        waitNode(true, n -> idEnds(n, ":id/toolbar") && findNode(n, child -> label(child, "Downloads")) != null, "Downloads toolbar after selection");
        SystemClock.sleep(400);
    }
    private void clickAppDialog(String label) {
        click(waitNode(false, n -> label(n, label), "app dialog action " + label));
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
    private static void click(AccessibilityNodeInfo node) {
        for (AccessibilityNodeInfo n = node; n != null; n = n.getParent()) {
            if (n.isClickable() && n.isEnabled() && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return;
        }
        throw new AssertionError("Accessibility click unavailable for " + node.getText() + " / " + desc(node));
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
        if (n == null || depth > 24 || out.length() > 14000) return;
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
