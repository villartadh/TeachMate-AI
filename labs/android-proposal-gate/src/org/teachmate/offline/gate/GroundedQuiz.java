package org.teachmate.offline.gate;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Engine-facing, private one-item quiz boundary. It does not load a runtime
 * or approve educational content. Only teacher-curated input is authoritative. */
public final class GroundedQuiz {
    private GroundedQuiz() {}

    public enum Language { ENGLISH, FILIPINO }
    public enum Status { PRIVATE_UNREVIEWED, UNRESOLVED_EVIDENCE, RUNTIME_FAILED, REJECTED_OUTPUT }
    public record Request(Language language, EvidenceGate.Context teacherEvidence) {
        public Request {
            if (language == null || teacherEvidence == null) throw new IllegalArgumentException("Invalid quiz request");
        }
    }

    /** Answer/citation is the strict EvidenceGate envelope. Question and four options
     * are model text, not source evidence or review. No caller-supplied answer index. */
    public record ModelOutput(String answerEnvelope, String question, List<String> choices, boolean complete) {}
    @FunctionalInterface public interface OfflineModel {
        ModelOutput generate(Request request) throws Exception;
    }

    public record Outcome(Status status, Item item, PreInferenceRouter.Route route) {}

    public static final class Item {
        public final Language language;
        public final String question, sourceId;
        public final List<String> choices;
        public final int correctIndex;
        private Item(Language language, String question, List<String> choices, int index, String sourceId) {
            this.language = language;
            this.question = question;
            this.choices = Collections.unmodifiableList(new ArrayList<>(choices));
            this.correctIndex = index;
            this.sourceId = sourceId;
        }
        public String reviewState() { return "UNREVIEWED"; }
    }

    public static Outcome generate(Request request, OfflineModel model) {
        if (request == null || model == null) throw new IllegalArgumentException("Missing quiz request or runtime");
        final var route = PreInferenceRouter.classify(request.teacherEvidence());
        if (route != PreInferenceRouter.Route.GENERATE)
            return new Outcome(Status.UNRESOLVED_EVIDENCE, null, route);
        if (Thread.currentThread().isInterrupted())
            return new Outcome(Status.RUNTIME_FAILED, null, route);
        final ModelOutput modelOutput;
        try {
            modelOutput = model.generate(request);
            if (Thread.currentThread().isInterrupted())
                return new Outcome(Status.RUNTIME_FAILED, null, route);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Outcome(Status.RUNTIME_FAILED, null, route);
        } catch (Exception e) {
            return new Outcome(Status.RUNTIME_FAILED, null, route);
        }
        if (modelOutput == null || !modelOutput.complete())
            return new Outcome(Status.REJECTED_OUTPUT, null, route);
        final var decision = EvidenceGate.check(request.teacherEvidence(), modelOutput.answerEnvelope(), true);
        if (decision.status() != EvidenceGate.Status.PRIVATE_PROPOSAL)
            return new Outcome(Status.REJECTED_OUTPUT, null, route);
        final String question = modelOutput.question();
        if (!safeText(question, 320) || !question.endsWith("?") ||
                modelOutput.choices() == null || modelOutput.choices().size() != 4)
            return new Outcome(Status.REJECTED_OUTPUT, null, route);
        final List<String> choices = new ArrayList<>(4);
        final Set<String> seen = new HashSet<>(4);
        final String answer = decision.proposal().answer();
        int correctIndex = -1;
        for (int index = 0; index < 4; index++) {
            String choice = modelOutput.choices().get(index);
            if (!safeText(choice, 120) || fold(choice).isEmpty() || !seen.add(fold(choice)))
                return new Outcome(Status.REJECTED_OUTPUT, null, route);
            if (answer.equals(choice)) correctIndex = index;
            choices.add(choice);
        }
        if (correctIndex < 0)
            return new Outcome(Status.REJECTED_OUTPUT, null, route);
        return new Outcome(Status.PRIVATE_UNREVIEWED, new Item(request.language(), question, choices,
                correctIndex, decision.proposal().sourceId()), route);
    }

    private static String fold(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
                .replaceAll("[\\p{Z}\\s]+", " ").trim();
    }
    private static boolean safeText(String value, int max) {
        if (value == null || value.isBlank() || value.length() > max || !value.equals(value.strip())
                || !Normalizer.isNormalized(value, Normalizer.Form.NFC)) return false;
        return value.codePoints().noneMatch(cp -> {
            int t = Character.getType(cp);
            return Character.isISOControl(cp) || t == Character.FORMAT || t == Character.SURROGATE
                    || t == Character.PRIVATE_USE || t == Character.UNASSIGNED
                    || t == Character.LINE_SEPARATOR || t == Character.PARAGRAPH_SEPARATOR;
        });
    }
}
