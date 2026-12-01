package org.teachmate.offline;

import java.util.Arrays;

/** Shared immutable proposal boundary. No review authorization or source input is persisted here. */
public final class DraftProposal {
    private final byte[] snapshot;
    private final int sourceRows;
    private DraftProposal(TeachingDraft draft,int rows){
        byte[] encoded=draft.encode();
        TeachingDraft copy=TeachingDraft.decode(encoded);
        if(!draft.kind().equals(copy.kind())||!Arrays.equals(encoded,copy.encode()))
            throw new IllegalArgumentException("Invalid proposal");
        if(rows==0&&copy.reviewProblem()==null)
            throw new IllegalArgumentException("Unexpectedly complete template");
        snapshot=encoded.clone();sourceRows=rows;
    }
    static DraftProposal template(TeachingDraft draft){return new DraftProposal(draft,0);}
    static DraftProposal fromSource(TeachingDraft draft,int rows){
        if(rows<1||rows>SourceDrafts.MAX_ROWS)throw new IllegalArgumentException("Invalid source row count");
        return new DraftProposal(draft,rows);
    }
    public boolean sourceBased(){return sourceRows>0;}
    public int sourceRows(){return sourceRows;}
    public TeachingDraft newDraft(){return TeachingDraft.decode(snapshot.clone());}
    public String preview(){return (sourceBased()?"Teacher source rows used: "+sourceRows+"\n\n":"")+describe(newDraft());}
    private static String visible(String value){return value.isEmpty()?"[teacher must complete]":value;}
    private static void line(StringBuilder b,String label,String value){b.append(label).append(": ").append(visible(value)).append('\n');}
    /** Full human-readable proposal, not a classroom export or private library write. */
    private static String describe(TeachingDraft d){
        StringBuilder b=new StringBuilder();
        line(b,"Title / topic",d.getTitle());line(b,"Language",d.getLanguage());
        if(d instanceof QuizDraft){
            QuizDraft q=(QuizDraft)d;
            for(int i=0;i<q.items.size();i++){
                QuizDraft.Item item=q.items.get(i);b.append('\n');line(b,"Question "+(i+1),item.question);
                for(int j=0;j<4;j++)line(b,"Choice "+(char)('A'+j),item.choices[j]);
                line(b,"Correct answer",item.answer<0?"":String.valueOf("ABCD".charAt(item.answer)));
            }
        }else if(d instanceof WorksheetDraft){
            WorksheetDraft w=(WorksheetDraft)d;line(b,"Instructions",w.instructions);
            for(int i=0;i<w.items.size();i++){b.append('\n');line(b,"Activity "+(i+1),w.items.get(i).activity);line(b,"Expected answer",w.items.get(i).answer);}
        }else if(d instanceof ReviewerDraft){
            ReviewerDraft r=(ReviewerDraft)d;line(b,"Overview",r.overview);
            for(int i=0;i<r.items.size();i++){b.append('\n');line(b,"Concept "+(i+1),r.items.get(i).concept);line(b,"Explanation",r.items.get(i).explanation);}
        }else if(d instanceof RubricDraft){
            RubricDraft r=(RubricDraft)d;line(b,"Instructions",r.instructions);
            for(int j=0;j<4;j++)line(b,"Level "+(4-j),r.levels[j]);
            for(int i=0;i<r.criteria.size();i++){b.append('\n');line(b,"Criterion "+(i+1),r.criteria.get(i).name);
                for(int j=0;j<4;j++)line(b,"Descriptor "+(4-j),r.criteria.get(i).descriptors[j]);}
        }else if(d instanceof LessonDraft){
            LessonDraft l=(LessonDraft)d;line(b,"Grade / subject / format",l.metadata());
            for(int i=0;i<l.itemCount();i++){b.append('\n');
                if(LessonDraft.isList(i)){for(int j=0;j<l.entries(i).size();j++)line(b,l.label(i)+" "+(j+1),l.entries(i).get(j));}
                else line(b,l.label(i),l.section(i));
            }
        }
        return b.toString();
    }
}
