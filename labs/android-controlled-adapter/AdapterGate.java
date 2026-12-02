package org.teachmate.offline.gate;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.teachmate.offline.gate.EvidenceGate.*;

/** Synthetic research adapter; stdout contains only routing or gate status. */
public final class AdapterGate {
    public static void main(String[] args)throws Exception{
        if(args.length!=0)throw new IllegalArgumentException("No arguments");
        BufferedReader reader=new BufferedReader(new InputStreamReader(System.in,StandardCharsets.UTF_8));
        String[] head=reader.readLine().split("\t",-1);
        if(head.length!=3||!head[0].equals("QUERY"))throw new IllegalArgumentException("Invalid query");
        List<Evidence> rows=new ArrayList<>();
        String line;
        while((line=reader.readLine())!=null&&!line.equals("END")){
            String[] row=line.split("\t",-1);
            if(row.length!=5||rows.size()>=MAX_ROWS)throw new IllegalArgumentException("Invalid row");
            if(row[0].equals("literal")&&row[4].equals("-"))
                rows.add(Evidence.literal(row[1],row[2],decode(row[3])));
            else if(row[0].equals("pair"))
                rows.add(Evidence.operands(row[1],row[2],Integer.parseInt(row[3]),Integer.parseInt(row[4])));
            else throw new IllegalArgumentException("Invalid row type");
        }
        if(line==null)throw new IllegalArgumentException("Missing end");
        EvidenceRouting.Plan plan=EvidenceRouting.prepare(new Context(new Query(head[1],Operation.valueOf(head[2])),rows));
        String candidate=reader.readLine();
        if(reader.readLine()!=null)throw new IllegalArgumentException("Unexpected trailing input");
        if(candidate==null)System.out.println(plan.route());
        else System.out.println(plan.evaluateCandidate(decode(candidate),true).status());
    }
    private static String decode(String raw){return new String(Base64.getDecoder().decode(raw),StandardCharsets.UTF_8);}
}
