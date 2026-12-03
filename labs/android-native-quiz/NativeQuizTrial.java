package org.teachmate.offline.gate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicBoolean;

public final class NativeQuizTrial {
    private static final String PIN="d2387ca2dbfee2ffabce7120d3770dadca0b293052bc2f0e138fdc940d9bc7b5";

    private static long metric(String s, String key) {
        var token=java.util.regex.Pattern.compile(" "+key+"=([0-9]{1,8}) ").matcher(s);
        if(!token.find()) throw new IllegalArgumentException("Missing bounded metric");
        return Long.parseLong(token.group(1));
    }
    public static void main(String[] args) throws Exception {
        if(args.length!=2) throw new IllegalArgumentException("Expected fixtures and evidence directory");
        var rows=Files.readAllLines(Path.of(args[0]));
        if(rows.size()!=8) throw new IllegalArgumentException("Wrong corpus size");
        var evidence=Path.of(args[1]);
        int admitted=0, blocked=0, attempted=0;
        for(String line:rows) {
            var f=line.split("\t",-1);
            if(f.length!=8 || !f[0].matches("quiz_(en|fil)_[a-z]+") ||
                    !f[0].startsWith("quiz_"+f[1]+"_"))
                throw new IllegalArgumentException("Malformed frozen fixture");
            var sources=new ArrayList<EvidenceGate.Evidence>();
            if(!f[4].isEmpty()) sources.add(EvidenceGate.Evidence.literal("A","fact",f[4]));
            if(!f[6].isEmpty()) sources.add(EvidenceGate.Evidence.literal("B","fact",f[6]));
            var snapshot=new GroundedQuiz.Request(f[1].equals("en") ?
                    GroundedQuiz.Language.ENGLISH : GroundedQuiz.Language.FILIPINO,
                    new EvidenceGate.Context(new EvidenceGate.Query("fact",EvidenceGate.Operation.LOOKUP), sources));
            var calls=new AtomicInteger();
            var budgetPass=new AtomicBoolean();
            var outcome=NativeQuizBridge.run(snapshot,f[0],PIN,id->{
                calls.incrementAndGet();
                if(!f[7].equals("generate")) throw new AssertionError("Blocked fixture attempted native invocation");
                Path output=evidence.resolve(id+".txt");
                var process=new ProcessBuilder("bash","labs/android-native-quiz/run-case.sh",evidence.toString(),id)
                        .redirectOutput(output.toFile()).redirectError(evidence.resolve(id+"-guard.txt").toFile()).start();
                try {
                    if(!process.waitFor(225,TimeUnit.SECONDS)) throw new IllegalStateException("Bounded runner timed out");
                    if(process.exitValue()!=0 || Files.size(output)>9000)
                        throw new IllegalStateException("Native runner failed or output exceeded bound");
                    String raw=Files.readString(output).replace("\r\n","\n");
                    budgetPass.set(metric(raw,"generation_ms")<=60000 && metric(raw,"first_token_ms")<=20000 &&
                            metric(raw,"peak_rss_kib")<=1835008 && metric(raw,"mem_available_before_kib")>=2097152);
                    return new NativeQuizBridge.NativeResult(process.exitValue(),raw);
                } finally {
                    if(process.isAlive()) process.destroyForcibly();
                }
            });
            attempted+=calls.get();
            if(f[7].equals("block") && calls.get()==0 &&
                    outcome.status()==GroundedQuiz.Status.UNRESOLVED_EVIDENCE) blocked++;
            if(f[7].equals("generate") && calls.get()==1 && budgetPass.get() &&
                    outcome.status()==GroundedQuiz.Status.PRIVATE_UNREVIEWED &&
                    outcome.item().choices.get(outcome.item().correctIndex).equals(f[4]) &&
                    !outcome.item().question.toLowerCase(Locale.ROOT).contains(f[4].toLowerCase(Locale.ROOT)) &&
                    outcome.item().reviewState().equals("UNREVIEWED")) admitted++;
            System.out.println("CASE "+f[0]+" candidate="+outcome.status()+" native_calls="+calls.get()
                    +" budget="+(calls.get()==0?"not_applicable":(budgetPass.get()?"PASS":"FAIL")));
        }
        System.out.printf("summary admitted=%d blocked_without_inference=%d native_calls=%d environment=android-api35-x86_64-emulator%n",
                admitted,blocked,attempted);
        if(admitted!=4 || blocked!=4 || attempted!=4)
            throw new AssertionError("Fresh one-item quiz proof did not pass the frozen 4/4 + 4/4 gate");
    }
}
