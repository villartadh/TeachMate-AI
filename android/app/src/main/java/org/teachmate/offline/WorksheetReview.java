package org.teachmate.offline;

import java.util.HashSet;
import java.util.Set;

/** Worksheet review follows the desktop parseWorksheet and Word paragraph contract. */
public final class WorksheetReview extends ReviewGate {
    public static String problem(WorksheetDraft draft) {
        try { draft.encode(); } catch (IllegalArgumentException invalid) { return "Invalid draft text or size."; }
        if (QuizReview.trimmed(draft.title).isEmpty()) return "Enter a worksheet title.";
        if (QuizReview.trimmed(draft.instructions).isEmpty()) return "Enter worksheet instructions.";
        Set<String> activities = new HashSet<>();
        for (int i = 0; i < draft.items.size(); i++) {
            WorksheetDraft.Item item = draft.items.get(i);
            String prefix = "Activity " + (i + 1) + ": ";
            if (QuizReview.trimmed(item.activity).isEmpty()) return prefix + "enter the activity.";
            if (QuizReview.trimmed(item.answer).isEmpty()) return prefix + "enter the expected answer.";
            if (!activities.add(QuizReview.key(item.activity))) return prefix + "activity duplicates another activity.";
        }
        return null;
    }
    public static String worksheetText(WorksheetDraft draft, boolean teacher) {
        String problem = problem(draft);
        if (problem != null) throw new IllegalArgumentException(problem);
        boolean filipino = "Filipino".equals(draft.language);
        StringBuilder out = new StringBuilder(QuizReview.trimmed(draft.title)).append('\n')
            .append(filipino ? "Pangalan: ____________________    Iskor: ______" : "Name: ____________________    Score: ______")
            .append('\n').append(QuizReview.trimmed(draft.instructions)).append('\n');
        for (int i = 0; i < draft.items.size(); i++) {
            out.append('\n').append(i + 1).append(". ").append(QuizReview.trimmed(draft.items.get(i).activity))
                .append("\n________________________________________\n");
        }
        if (teacher) {
            out.append('\n').append(filipino ? "Susi sa Pagwawasto" : "Answer Key");
            for (int i = 0; i < draft.items.size(); i++)
                out.append('\n').append(i + 1).append(". ").append(QuizReview.trimmed(draft.items.get(i).answer));
        }
        return out.toString();
    }
}
