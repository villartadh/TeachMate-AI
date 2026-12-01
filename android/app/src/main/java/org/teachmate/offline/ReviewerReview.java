package org.teachmate.offline;

import java.util.HashSet;
import java.util.Set;

/** Reviewer review follows the desktop parseReviewer and Word paragraph contract. */
public final class ReviewerReview extends ReviewGate {
    public static String problem(ReviewerDraft draft) {
        try { draft.encode(); } catch (IllegalArgumentException invalid) { return "Invalid draft text or size."; }
        if (QuizReview.trimmed(draft.title).isEmpty()) return "Enter a reviewer title.";
        if (QuizReview.trimmed(draft.overview).isEmpty()) return "Enter reviewer overview.";
        Set<String> concepts = new HashSet<>();
        for (int i = 0; i < draft.items.size(); i++) {
            ReviewerDraft.Item item = draft.items.get(i);
            String prefix = "Concept " + (i + 1) + ": ";
            if (QuizReview.trimmed(item.concept).isEmpty()) return prefix + "enter the concept.";
            if (QuizReview.trimmed(item.explanation).isEmpty()) return prefix + "enter the explanation.";
            if (!concepts.add(QuizReview.key(item.concept))) return prefix + "concept duplicates another concept.";
        }
        return null;
    }
    public static String reviewerText(ReviewerDraft draft, boolean teacher) {
        String problem = problem(draft);
        if (problem != null) throw new IllegalArgumentException(problem);
        StringBuilder out = new StringBuilder(QuizReview.trimmed(draft.title)).append('\n')
            .append(QuizReview.trimmed(draft.overview)).append('\n');
        for (int i = 0; i < draft.items.size(); i++) {
            out.append('\n').append(i + 1).append(". ").append(QuizReview.trimmed(draft.items.get(i).concept))
                .append('\n').append(QuizReview.trimmed(draft.items.get(i).explanation)).append('\n');
        }
        return out.toString();
    }
}
