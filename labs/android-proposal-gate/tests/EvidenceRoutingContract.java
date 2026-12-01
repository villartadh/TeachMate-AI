package org.teachmate.offline.gate;

import java.util.ArrayList;
import java.util.List;
import static org.teachmate.offline.gate.EvidenceGate.*;
import static org.teachmate.offline.gate.EvidenceGate.Operation.*;
import static org.teachmate.offline.gate.EvidenceRouting.*;
import static org.teachmate.offline.gate.EvidenceRouting.Route.*;

public final class EvidenceRoutingContract {
    private static int checks;
    private static void require(boolean value) {
        if (!value) throw new AssertionError("Routing contract failed at assertion " + checks);
        checks++;
    }
    private static Context context(Operation op, Evidence... rows) {
        return new Context(new Query("fact", op), List.of(rows));
    }
    private static Evidence value(String id, String value) {
        return Evidence.literal(id, "fact", value);
    }
    private static Evidence pair(String id, int a, int b) {
        return Evidence.operands(id, "fact", a, b);
    }
    private static String raw(String value, String id) {
        return "{\"answer\":\"" + value + "\",\"source_id\":\"" + id + "\"}";
    }
    private static void blocked(Context context, Route route, Reason reason) {
        Plan plan = prepare(context);
        require(plan.route() == route && plan.reason() == reason);
        for (String output : new String[]{null, raw("5", "A"), "{\"answer\":\"UNKNOWN\",\"source_id\":null}"}) {
            for (boolean complete : new boolean[]{true, false}) {
                try { plan.evaluateCandidate(output, complete); }
                catch (IllegalStateException expected) { checks++; continue; }
                throw new AssertionError("Blocked plan admitted candidate evaluation");
            }
        }
    }
    private static void grounded(Context context, String answer, String source) {
        Plan plan = prepare(context);
        require(plan.route() == GROUNDED_FOR_EVALUATION);
        Decision d = plan.evaluateCandidate(raw(answer, source), true);
        require(d.status() == Status.PRIVATE_PROPOSAL);
        require(d.proposal().answer().equals(answer) && d.proposal().sourceId().equals(source));
        require(d.proposal().reviewState().equals("UNREVIEWED"));
        require(plan.evaluateCandidate(raw(answer, "Z"), true).status() == Status.REJECT);
        require(plan.evaluateCandidate(raw(answer, source), false).status() == Status.REJECT);
        require(plan.evaluateCandidate(null, true).status() == Status.REJECT);
    }
    public static void main(String[] args) {
        blocked(context(LOOKUP), TEACHER_ADD_EVIDENCE, Reason.MISSING);
        blocked(context(LOOKUP, Evidence.literal("A", "other", "5")), TEACHER_ADD_EVIDENCE, Reason.MISSING);
        blocked(context(LOOKUP, value("A", "pula"), value("B", "asul")), TEACHER_RESOLVE_CONFLICT, Reason.CONFLICT);
        blocked(context(LOOKUP, value("B", "asul"), value("A", "pula")), TEACHER_RESOLVE_CONFLICT, Reason.CONFLICT);
        blocked(context(ADD, pair("A", 1, 4), pair("B", 2, 3)), TEACHER_RESOLVE_CONFLICT, Reason.CONFLICT);
        blocked(context(SUBTRACT, pair("A", 7, 2), pair("B", 8, 3)), TEACHER_RESOLVE_CONFLICT, Reason.CONFLICT);
        blocked(context(ADD, value("A", "5")), TEACHER_CORRECT_TYPE, Reason.WRONG_EVIDENCE_TYPE);
        blocked(context(LOOKUP, pair("A", 1, 4)), TEACHER_CORRECT_TYPE, Reason.WRONG_EVIDENCE_TYPE);
        blocked(context(LOOKUP, value("A", "5"), pair("B", 1, 4)), TEACHER_RESOLVE_CONFLICT, Reason.CONFLICT);
        grounded(context(LOOKUP, value("A", "pula")), "pula", "A");
        grounded(context(LOOKUP, value("A", "green"), value("B", "green")), "green", "B");
        grounded(context(ADD, pair("A", MAX_OPERAND, MAX_OPERAND)), "2000000", "A");
        grounded(context(SUBTRACT, pair("A", 0, MAX_OPERAND)), "-1000000", "A");
        // Teacher edits require a new snapshot; previous route cannot silently change.
        List<Evidence> rows = new ArrayList<>();
        rows.add(value("A", "5"));
        Plan original = prepare(new Context(new Query("fact", LOOKUP), rows));
        rows.add(value("B", "6"));
        Plan edited = prepare(new Context(new Query("fact", LOOKUP), rows));
        require(edited.route() == TEACHER_RESOLVE_CONFLICT);
        require(original.evaluateCandidate(raw("5", "A"), true).status() == Status.PRIVATE_PROPOSAL);
        require(original.evaluateCandidate(raw("6", "B"), true).status() == Status.REJECT);
        rows.clear();
        require(edited.route() == TEACHER_RESOLVE_CONFLICT);
        try { prepare(null); throw new AssertionError("Null context accepted"); }
        catch (IllegalArgumentException expected) { checks++; }
        System.out.println("PASS " + checks + " pre-inference routing assertions");
    }
}
