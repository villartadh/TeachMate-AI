package org.teachmate.offline;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Authorization belongs only to one reviewed object and exact private snapshot. */
public class ReviewGate {
    private byte[] approved;
    private TeachingDraft approvedDraft;
    public void approve(TeachingDraft draft) {
        invalidate();
        if (draft.reviewProblem() != null) throw new IllegalArgumentException("Incomplete teaching draft");
        approved = draft.encode();
        approvedDraft = draft;
    }
    public void invalidate() { approved = null; approvedDraft = null; }
    public boolean isReviewed() { return approved != null; }
    public boolean authorized(TeachingDraft draft) {
        if (approved == null) return false;
        if (draft != approvedDraft) { invalidate(); return false; }
        try {
            if (Arrays.equals(approved, draft.encode())) return true;
        } catch (IllegalArgumentException ignored) {}
        invalidate();
        return false;
    }
    public byte[] export(TeachingDraft draft, boolean teacher) {
        if (!authorized(draft) || draft.reviewProblem() != null)
            throw new IllegalStateException("Review required");
        return draft.classroomText(teacher).getBytes(StandardCharsets.UTF_8);
    }
}
