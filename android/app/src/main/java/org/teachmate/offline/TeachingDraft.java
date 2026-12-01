package org.teachmate.offline;

import java.util.Map;

/** The shared native toolkit recovery and review contract. */
public interface TeachingDraft {
    String kind();
    String getTitle();
    void setTitle(String title);
    String getLanguage();
    void setLanguage(String language);
    int itemCount();
    default int minItems() { return 1; }
    default int maxItems() { return QuizDraft.MAX_ITEMS; }
    void addBlankItem();
    void removeItem(int position);
    byte[] encode();
    String reviewProblem();
    String classroomText(boolean teacher);

    static TeachingDraft decode(byte[] bytes) {
        Map<?, ?> envelope = QuizDraft.parseEnvelope(bytes);
        Object kind = envelope.get("kind");
        if ("assessment".equals(kind)) return QuizDraft.fromEnvelope(envelope);
        if ("worksheet".equals(kind)) return WorksheetDraft.fromEnvelope(envelope);
        if ("reviewer".equals(kind)) return ReviewerDraft.fromEnvelope(envelope);
        if ("rubric".equals(kind)) return RubricDraft.fromEnvelope(envelope);
        if ("lesson".equals(kind)) return LessonDraft.fromEnvelope(envelope);
        throw new IllegalArgumentException("Unsupported teaching draft");
    }
}
