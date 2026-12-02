package org.teachmate.offline.gate;

import java.util.Objects;

/** Blocks inference for unresolved teacher-curated typed evidence. Not a parser,
 * answer generator, approval mechanism, or assessment of general model quality. */
public final class PreInferenceRouter {
    private static final String NO_ANSWER = "{\"answer\":\"UNKNOWN\",\"source_id\":null}";
    private PreInferenceRouter() {}

    public enum Route { GENERATE, MISSING, CONFLICT, WRONG_EVIDENCE_TYPE, BLOCKED }
    public record Output(String raw, boolean complete) {}
    public record Result(Route route, EvidenceGate.Decision decision) {}
    @FunctionalInterface public interface Attempt {
        Output generate() throws Exception;
    }

    public static Route classify(EvidenceGate.Context snapshot) {
        Objects.requireNonNull(snapshot);
        // Probe the unchanged validator with an explicit no-answer result.
        // It rejects a false abstention only when typed evidence supports an answer.
        EvidenceGate.Decision probe = EvidenceGate.check(snapshot, NO_ANSWER, true);
        if (probe.status() == EvidenceGate.Status.REJECT && probe.reason() == EvidenceGate.Reason.FALSE_ABSTENTION)
            return Route.GENERATE;
        if (probe.status() == EvidenceGate.Status.ABSTAIN) {
            return switch (probe.reason()) {
                case MISSING -> Route.MISSING;
                case CONFLICT -> Route.CONFLICT;
                case WRONG_EVIDENCE_TYPE -> Route.WRONG_EVIDENCE_TYPE;
                default -> Route.BLOCKED;
            };
        }
        return Route.BLOCKED;
    }

    /** A fresh caller-supplied attempt may run once, only for the same frozen context.
     * Errors or partial output never become a draft; no automatic retries or fallback. */
    public static Result evaluate(EvidenceGate.Context snapshot, Attempt attempt) throws Exception {
        Objects.requireNonNull(attempt);
        Route route = classify(snapshot);
        if (route != Route.GENERATE) return new Result(route, null);
        Output output = attempt.generate();
        if (output == null) return new Result(route, EvidenceGate.check(snapshot, null, false));
        return new Result(route, EvidenceGate.check(snapshot, output.raw(), output.complete()));
    }
}
