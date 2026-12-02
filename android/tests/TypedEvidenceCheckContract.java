package org.teachmate.offline;
public final class TypedEvidenceCheckContract {
    private static void ok(boolean value){if(!value)throw new AssertionError("Expected true");}
    private static void reject(String raw,int op){try{TypedEvidenceCheck.evaluate(raw,op);throw new AssertionError("Expected refusal");}catch(IllegalArgumentException expected){}}
    private static void denied(Runnable action){try{action.run();throw new AssertionError("Expected refusal");}catch(IllegalArgumentException expected){}}
    private static void proposals(){
        WorksheetDraft w=new WorksheetDraft();w.title="Math";w.instructions="Solve";w.items.get(0).activity="2 + 3";w.items.get(0).answer="old";
        w.addBlankItem();w.items.get(1).answer="untouched";
        String raw="S1 | 2 | 3";
        EvidenceDraftProposal p=EvidenceDraftProposal.preview(w,0,raw,1);
        ok(p.previous.equals("old")&&p.answer.equals("5"));
        WorksheetDraft next=(WorksheetDraft)p.apply(w,0,raw,1);
        ok(next.items.get(0).answer.equals("5")&&next.items.get(1).answer.equals("untouched")&&w.items.get(0).answer.equals("old"));
        ok(next.title.equals(w.title)&&next.instructions.equals(w.instructions)&&next.items.get(0).activity.equals("2 + 3"));
        denied(()->p.apply(w,1,raw,1));denied(()->p.apply(w,0,raw,2));denied(()->p.apply(w,0,raw+" ",1));
        w.title="Changed";denied(()->p.apply(w,0,raw,1));
        denied(()->EvidenceDraftProposal.preview(new QuizDraft(),0,raw,1));
        denied(()->EvidenceDraftProposal.preview(w,0,"S1 | 2 | 3\nS2 | 1 | 4",1));
        ReviewerDraft r=new ReviewerDraft();r.title="Science";r.overview="Review";r.items.get(0).concept="Water";r.items.get(0).explanation="old";
        ReviewGate gate=new ReviewGate();gate.approve(r);
        EvidenceDraftProposal change=EvidenceDraftProposal.preview(r,0,"S1 | tubig",0);
        ReviewerDraft result=(ReviewerDraft)change.apply(r,0,"S1 | tubig",0);
        ok(result.items.get(0).explanation.equals("tubig")&&result.items.get(0).concept.equals("Water"));
        ok(gate.authorized(r));ok(!gate.authorized(result));
    }
    public static void main(String[] args){
        ok(TypedEvidenceCheck.evaluate("S1 | tubig\nS2 | tubig",0).contains("tubig"));
        ok(TypedEvidenceCheck.evaluate("S1 | 2 | 3",1).contains("result: 5"));
        ok(TypedEvidenceCheck.evaluate("S1 | 2 | 3",2).contains("result: -1"));
        reject("",0);reject("S1 | a\nS2 | b",0);reject("S1 | 2 | 3\nS2 | 1 | 4",1);
        reject("S1 | x\nS1 | x",0);reject("S1 | UNKNOWN",0);reject("S1 | 1000001 | 1",1);
        reject("S1 | 2",1);reject("S1 | a",3);reject("S1 | a\u200b",0);
        proposals();
        System.out.println("PASS typed evidence check contracts");
    }
}
