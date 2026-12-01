package org.teachmate.offline.gate;

import static org.teachmate.offline.gate.EvidenceGate.*;

/**
 * Pre-inference admission for an explicitly teacher-curated context.
 * No model, network, export or approval capability. A grounded route only
 * permits a future isolated candidate evaluation; it is not model acceptance.
 */
public final class EvidenceRouting {
    private static final String UNKNOWN = "{\"answer\":\"UNKNOWN\",\"source_id\":null}";
    private EvidenceRouting() {}

    public enum Route { GROUNDED_FOR_EVALUATION, TEACHER_ADD_EVIDENCE, TEACHER_RESOLVE_CONFLICT, TEACHER_CORRECT_TYPE }

    public static final class Plan {
        private final Context context;
        private final Route route;
        private final Reason reason;
        private Plan(Context context, Route route, Reason reason) {
            this.context = context;
            this.route = route;
            this.reason = reason;
        }
        public Route route() { return route; }
        public Reason reason() { return reason; }

        /** Blocked plans cannot evaluate a candidate, even if it supplies UNKNOWN. */
        public Decision evaluateCandidate(String raw, boolean complete) {
            if (route != Route.GROUNDED_FOR_EVALUATION)
                throw new IllegalStateException("Teacher must resolve evidence before candidate evaluation");
            return EvidenceGate.check(context, raw, complete);
        }
    }

    public static Plan prepare(Context context) {
        // Probe the exact existing verifier with its reserved abstention token.
        // The verifier alone determines missing/conflict/type/grounded status.
        Decision probe = EvidenceGate.check(context, UNKNOWN, true);
        if (probe.proposal() != null) throw new IllegalStateException("Unexpected proposal from abstention probe");
        if (probe.status() == Status.ABSTAIN) {
            switch (probe.reason()) {
                case MISSING: return new Plan(context, Route.TEACHER_ADD_EVIDENCE, Reason.MISSING);
                case CONFLICT: return new Plan(context, Route.TEACHER_RESOLVE_CONFLICT, Reason.CONFLICT);
                case WRONG_EVIDENCE_TYPE: return new Plan(context, Route.TEACHER_CORRECT_TYPE, Reason.WRONG_EVIDENCE_TYPE);
                default: break;
            }
        } else if (probe.status() == Status.REJECT && probe.reason() == Reason.FALSE_ABSTENTION) {
            return new Plan(context, Route.GROUNDED_FOR_EVALUATION, Reason.FALSE_ABSTENTION);
        }
        throw new IllegalStateException("Unexpected evidence preflight decision");
    }
}
