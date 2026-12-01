package org.teachmate.offline;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Explicit review authorization for one exact in-memory draft; never serialized. */
public final class QuizReview {
    private static final String WS = "[\\u0009-\\u000d\\u0020\\u00a0\\u1680\\u2000-\\u200a\\u2028\\u2029\\u202f\\u205f\\u3000\\ufeff]";
    private static final Pattern EDGES = Pattern.compile("^" + WS + "+|" + WS + "+$");
    private static final Pattern RUN = Pattern.compile(WS + "+");
    private byte[] approved;
    private QuizDraft approvedDraft;

    private static String trimmed(String value) { return EDGES.matcher(value).replaceAll(""); }
    private static String key(String value) {
        return RUN.matcher(Normalizer.normalize(trimmed(value), Normalizer.Form.NFKC)
            .toLowerCase(Locale.ROOT)).replaceAll(" ");
    }
    public static String problem(QuizDraft draft) {
        try { draft.encode(); } catch (IllegalArgumentException invalid) { return "Invalid draft text or size."; }
        if (trimmed(draft.title).isEmpty()) return "Enter a quiz title.";
        Set<String> questions = new HashSet<>();
        for (int i = 0; i < draft.items.size(); i++) {
            QuizDraft.Item q = draft.items.get(i);
            String prefix = "Question " + (i + 1) + ": ";
            if (trimmed(q.question).isEmpty()) return prefix + "enter the question.";
            if (!questions.add(key(q.question))) return prefix + "question duplicates another question.";
            Set<String> choices = new HashSet<>();
            for (String choice : q.choices) {
                if (trimmed(choice).isEmpty()) return prefix + "complete all four choices.";
                if (!choices.add(key(choice))) return prefix + "all four choices must be distinct.";
            }
            if (q.answer < 0 || q.answer > 3) return prefix + "choose the correct answer.";
        }
        return null;
    }
    public void approve(QuizDraft draft) {
        invalidate();
        if (problem(draft) != null) throw new IllegalArgumentException("Incomplete quiz");
        approved = draft.encode();
        approvedDraft = draft;
    }
    public void invalidate() { approved = null; approvedDraft = null; }
    public boolean isReviewed() { return approved != null; }
    public boolean authorized(QuizDraft draft) {
        if (approved == null) return false;
        if (draft != approvedDraft) { invalidate(); return false; }
        try {
            if (Arrays.equals(approved, draft.encode())) return true;
        } catch (IllegalArgumentException ignored) {}
        invalidate();
        return false;
    }
    public byte[] export(QuizDraft draft, boolean teacher) {
        if (!authorized(draft) || problem(draft) != null) throw new IllegalStateException("Review required");
        return assessmentText(draft, teacher).getBytes(StandardCharsets.UTF_8);
    }
    // Match the existing desktop assessmentText format. Student output never appends an answer key.
    public static String assessmentText(QuizDraft draft, boolean teacher) {
        String problem = problem(draft);
        if (problem != null) throw new IllegalArgumentException(problem);
        boolean filipino = "Filipino".equals(draft.language);
        StringBuilder out = new StringBuilder(trimmed(draft.title)).append('\n')
            .append(filipino ? "Pangalan: ____________________    Iskor: ______" : "Name: ____________________    Score: ______")
            .append("\n\n").append(filipino ? "Piliin ang tamang sagot." : "Choose the correct answer.").append("\n\n");
        for (int i = 0; i < draft.items.size(); i++) {
            QuizDraft.Item q = draft.items.get(i);
            out.append(i + 1).append(". ").append(trimmed(q.question)).append('\n');
            for (int j = 0; j < 4; j++) out.append("   ").append("ABCD".charAt(j)).append(". ")
                .append(trimmed(q.choices[j])).append('\n');
            if (teacher || i < draft.items.size() - 1) out.append('\n');
        }
        if (teacher) {
            out.append(filipino ? "Susi sa Pagwawasto" : "Answer Key");
            for (int i = 0; i < draft.items.size(); i++) out.append('\n').append(i + 1).append(". ")
                .append("ABCD".charAt(draft.items.get(i).answer));
        }
        return out.toString();
    }
}
