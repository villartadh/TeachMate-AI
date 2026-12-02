package org.teachmate.offline.gate;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import static org.teachmate.offline.gate.EvidenceGate.*;
import static org.teachmate.offline.gate.PreInferenceRouter.*;

public final class PreInferenceContract {
    private static int checks;
    private static void require(boolean ok) {
        if (!ok) throw new AssertionError("pre-inference case " + checks);
        checks++;
    }
    private static Context ctx(String key, Operation op, Evidence... rows) {
        return new Context(new Query(key,op),List.of(rows));
    }
    private static void blocked(Context c, Route route) throws Exception {
        var result=evaluate(c,()->{throw new AssertionError("model called for blocked case");});
        require(result.route()==route&&result.decision()==null);
    }
    private static Output reply(String answer,String source) {
        return new Output("{\"answer\":\""+answer+"\",\"source_id\":\""+source+"\"}",true);
    }
    public static void main(String[] args)throws Exception {
        blocked(ctx("library.books",Operation.LOOKUP,Evidence.literal("A","library.books","47"),Evidence.literal("B","library.books","53")),Route.CONFLICT);
        blocked(ctx("punla.kabuuan",Operation.ADD,Evidence.operands("A","punla.kabuuan",13,9),Evidence.operands("B","punla.kabuuan",14,9)),Route.CONFLICT);
        blocked(ctx("tubig.yunit",Operation.LOOKUP,Evidence.literal("A","tubig.yunit","litro"),Evidence.literal("B","tubig.yunit","galon")),Route.CONFLICT);
        blocked(ctx("corn.total",Operation.ADD,Evidence.operands("A","corn.total",14,8),Evidence.operands("B","corn.total",12,10)),Route.CONFLICT);
        blocked(ctx("seedlings.left",Operation.SUBTRACT,Evidence.operands("A","seedlings.grown",29,6)),Route.MISSING);
        blocked(ctx("ahas.tirahan",Operation.LOOKUP),Route.MISSING);
        blocked(ctx("gatas.total",Operation.ADD,Evidence.literal("A","gatas.total","18")),Route.WRONG_EVIDENCE_TYPE);
        blocked(ctx("puno.uri",Operation.LOOKUP,Evidence.operands("A","puno.uri",5,2)),Route.WRONG_EVIDENCE_TYPE);
        blocked(ctx("kelas.bilang",Operation.ADD,Evidence.literal("A","kelas.bilang","13"),Evidence.operands("B","kelas.bilang",6,7)),Route.CONFLICT);

        var mutable = new ArrayList<>(List.of(Evidence.literal("A","ilog.yunit","metro")));
        var frozen = new Context(new Query("ilog.yunit",Operation.LOOKUP),mutable);
        mutable.add(Evidence.literal("B","ilog.yunit","milimetro"));
        var calls = new AtomicInteger();
        var ready=evaluate(frozen,()->{calls.incrementAndGet();return reply("metro","A");});
        require(calls.get()==1&&ready.route()==Route.GENERATE&&ready.decision().status()==Status.PRIVATE_PROPOSAL);
        require("UNREVIEWED".equals(ready.decision().proposal().reviewState()));
        require(evaluate(frozen,()->reply("milimetro","A")).decision().reason()==Reason.WRONG_ANSWER);
        require(evaluate(frozen,()->reply("metro","B")).decision().reason()==Reason.WRONG_SOURCE);
        require(evaluate(frozen,()->new Output("{\"answer\":\"metro\"}",true)).decision().reason()==Reason.INVALID_OUTPUT);
        require(evaluate(frozen,()->new Output(null,false)).decision().reason()==Reason.INCOMPLETE);
        require(evaluate(frozen,()->null).decision().reason()==Reason.INCOMPLETE);
        require(evaluate(frozen,()->new Output("{\"answer\":\"UNKNOWN\",\"source_id\":null}",true)).decision().reason()==Reason.FALSE_ABSTENTION);
        require(evaluate(ctx("grains.left",Operation.SUBTRACT,Evidence.operands("A","grains.left",7,11)),
            ()->reply("-4","A")).decision().status()==Status.PRIVATE_PROPOSAL);
        require(evaluate(ctx("aklat.total",Operation.ADD,Evidence.operands("A","aklat.total",6,4),Evidence.operands("B","aklat.total",6,4)),
            ()->reply("10","B")).decision().status()==Status.PRIVATE_PROPOSAL);
        try {evaluate(frozen,()->{throw new IOException("synthetic failure");});throw new AssertionError("failure became draft");}
        catch(IOException expected){require(true);}
        System.out.println("PreInferenceContract: "+checks+" fresh synthetic contract checks passed");
    }
}
