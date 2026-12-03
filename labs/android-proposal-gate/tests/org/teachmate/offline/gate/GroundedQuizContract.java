package org.teachmate.offline.gate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public final class GroundedQuizContract {
    private static int checks;
    static void expect(boolean p) { checks++; if (!p) throw new AssertionError("contract " + checks); }
    static GroundedQuiz.Request request(GroundedQuiz.Language lang, EvidenceGate.Evidence... evidence) {
        return new GroundedQuiz.Request(lang, new EvidenceGate.Context(
                new EvidenceGate.Query("sample.fact", EvidenceGate.Operation.LOOKUP), List.of(evidence)));
    }
    static EvidenceGate.Evidence fact(String id, String value) {
        return EvidenceGate.Evidence.literal(id, "sample.fact", value);
    }
    static GroundedQuiz.ModelOutput out(String faith, String id, String question, List<String> choices, boolean complete) {
        return new GroundedQuiz.ModelOutput("{\"answer\":\"" + faith + "\",\"source_id\":\"" + id + "\"}", question, choices, complete);
    }
    public static void main(String[] args) {
        var en = request(GroundedQuiz.Language.ENGLISH, fact("SC", "onyx"));
        var fil = request(GroundedQuiz.Language.FILIPINO, fact("TALA", "dalandan"));
        var english = out("onyx", "SC", "Which stone is in the museum case?", List.of("jade", "onyx", "opal", "quartz"), true);
        var options = new ArrayList<>(List.of("ubas", "bayabas", "dalandan", "mangga"));
        var filipino = out("dalandan", "TALA", "Anong prutas ang nasa bilao?", options, true);
        var n = new AtomicInteger();
        var e = GroundedQuiz.generate(en, r -> { expect(r == en); n.incrementAndGet(); return english; });
        expect(e.status() == GroundedQuiz.Status.PRIVATE_UNREVIEWED && e.item().correctIndex == 1);
        expect(e.item().sourceId.equals("SC") && e.item().reviewState().equals("UNREVIEWED") && n.get() == 1);
        var f = GroundedQuiz.generate(fil, r -> filipino);
        expect(f.status() == GroundedQuiz.Status.PRIVATE_UNREVIEWED && f.item().correctIndex == 2);
        expect(f.item().language == GroundedQuiz.Language.FILIPINO && f.item().question.equals(filipino.question()));
        options.set(2, "papaya");
        expect(f.item().choices.get(2).equals("dalandan"));
        for (var blocked : List.of(request(GroundedQuiz.Language.ENGLISH),
                request(GroundedQuiz.Language.FILIPINO, fact("TALA", "dalandan"), fact("IBA", "papaya")),
                request(GroundedQuiz.Language.ENGLISH, EvidenceGate.Evidence.operands("M", "sample.fact", 2, 5)))) {
            var result = GroundedQuiz.generate(blocked, r -> { n.incrementAndGet(); return english; });
            expect(result.status() == GroundedQuiz.Status.UNRESOLVED_EVIDENCE && result.item() == null);
        }
        expect(n.get() == 1);
        var bogus = Arrays.asList(null,
                out("onyx", "WRONG", english.question(), english.choices(), true),
                out("jade", "SC", english.question(), english.choices(), true),
                out("onyx", "SC", "", english.choices(), true),
                out("onyx", "SC", "Unfinished item", english.choices(), true),
                out("onyx", "SC", "Which\u200B stone?", english.choices(), true),
                out("onyx", "SC", english.question(), List.of("onyx", "ONYX", "opal", "quartz"), true),
                out("onyx", "SC", english.question(), List.of("jade", "jade\u00a0", "opal", "onyx"), true),
                out("onyx", "SC", english.question(), List.of("jade", "opal", "quartz", "ruby"), true),
                out("onyx", "SC", english.question(), List.of("onyx", "opal"), true),
                out("onyx", "SC", english.question(), List.of("onyx", "opal", "\u00a0", "jade"), true),
                out("onyx", "SC", english.question(), english.choices(), false));
        for (var result : bogus) {
            var bad = GroundedQuiz.generate(en, r -> result);
            expect(bad.status() == GroundedQuiz.Status.REJECTED_OUTPUT && bad.item() == null);
        }
        expect(GroundedQuiz.generate(en, r -> { throw new java.io.IOException("private error"); }).status()
                == GroundedQuiz.Status.RUNTIME_FAILED);
        expect(GroundedQuiz.generate(en, r -> { throw new InterruptedException(); }).status()
                == GroundedQuiz.Status.RUNTIME_FAILED);
        expect(Thread.interrupted());
        System.out.println(checks + " guarded-quiz checks passed (synthetic engine replies; no model inference)");
    }
}
