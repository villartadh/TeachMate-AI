package org.teachmate.offline;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The desktop schema-1 reviewer recovery format; incomplete drafts are valid. */
public final class ReviewerDraft implements TeachingDraft {
    public String title = "", overview = "", language = "English";
    public final List<Item> items = new ArrayList<>();
    public static final class Item {
        public String concept = "", explanation = "";
    }
    public ReviewerDraft() { items.add(new Item()); }
    @Override public String kind() { return "reviewer"; }
    @Override public String getTitle() { return title; }
    @Override public void setTitle(String value) { title = value; }
    @Override public String getLanguage() { return language; }
    @Override public void setLanguage(String value) { language = value; }
    @Override public int itemCount() { return items.size(); }
    @Override public void addBlankItem() { items.add(new Item()); }
    @Override public void removeItem(int position) { items.remove(position); }
    @Override public String reviewProblem() { return ReviewerReview.problem(this); }
    @Override public String classroomText(boolean teacher) { return ReviewerReview.reviewerText(this, teacher); }

    public static ReviewerDraft decode(byte[] bytes) { return fromEnvelope(QuizDraft.parseEnvelope(bytes)); }
    static ReviewerDraft fromEnvelope(Map<?, ?> envelope) {
        QuizDraft.require("reviewer".equals(envelope.get("kind")));
        Map<?, ?> raw = QuizDraft.object(envelope.get("draft"), "title", "overview", "items");
        ReviewerDraft result = new ReviewerDraft();
        result.language = QuizDraft.checkedText(envelope.get("language"));
        result.title = QuizDraft.checkedText(raw.get("title"));
        result.overview = QuizDraft.checkedText(raw.get("overview"));
        result.items.clear();
        for (Object entry : QuizDraft.array(raw.get("items"), 1, QuizDraft.MAX_ITEMS)) {
            Map<?, ?> row = QuizDraft.object(entry, "concept", "explanation");
            Item item = new Item();
            item.concept = QuizDraft.checkedText(row.get("concept"));
            item.explanation = QuizDraft.checkedText(row.get("explanation"));
            result.items.add(item);
        }
        return result;
    }
    @Override public byte[] encode() {
        QuizDraft.require("English".equals(language) || "Filipino".equals(language));
        QuizDraft.require(items.size() >= 1 && items.size() <= QuizDraft.MAX_ITEMS);
        StringBuilder out = new StringBuilder("{\"schemaVersion\":1,\"kind\":\"reviewer\",\"language\":");
        QuizDraft.quote(out, language);
        out.append(",\"draft\":{\"title\":");
        QuizDraft.quote(out, QuizDraft.checkedText(title));
        out.append(",\"overview\":");
        QuizDraft.quote(out, QuizDraft.checkedText(overview));
        out.append(",\"items\":[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) out.append(',');
            Item item = items.get(i);
            QuizDraft.require(item != null);
            out.append("{\"concept\":");
            QuizDraft.quote(out, QuizDraft.checkedText(item.concept));
            out.append(",\"explanation\":");
            QuizDraft.quote(out, QuizDraft.checkedText(item.explanation));
            out.append('}');
        }
        byte[] result = out.append("]}}").toString().getBytes(StandardCharsets.UTF_8);
        QuizDraft.require(result.length <= QuizDraft.MAX_BYTES);
        return result;
    }
}
