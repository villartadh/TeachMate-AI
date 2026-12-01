package org.teachmate.offline;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import java.util.concurrent.atomic.AtomicReference;

/** No third-party instrumentation dependency. Exercises the real Activity and platform runtime. */
public final class OfflineSmokeRunner extends Instrumentation {
    @Override public void onCreate(Bundle args) { super.onCreate(args); start(); }
    @Override public void onStart() {
        Bundle result = new Bundle();
        Activity activity = null;
        try {
            QuizDraft sample = new QuizDraft();
            sample.title = "Pagsusulit 🌟";
            if (!sample.title.equals(QuizDraft.decode(sample.encode()).title)) throw new AssertionError("codec");
            Intent intent = new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity = startActivitySync(intent);
            final MainActivity screen = (MainActivity) activity;
            AtomicReference<Throwable> failure = new AtomicReference<>();
            runOnMainSync(() -> {
                try {
                    View root = screen.getWindow().getDecorView();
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
                } catch (Throwable error) { failure.set(error); }
            });
            if (failure.get() != null) throw new AssertionError("UI smoke", failure.get());
            result.putString("stream", "\nTEACHMATE_ANDROID_TESTS_PASS: codec, native launch, add, navigation, retention, cancel, URI boundary\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable error) {
            result.putString("stream", "\nTEACHMATE_ANDROID_TESTS_FAIL: " + error + "\n");
            finish(Activity.RESULT_CANCELED, result);
        } finally {
            if (activity != null) activity.finish();
        }
    }
    private static void expect(boolean ok, String name) { if (!ok) throw new AssertionError(name); }
    private static View find(View view, java.util.function.Predicate<View> match) {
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
