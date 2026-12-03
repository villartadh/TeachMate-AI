package org.teachmate.offline.gate;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Pattern;

/** Closed synthetic native-runner stdout adapter. No arbitrary prompts, APK integration, or logs. */
public final class NativeQuizBridge {
    private NativeQuizBridge() {}
    private static final Pattern ID = Pattern.compile("[a-z][a-z0-9_]{1,47}");
    private static final Pattern SHA = Pattern.compile("[0-9a-f]{64}");
    private static final String NUM = "(?:0|[1-9][0-9]{0,7})";
    private static final Pattern LINE = Pattern.compile(
        "RESULT synthetic_only=true case=([a-z][a-z0-9_]{1,47}) model_sha256=([0-9a-f]{64})"
        + " verify_ms="+NUM+" load_ms="+NUM+" first_token_ms="+NUM+" generation_ms="+NUM
        + " tokens=[1-9][0-9]{0,3} eog=true mem_available_before_kib="+NUM+" peak_rss_kib="+NUM
        + " output_hex=([0-9a-f]{2,8192})\\n?");
    private static final String SPACE = "[ \\t\\r\\n]*";
    // A deliberately narrow JSON dialect for compiled synthetic fixtures; no escaping or extra fields.
    private static final String STRING = "\"([^\"\\\\\\p{Cntrl}]{1,320})\"";
    private static final Pattern QUIZ = Pattern.compile("\\{"+SPACE
        +"\"answer\""+SPACE+":"+SPACE+STRING+SPACE+","+SPACE
        +"\"source_id\""+SPACE+":"+SPACE+STRING+SPACE+","+SPACE
        +"\"question\""+SPACE+":"+SPACE+STRING+SPACE+","+SPACE
        +"\"choices\""+SPACE+":"+SPACE+"\\["+SPACE+STRING+SPACE+","+SPACE+STRING+SPACE+","
        +SPACE+STRING+SPACE+","+SPACE+STRING+SPACE+"\\]"+SPACE+"\\}");

    public record NativeResult(int exitCode, String stdout) {}
    @FunctionalInterface public interface Runner {
        NativeResult runCompiledCase(String caseId) throws Exception;
    }

    public static GroundedQuiz.Outcome run(GroundedQuiz.Request snapshot, String caseId,
                                            String expectedModelSha, Runner runner) {
        if (caseId == null || !ID.matcher(caseId).matches() || expectedModelSha == null ||
                !SHA.matcher(expectedModelSha).matches() || runner == null)
            throw new IllegalArgumentException("Invalid compiled fixture or runner identity");
        // GroundedQuiz classifies the frozen evidence before the runner can be invoked.
        return GroundedQuiz.generate(snapshot, ignored -> decode(runner.runCompiledCase(caseId),
                caseId, expectedModelSha));
    }

    private static GroundedQuiz.ModelOutput decode(NativeResult raw, String caseId, String sha) throws Exception {
        if (raw == null || raw.exitCode() != 0 || raw.stdout() == null)
            throw new IllegalStateException("Native runner did not complete");
        if (raw.stdout().length() > 9000) return null;
        var line = LINE.matcher(raw.stdout());
        if (!line.matches() || !caseId.equals(line.group(1)) || !sha.equals(line.group(2))) return null;
        var hex = line.group(3);
        if ((hex.length() & 1) != 0) return null;
        final String json;
        try {
            json = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(HexFormat.of().parseHex(hex))).toString();
        } catch (java.nio.charset.CharacterCodingException e) {
            return null;
        }
        var quiz = QUIZ.matcher(json.strip());
        if (!quiz.matches()) return null;
        String answerEnvelope = "{\"answer\":\""+quiz.group(1)+"\",\"source_id\":\""+quiz.group(2)+"\"}";
        return new GroundedQuiz.ModelOutput(answerEnvelope, quiz.group(3),
                List.of(quiz.group(4),quiz.group(5),quiz.group(6),quiz.group(7)), true);
    }
}
