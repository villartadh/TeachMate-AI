package org.teachmate.offline;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Bounded, offline schema-1 assessment interchange. No review authorization is serialized. */
public final class QuizDraft implements TeachingDraft {
    public static final int MAX_BYTES = 8 * 1024 * 1024, MAX_TEXT = 4000, MAX_ITEMS = 50;
    public String title = "", language = "English";
    public final List<Item> items = new ArrayList<>();

    public static final class Item {
        public String question = "";
        public final String[] choices = {"", "", "", ""};
        public int answer = -1;
    }

    public QuizDraft() { items.add(new Item()); }

    public static byte[] readBounded(InputStream source) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int n; (n = source.read(buffer)) != -1;) {
            if (n > MAX_BYTES - out.size()) throw new IOException("Draft exceeds 8 MiB");
            out.write(buffer, 0, n);
        }
        return out.toByteArray();
    }

    @Override public String kind() { return "assessment"; }
    @Override public String getTitle() { return title; }
    @Override public void setTitle(String value) { title = value; }
    @Override public String getLanguage() { return language; }
    @Override public void setLanguage(String value) { language = value; }
    @Override public int itemCount() { return items.size(); }
    @Override public void addBlankItem() { items.add(new Item()); }
    @Override public void removeItem(int position) { items.remove(position); }
    @Override public String reviewProblem() { return QuizReview.problem(this); }
    @Override public String classroomText(boolean teacher) { return QuizReview.assessmentText(this, teacher); }

    public static QuizDraft decode(byte[] bytes) { return fromEnvelope(parseEnvelope(bytes)); }
    static Map<?, ?> parseEnvelope(byte[] bytes) {
        Map<?, ?> envelope = object(parseJson(bytes), "schemaVersion", "kind", "language", "draft");
        require(number(envelope.get("schemaVersion")) == 1);
        String language = checkedText(envelope.get("language"));
        require("English".equals(language) || "Filipino".equals(language));
        return envelope;
    }
    static Object parseJson(byte[] bytes) {
        require(bytes != null && bytes.length <= MAX_BYTES);
        final String input;
        try {
            input = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) { throw invalid(); }
        return new Parser(input).parse();
    }
    static QuizDraft fromEnvelope(Map<?, ?> envelope) {
        require("assessment".equals(envelope.get("kind")));
        String language = checkedText(envelope.get("language"));
        Map<?, ?> draft = object(envelope.get("draft"), "title", "items");
        QuizDraft result = new QuizDraft();
        result.title = checkedText(draft.get("title"));
        result.language = language;
        result.items.clear();
        for (Object item : array(draft.get("items"), 1, MAX_ITEMS)) {
            Map<?, ?> record = object(item, "question", "choices", "answer");
            Item q = new Item();
            q.question = checkedText(record.get("question"));
            List<?> options = array(record.get("choices"), 4, 4);
            for (int i = 0; i < 4; i++) q.choices[i] = checkedText(options.get(i));
            double answer = number(record.get("answer"));
            require(answer >= -1 && answer <= 3 && answer == Math.rint(answer));
            q.answer = (int) answer;
            result.items.add(q);
        }
        return result;
    }

    public byte[] encode() {
        require("English".equals(language) || "Filipino".equals(language));
        require(items.size() >= 1 && items.size() <= MAX_ITEMS);
        StringBuilder out = new StringBuilder("{\"schemaVersion\":1,\"kind\":\"assessment\",\"language\":");
        quote(out, language);
        out.append(",\"draft\":{\"title\":");
        quote(out, checkedText(title));
        out.append(",\"items\":[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) out.append(',');
            Item q = items.get(i);
            require(q != null && q.answer >= -1 && q.answer <= 3);
            out.append("{\"question\":");
            quote(out, checkedText(q.question));
            out.append(",\"choices\":[");
            for (int j = 0; j < 4; j++) {
                if (j > 0) out.append(',');
                quote(out, checkedText(q.choices[j]));
            }
            out.append("],\"answer\":").append(q.answer).append('}');
        }
        byte[] result = out.append("]}}").toString().getBytes(StandardCharsets.UTF_8);
        require(result.length <= MAX_BYTES);
        return result;
    }

    private static IllegalArgumentException invalid() { return new IllegalArgumentException("Invalid assessment draft"); }
    static void require(boolean ok) { if (!ok) throw invalid(); }
    static Map<?, ?> object(Object raw, String... keys) {
        require(raw instanceof Map);
        Map<?, ?> value = (Map<?, ?>) raw;
        require(value.size() == keys.length);
        for (String key : keys) require(value.containsKey(key));
        return value;
    }
    static List<?> array(Object raw, int min, int max) {
        require(raw instanceof List);
        List<?> value = (List<?>) raw;
        require(value.size() >= min && value.size() <= max);
        return value;
    }
    static double number(Object raw) {
        require(raw instanceof Double);
        double value = (Double) raw;
        require(!Double.isNaN(value) && !Double.isInfinite(value));
        return value;
    }
    static String checkedText(Object raw) { return checkedText(raw, MAX_TEXT); }
    static String checkedText(Object raw, int maximum) {
        require(raw instanceof String);
        String value = (String) raw;
        require(value.length() <= maximum);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isHighSurrogate(c)) require(++i < value.length() && Character.isLowSurrogate(value.charAt(i)));
            else require(!Character.isLowSurrogate(c));
        }
        return value;
    }
    static void quote(StringBuilder out, String value) {
        out.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '"' || c == '\\') out.append('\\').append(c);
            else if (c < 32) {
                out.append("\\u00");
                out.append("0123456789abcdef".charAt(c >>> 4)).append("0123456789abcdef".charAt(c & 15));
            } else out.append(c);
        }
        out.append('"');
    }

    // Only the JSON subset needed by this schema: objects, arrays, text and numbers.
    // Reject duplicate keys, invalid Unicode, excessive nesting and oversized collections.
    private static final class Parser {
        private static final Pattern NUMBER = Pattern.compile("-?(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?");
        private final String input;
        private int pos;
        Parser(String input) { this.input = input; }
        Object parse() {
            Object value = value(0);
            space();
            require(pos == input.length());
            return value;
        }
        private void space() {
            while (pos < input.length() && " \t\r\n".indexOf(input.charAt(pos)) >= 0) pos++;
        }
        private boolean take(char c) {
            space();
            if (pos < input.length() && input.charAt(pos) == c) { pos++; return true; }
            return false;
        }
        private Object value(int depth) {
            space();
            require(depth <= 6 && pos < input.length());
            char c = input.charAt(pos);
            if (c == '"') return string();
            if (take('{')) {
                Map<String, Object> map = new LinkedHashMap<>();
                if (!take('}')) {
                    do {
                        require(map.size() < 12);
                        space();
                        String key = string();
                        require(!map.containsKey(key) && take(':'));
                        map.put(key, value(depth + 1));
                    } while (take(','));
                    require(take('}'));
                }
                return map;
            }
            if (take('[')) {
                List<Object> list = new ArrayList<>();
                if (!take(']')) {
                    do {
                        require(list.size() < MAX_ITEMS);
                        list.add(value(depth + 1));
                    } while (take(','));
                    require(take(']'));
                }
                return list;
            }
            int start = pos;
            while (pos < input.length() && "-+0123456789.eE".indexOf(input.charAt(pos)) >= 0) {
                pos++;
                require(pos - start <= 128);
            }
            String token = input.substring(start, pos);
            require(NUMBER.matcher(token).matches());
            try { return Double.parseDouble(token); }
            catch (NumberFormatException e) { throw invalid(); }
        }
        private String string() {
            require(pos < input.length() && input.charAt(pos++) == '"');
            StringBuilder out = new StringBuilder();
            while (pos < input.length()) {
                char c = input.charAt(pos++);
                if (c == '"') return checkedText(out.toString(), LessonDraft.SECTION_MAX);
                require(c >= 32);
                if (c == '\\') {
                    require(pos < input.length());
                    switch (input.charAt(pos++)) {
                        case '"': c = '"'; break;
                        case '\\': c = '\\'; break;
                        case '/': c = '/'; break;
                        case 'b': c = '\b'; break;
                        case 'f': c = '\f'; break;
                        case 'n': c = '\n'; break;
                        case 'r': c = '\r'; break;
                        case 't': c = '\t'; break;
                        case 'u':
                            int code = 0;
                            for (int i = 0; i < 4; i++) {
                                require(pos < input.length());
                                int digit = "0123456789abcdefABCDEF".indexOf(input.charAt(pos++));
                                require(digit >= 0);
                                code = code * 16 + (digit >= 16 ? digit - 6 : digit);
                            }
                            c = (char) code;
                            break;
                        default: throw invalid();
                    }
                }
                out.append(c);
                require(out.length() <= LessonDraft.SECTION_MAX);
            }
            throw invalid();
        }
    }
}
