package org.teachmate.offline;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The desktop schema-1 worksheet recovery format; incomplete drafts are valid. */
public final class WorksheetDraft implements TeachingDraft {
    public String title = "", instructions = "", language = "English";
    public final List<Item> items = new ArrayList<>();
    public static final class Item {
        public String activity = "", answer = "";
    }
    public WorksheetDraft() { items.add(new Item()); }
    @Override public String kind() { return "worksheet"; }
    @Override public String getTitle() { return title; }
    @Override public void setTitle(String value) { title = value; }
    @Override public String getLanguage() { return language; }
    @Override public void setLanguage(String value) { language = value; }
    @Override public int itemCount() { return items.size(); }
    @Override public void addBlankItem() { items.add(new Item()); }
    @Override public void removeItem(int position) { items.remove(position); }
    @Override public String reviewProblem() { return WorksheetReview.problem(this); }
    @Override public String classroomText(boolean teacher) { return WorksheetReview.worksheetText(this, teacher); }

    public static WorksheetDraft decode(byte[] bytes) { return fromEnvelope(QuizDraft.parseEnvelope(bytes)); }
    static WorksheetDraft fromEnvelope(Map<?, ?> envelope) {
        QuizDraft.require("worksheet".equals(envelope.get("kind")));
        Map<?, ?> raw = QuizDraft.object(envelope.get("draft"), "title", "instructions", "items");
        WorksheetDraft result = new WorksheetDraft();
        result.language = QuizDraft.checkedText(envelope.get("language"));
        result.title = QuizDraft.checkedText(raw.get("title"));
        result.instructions = QuizDraft.checkedText(raw.get("instructions"));
        result.items.clear();
        for (Object entry : QuizDraft.array(raw.get("items"), 1, QuizDraft.MAX_ITEMS)) {
            Map<?, ?> row = QuizDraft.object(entry, "activity", "answer");
            Item item = new Item();
            item.activity = QuizDraft.checkedText(row.get("activity"));
            item.answer = QuizDraft.checkedText(row.get("answer"));
            result.items.add(item);
        }
        return result;
    }
    @Override public byte[] encode() {
        QuizDraft.require("English".equals(language) || "Filipino".equals(language));
        QuizDraft.require(items.size() >= 1 && items.size() <= QuizDraft.MAX_ITEMS);
        StringBuilder out = new StringBuilder("{\"schemaVersion\":1,\"kind\":\"worksheet\",\"language\":");
        QuizDraft.quote(out, language);
        out.append(",\"draft\":{\"title\":");
        QuizDraft.quote(out, QuizDraft.checkedText(title));
        out.append(",\"instructions\":");
        QuizDraft.quote(out, QuizDraft.checkedText(instructions));
        out.append(",\"items\":[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) out.append(',');
            Item item = items.get(i);
            QuizDraft.require(item != null);
            out.append("{\"activity\":");
            QuizDraft.quote(out, QuizDraft.checkedText(item.activity));
            out.append(",\"answer\":");
            QuizDraft.quote(out, QuizDraft.checkedText(item.answer));
            out.append('}');
        }
        byte[] result = out.append("]}}").toString().getBytes(StandardCharsets.UTF_8);
        QuizDraft.require(result.length <= QuizDraft.MAX_BYTES);
        return result;
    }
}
