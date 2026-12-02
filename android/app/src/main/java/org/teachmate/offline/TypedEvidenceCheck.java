package org.teachmate.offline;

import java.util.HashSet;
import java.util.Set;

/** Bounded deterministic teacher evidence comparison, not model inference. */
public final class TypedEvidenceCheck {
    private TypedEvidenceCheck(){}
    public static String evaluate(String input,int operation){return checked(input,operation).display();}
    public static final class Result {
        public final String answer;
        public final int sourceCount;
        private Result(String answer,int sourceCount){this.answer=answer;this.sourceCount=sourceCount;}
        public String display(){return "Private unreviewed result: "+answer+"\nMatching sources: "+sourceCount+". Teacher review required.";}
    }
    public static Result checked(String input,int operation){
        if(input==null||input.length()>4000||operation<0||operation>2)
            throw new IllegalArgumentException("Invalid evidence or operation.");
        Set<String> ids=new HashSet<>();
        String first=null, answer=null;
        for(String line:input.split("\\r\\n|\\n|\\r",-1)){
            if(line.trim().isEmpty())continue;
            String[] parts=line.split("\\|",-1);
            if(parts.length!=(operation==0?2:3))
                throw new IllegalArgumentException("Check row format for the selected operation.");
            String id=parts[0].trim();
            if(!id.matches("[A-Z][A-Z0-9_-]{0,15}")||!ids.add(id)||ids.size()>8)
                throw new IllegalArgumentException("Use one to eight distinct source IDs, such as S1.");
            String fact, value;
            if(operation==0){
                value=parts[1].trim();
                if(value.isEmpty()||value.length()>120||value.equalsIgnoreCase("UNKNOWN")||
                    !java.text.Normalizer.isNormalized(value,java.text.Normalizer.Form.NFC)||
                    value.codePoints().anyMatch(cp->Character.isISOControl(cp)||Character.getType(cp)==Character.FORMAT||Character.getType(cp)==Character.SURROGATE||Character.getType(cp)==Character.PRIVATE_USE||Character.getType(cp)==Character.UNASSIGNED||Character.getType(cp)==Character.LINE_SEPARATOR||Character.getType(cp)==Character.PARAGRAPH_SEPARATOR))
                    throw new IllegalArgumentException("Enter a visible, valid source value of at most 120 characters.");
                fact=value;
            }else{
                int a=operand(parts[1]),b=operand(parts[2]);
                fact=a+"|"+b;value=Integer.toString(operation==1?a+b:a-b);
            }
            if(first!=null&&!first.equals(fact))
                throw new IllegalArgumentException("Conflicting evidence. Resolve source differences before proceeding.");
            first=fact;answer=value;
        }
        if(first==null)throw new IllegalArgumentException("Add teacher evidence before proceeding.");
        return new Result(answer,ids.size());
    }
    private static int operand(String raw){
        String v=raw.trim();
        if(!v.matches("[0-9]{1,7}"))throw new IllegalArgumentException("Use whole numbers from 0 to 1,000,000.");
        int n=Integer.parseInt(v);
        if(n>1000000)throw new IllegalArgumentException("Use whole numbers from 0 to 1,000,000.");
        return n;
    }
}
