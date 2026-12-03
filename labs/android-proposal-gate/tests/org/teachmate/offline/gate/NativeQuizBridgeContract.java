package org.teachmate.offline.gate;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public final class NativeQuizBridgeContract {
    private static final String SHA="1".repeat(64);
    private static final String ID="fresh_lantern";
    private static GroundedQuiz.Request request(GroundedQuiz.Language language, EvidenceGate.Evidence... rows) {
        return new GroundedQuiz.Request(language, new EvidenceGate.Context(
                new EvidenceGate.Query("color",EvidenceGate.Operation.LOOKUP), List.of(rows)));
    }
    private static EvidenceGate.Evidence row(String id,String value) {
        return EvidenceGate.Evidence.literal(id,"color",value);
    }
    private static String line(String json) {
        return "RESULT synthetic_only=true case="+ID+" model_sha256="+SHA
            +" verify_ms=2 load_ms=3 first_token_ms=4 generation_ms=5 tokens=90 eog=true"
            +" mem_available_before_kib=1000000 peak_rss_kib=500000 output_hex="
            +HexFormat.of().formatHex(json.getBytes(StandardCharsets.UTF_8))+"\n";
    }
    private static void check(boolean ok) { if (!ok) throw new AssertionError("native bridge contract"); }
    public static void main(String[] args) {
        String en="{\"answer\":\"amber\",\"source_id\":\"S1\",\"question\":\"What color was the lantern?\","
                +"\"choices\":[\"gray\",\"amber\",\"pink\",\"green\"]}";
        String fil="{\"answer\":\"luntian\",\"source_id\":\"S1\",\"question\":\"Anong kulay ng parol?\","
                +"\"choices\":[\"luntian\",\"dilaw\",\"ube\",\"bughaw\"]}";
        var english=request(GroundedQuiz.Language.ENGLISH,row("S1","amber"));
        var filipino=request(GroundedQuiz.Language.FILIPINO,row("S1","luntian"));
        var calls=new AtomicInteger();
        check(NativeQuizBridge.run(english,ID,SHA,id -> {
            check(ID.equals(id)); calls.incrementAndGet(); return new NativeQuizBridge.NativeResult(0,line(en));
        }).item().correctIndex==1);
        check(NativeQuizBridge.run(filipino,ID,SHA,id -> {
            calls.incrementAndGet(); return new NativeQuizBridge.NativeResult(0,line(fil));
        }).item().reviewState().equals("UNREVIEWED"));
        for (var input : List.of(request(GroundedQuiz.Language.ENGLISH),
                request(GroundedQuiz.Language.FILIPINO,row("S1","luntian"),row("S2","dilaw")))) {
            check(NativeQuizBridge.run(input,ID,SHA,id -> {
                calls.incrementAndGet(); throw new AssertionError("native runner must not be invoked");
            }).status()==GroundedQuiz.Status.UNRESOLVED_EVIDENCE);
        }
        check(calls.get()==2);
        for (var bad : List.of(line(en).replace("eog=true","eog=false"),
                line(en).replace(ID,"other_fixture"),line(en).replace(SHA,"2".repeat(64)),
                line(en).replaceFirst("output_hex=.*","output_hex=ff"),
                line(en)+line(en),line(en.replace("amber","peach")),
                line(en.replace("\"question\":","\"answer\":\"amber\",\"question\":")),
                "x".repeat(9001))) {
            var result=NativeQuizBridge.run(english,ID,SHA,id -> new NativeQuizBridge.NativeResult(0,bad));
            check(result.item()==null && result.status()==GroundedQuiz.Status.REJECTED_OUTPUT);
        }
        check(NativeQuizBridge.run(english,ID,SHA,id -> new NativeQuizBridge.NativeResult(1,line(en)))
                .status()==GroundedQuiz.Status.RUNTIME_FAILED);
        System.out.println("PASS native stdout bridge: 2 fresh private bilingual fixtures; guarded no-call and rejection");
    }
}
