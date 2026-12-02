package org.teachmate.offline;

import java.util.Arrays;

/** Private, immutable single-field proposal bound to exact source and draft state. */
public final class EvidenceDraftProposal {
    private final byte[] snapshot;
    private final int index, operation;
    private final String raw;
    public final String previous, answer, target;
    private EvidenceDraftProposal(TeachingDraft draft,int index,String raw,int operation){
        if(index<0||index>=draft.itemCount())throw new IllegalArgumentException("Invalid item.");
        snapshot=draft.encode();
        this.index=index;this.raw=raw;this.operation=operation;
        answer=TypedEvidenceCheck.checked(raw,operation).answer;
        if(draft instanceof WorksheetDraft){
            previous=((WorksheetDraft)draft).items.get(index).answer;target="worksheet expected answer";
        }else if(draft instanceof ReviewerDraft){
            previous=((ReviewerDraft)draft).items.get(index).explanation;target="reviewer explanation";
        }else throw new IllegalArgumentException("This workspace supports checking only.");
    }
    public static EvidenceDraftProposal preview(TeachingDraft draft,int index,String raw,int operation){
        return new EvidenceDraftProposal(draft,index,raw,operation);
    }
    public String description(){return "Item "+(index+1)+" · "+target+"\nPrevious: "+previous+"\nProposed: "+answer;}
    public TeachingDraft apply(TeachingDraft current,int currentIndex,String currentRaw,int currentOperation){
        if(index!=currentIndex||operation!=currentOperation||!raw.equals(currentRaw)||!Arrays.equals(snapshot,current.encode()))
            throw new IllegalArgumentException("Draft or evidence changed. Check and preview again.");
        if(!answer.equals(TypedEvidenceCheck.checked(currentRaw,currentOperation).answer))
            throw new IllegalArgumentException("Evidence changed.");
        TeachingDraft next=TeachingDraft.decode(snapshot);
        if(next instanceof WorksheetDraft)((WorksheetDraft)next).items.get(index).answer=answer;
        else ((ReviewerDraft)next).items.get(index).explanation=answer;
        next.encode(); // Validate complete candidate before returning.
        return next;
    }
}
