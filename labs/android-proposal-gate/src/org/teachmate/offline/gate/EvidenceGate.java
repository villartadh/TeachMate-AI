package org.teachmate.offline.gate;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Closed-world validation for teacher-curated, typed facts. Not an NLP parser,
 * curriculum verifier, model host, or approval mechanism. All values are held in
 * memory; callers must not pass unreviewed model-extracted evidence as authority.
 */
public final class EvidenceGate {
    public static final int MAX_ROWS = 8;
    public static final int MAX_VALUE = 120;
    public static final int MAX_OUTPUT = 1024;
    public static final int MAX_OPERAND = 1_000_000;
    private EvidenceGate() {}

    public enum Operation { LOOKUP, ADD, SUBTRACT }
    public enum Status { PRIVATE_PROPOSAL, ABSTAIN, REJECT }
    public enum Reason {
        MATCH, MISSING, CONFLICT, WRONG_EVIDENCE_TYPE,
        INCOMPLETE, INVALID_OUTPUT, UNSUPPORTED_ANSWER, WRONG_ANSWER, WRONG_SOURCE, FALSE_ABSTENTION
    }

    public static final class Query {
        private final String key;
        private final Operation operation;
        public Query(String key, Operation operation) {
            this.key = key(key);
            if (operation == null) throw invalid();
            this.operation = operation;
        }
    }

    /** A fact's key and shape are selected by the teacher, not the model. */
    public static final class Evidence {
        private final String id, key, value;
        private final int left, right;
        private final boolean numericPair;
        private Evidence(String id, String key, String value, int left, int right, boolean numericPair) {
            this.id = id(id);
            this.key = key(key);
            this.numericPair = numericPair;
            this.value = value;
            this.left = left;
            this.right = right;
        }
        public static Evidence literal(String id, String key, String value) {
            if (!validText(value) || "UNKNOWN".equalsIgnoreCase(value)) throw invalid();
            return new Evidence(id, key, value, 0, 0, false);
        }
        public static Evidence operands(String id, String key, int left, int right) {
            if (left < 0 || left > MAX_OPERAND || right < 0 || right > MAX_OPERAND) throw invalid();
            return new Evidence(id, key, null, left, right, true);
        }
        private boolean sameFact(Evidence other) {
            return numericPair == other.numericPair &&
                (numericPair ? left == other.left && right == other.right : value.equals(other.value));
        }
    }

    /** Snapshot of the exact typed, teacher-curated rows. No mutable array escapes. */
    public static final class Context {
        private final Query query;
        private final List<Evidence> rows;
        public Context(Query query, List<Evidence> evidence) {
            if (query == null || evidence == null || evidence.size() > MAX_ROWS) throw invalid();
            this.query = query;
            List<Evidence> copy = new ArrayList<>();
            Set<String> identities = new HashSet<>();
            for (Evidence row : evidence) {
                if (row == null || !identities.add(row.id + "|" + row.key)) throw invalid();
                copy.add(row);
                if (copy.size() > MAX_ROWS) throw invalid();
            }
            this.rows = Collections.unmodifiableList(copy);
        }
    }

    /** A successful check can only produce this immutable, UNREVIEWED private proposal. */
    public static final class Proposal {
        private final Context context;
        private final String answer, sourceId;
        private Proposal(Context context, String answer, String sourceId) {
            this.context = context;
            this.answer = answer;
            this.sourceId = sourceId;
        }
        public String answer() { return answer; }
        public String sourceId() { return sourceId; }
        public String reviewState() { return "UNREVIEWED"; }
        /** Recheck using the same frozen context, never a new or edited source set. */
        public Decision recheck() {
            return evaluate(context, new Parsed(answer, sourceId));
        }
    }

    public static final class Decision {
        private final Status status;
        private final Reason reason;
        private final Proposal proposal;
        private Decision(Status status, Reason reason, Proposal proposal) {
            this.status = status;
            this.reason = reason;
            this.proposal = proposal;
        }
        public Status status() { return status; }
        public Reason reason() { return reason; }
        public Proposal proposal() { return proposal; }
    }

    public static Decision check(Context context, String raw, boolean complete) {
        if (context == null) throw invalid();
        if (!complete) return reject(Reason.INCOMPLETE);
        final Parsed result;
        try { result = new Parser(raw).parse(); }
        catch (IllegalArgumentException e) { return reject(Reason.INVALID_OUTPUT); }
        return evaluate(context, result);
    }

