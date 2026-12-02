package org.teachmate.offline;
public final class TypedEvidenceCheckContract {
    private static void ok(boolean value){if(!value)throw new AssertionError("Expected true");}
    private static void reject(String raw,int op){try{TypedEvidenceCheck.evaluate(raw,op);throw new AssertionError("Expected refusal");}catch(IllegalArgumentException expected){}}
    public static void main(String[] args){
        ok(TypedEvidenceCheck.evaluate("S1 | tubig\nS2 | tubig",0).contains("tubig"));
        ok(TypedEvidenceCheck.evaluate("S1 | 2 | 3",1).contains("result: 5"));
        ok(TypedEvidenceCheck.evaluate("S1 | 2 | 3",2).contains("result: -1"));
        reject("",0);reject("S1 | a\nS2 | b",0);reject("S1 | 2 | 3\nS2 | 1 | 4",1);
        reject("S1 | x\nS1 | x",0);reject("S1 | UNKNOWN",0);reject("S1 | 1000001 | 1",1);
        reject("S1 | 2",1);reject("S1 | a",3);reject("S1 | a\u200b",0);
        System.out.println("PASS typed evidence check contracts");
    }
}
