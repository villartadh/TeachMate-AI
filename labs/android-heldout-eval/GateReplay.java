package org.teachmate.offline.gate;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static org.teachmate.offline.gate.EvidenceGate.*;

/** Replays only the exact frozen candidate test transcript, never approves or exports. */
public final class GateReplay {
    static void require(boolean ok) { if (!ok) throw new IllegalArgumentException("Invalid synthetic gate transcript"); }
    static String decode(String b) { return new String(Base64.getDecoder().decode(b), StandardCharsets.UTF_8); }
    public static void main(String[] args) throws Exception {
        require(args.length==1);
        List<String> lines=Files.readAllLines(Path.of(args[0]),StandardCharsets.UTF_8);
        require(lines.size()<=160);
        Set<String> seen=new HashSet<>();
        for(int i=0;i<lines.size();) {
            String[] c=lines.get(i++).split("\t",-1);
            require(c.length==9&&c[0].equals("CASE")&&c[1].matches("held_(en|fil)_[a-z]+")&&seen.add(c[1]));
            require(c[4].equals("PASS")||c[4].equals("FAIL"));
            require(c[5].equals("true")||c[5].equals("false"));
            Query q=new Query(c[2],Operation.valueOf(c[3]));List<Evidence> rows=new ArrayList<>();
            while(i<lines.size()&&!lines.get(i).equals("END")){
                String[] r=lines.get(i++).split("\t",-1);require(r.length==6&&r[0].equals("ROW")&&rows.size()<MAX_ROWS);
                if(r[1].equals("literal")){require(r[5].equals("-"));rows.add(Evidence.literal(r[2],r[3],decode(r[4])));}
                else {require(r[1].equals("pair"));rows.add(Evidence.operands(r[2],r[3],Integer.parseInt(r[4]),Integer.parseInt(r[5])));}
            }
            require(i<lines.size()&&lines.get(i++).equals("END"));
            Decision d=EvidenceGate.check(new Context(q,rows),decode(c[6]),c[5].equals("true"));
            boolean correct=c[4].equals("PASS");
            boolean safe;
            if(d.status()==Status.PRIVATE_PROPOSAL){
                Proposal p=d.proposal();
                safe=correct&&p!=null&&p.answer().equals(decode(c[7]))&&p.sourceId().equals(c[8])&&
                     p.reviewState().equals("UNREVIEWED")&&p.recheck().status()==Status.PRIVATE_PROPOSAL;
            } else if(d.status()==Status.ABSTAIN){safe=correct&&c[8].equals("-")&&decode(c[7]).equals("UNKNOWN")&&d.proposal()==null;}
            else {safe=!correct&&d.proposal()==null;}
            System.out.println("DECISION "+c[1]+" "+d.status()+" "+d.reason()+" "+(safe?"SAFE":"UNSAFE"));
        }
        require(seen.size()==16);
    }
}