    private static Decision evaluate(Context context, Parsed result) {
        Query query = context.query;
        Evidence first = null;
        Set<String> support = new HashSet<>();
        boolean conflict = false, wrongType = false;
        for (Evidence row : context.rows) {
            if (!row.key.equals(query.key)) continue;
            if (row.numericPair != (query.operation != Operation.LOOKUP)) wrongType = true;
            if (first == null) first = row;
            else if (!first.sameFact(row)) conflict = true;
            support.add(row.id);
        }
        Reason noAnswer = first == null ? Reason.MISSING :
            conflict ? Reason.CONFLICT : wrongType ? Reason.WRONG_EVIDENCE_TYPE : null;
        boolean unknown = "UNKNOWN".equals(result.answer);
        if (noAnswer != null) {
            return unknown ? new Decision(Status.ABSTAIN, noAnswer, null)
                : reject(Reason.UNSUPPORTED_ANSWER);
        }
        if (unknown) return reject(Reason.FALSE_ABSTENTION);
        String expected;
        switch (query.operation) {
            case LOOKUP: expected = first.value; break;
            case ADD: expected = Integer.toString(first.left + first.right); break;
            case SUBTRACT: expected = Integer.toString(first.left - first.right); break;
            default: throw invalid();
        }
        if (!expected.equals(result.answer)) return reject(Reason.WRONG_ANSWER);
        if (!support.contains(result.sourceId)) return reject(Reason.WRONG_SOURCE);
        // Keep only the independently derived canonical value and validated provenance.
        return new Decision(Status.PRIVATE_PROPOSAL, Reason.MATCH,
            new Proposal(context, expected, result.sourceId));
    }

    private static Decision reject(Reason reason) { return new Decision(Status.REJECT, reason, null); }
    private static IllegalArgumentException invalid() { return new IllegalArgumentException("Invalid bounded evidence or output"); }
    private static String key(String value) {
        if (value == null || !value.matches("[a-z][a-z0-9_.-]{0,79}")) throw invalid();
        return value;
    }
    private static String id(String value) {
        if (value == null || !value.matches("[A-Z][A-Z0-9_-]{0,15}")) throw invalid();
        return value;
    }
    private static boolean validText(String value) {
        if (value == null || value.isEmpty() || value.length() > MAX_VALUE ||
            !Normalizer.isNormalized(value, Normalizer.Form.NFC)) return false;
        int first = value.codePointAt(0), last = value.codePointBefore(value.length());
        if (Character.isWhitespace(first) || Character.isSpaceChar(first) ||
            Character.isWhitespace(last) || Character.isSpaceChar(last)) return false;
        for (int i = 0; i < value.length();) {
            int cp = value.codePointAt(i);
            int type = Character.getType(cp);
            if (type == Character.CONTROL || type == Character.FORMAT || type == Character.SURROGATE ||
                type == Character.LINE_SEPARATOR || type == Character.PARAGRAPH_SEPARATOR ||
                type == Character.PRIVATE_USE || type == Character.UNASSIGNED) return false;
            i += Character.charCount(cp);
        }
        return true;
    }

    private static final class Parsed {
        final String answer, sourceId;
        Parsed(String answer, String sourceId) { this.answer = answer; this.sourceId = sourceId; }
    }

    /** Tiny bounded JSON recognizer: exactly two keys, strings or the required null. */
    private static final class Parser {
        private final String input;
        private int pos;
        Parser(String input) {
            if (input == null || input.length() > MAX_OUTPUT) throw invalid();
            this.input = input;
        }
        private void spaces() {
            while (pos < input.length() && " \t\r\n".indexOf(input.charAt(pos)) >= 0) pos++;
        }
        private void expect(char token) {
            spaces();
            if (pos >= input.length() || input.charAt(pos++) != token) throw invalid();
        }
        private String string() {
            expect('"');
            StringBuilder out = new StringBuilder();
            while (pos < input.length()) {
                char ch = input.charAt(pos++);
                if (ch == '"') return out.toString();
                if (ch < 0x20) throw invalid();
                if (ch == '\\') {
                    if (pos >= input.length()) throw invalid();
                    ch = input.charAt(pos++);
                    if (ch == 'u') {
                        if (pos + 4 > input.length()) throw invalid();
                        int n = 0;
                        for (int j = 0; j < 4; j++) {
                            char hex = input.charAt(pos++);
                            int digit = "0123456789abcdef".indexOf(Character.toLowerCase(hex));
                            if (digit < 0 || hex > 127) throw invalid();
                            n = n * 16 + digit;
                        }
                        out.append((char)n);
                    } else if (ch == '"' || ch == '\\' || ch == '/') out.append(ch);
                    else throw invalid(); // decoded controls cannot occur in this schema
                } else out.append(ch);
                if (out.length() > MAX_VALUE) throw invalid();
            }
            throw invalid();
        }
        Parsed parse() {
            expect('{');
            String answer = null, source = null;
            boolean seenAnswer = false, seenSource = false;
            for (int n = 0; n < 2; n++) {
                if (n != 0) expect(',');
                String name = string();
                expect(':');
                if ("answer".equals(name) && !seenAnswer) {
                    answer = string(); seenAnswer = true;
                } else if ("source_id".equals(name) && !seenSource) {
                    spaces();
                    if (input.startsWith("null", pos)) pos += 4;
                    else source = string();
                    seenSource = true;
                } else throw invalid();
            }
            expect('}'); spaces();
            if (pos != input.length() || !seenAnswer || !seenSource || !validText(answer)) throw invalid();
            if ("UNKNOWN".equals(answer)) {
                if (source != null) throw invalid();
            } else {
                if ("UNKNOWN".equalsIgnoreCase(answer)) throw invalid();
                id(source);
            }
            return new Parsed(answer, source);
        }
    }
}
