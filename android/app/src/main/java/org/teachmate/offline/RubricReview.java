package org.teachmate.offline;

import java.util.HashSet;
import java.util.Set;

/** Same bounded, distinct rubric criteria and descriptors as the desktop validator. */
public final class RubricReview extends ReviewGate {
    private static boolean valid(String text){
        if(QuizReview.trimmed(text).isEmpty())return false;
        for(int i=0;i<text.length();i++){
            char c=text.charAt(i);
            if((c<32&&c!='\t'&&c!='\r'&&c!='\n')||c==127||c==0xfffe||c==0xffff)return false;
        }
        return true;
    }
    private static boolean distinctValid(String[] values){
        Set<String> seen=new HashSet<>();
        for(String value:values)if(!valid(value)||!seen.add(QuizReview.key(value)))return false;
        return true;
    }
    public static String problem(RubricDraft draft){
        try{draft.encode();}catch(IllegalArgumentException e){return "Invalid rubric text or size.";}
        if(!valid(draft.title))return "Enter a valid rubric title.";
        if(!valid(draft.instructions))return "Enter valid scoring instructions.";
        if(!distinctValid(draft.levels))return "Complete four distinct performance level labels.";
        Set<String> names=new HashSet<>();
        for(int i=0;i<draft.criteria.size();i++){
            RubricDraft.Criterion c=draft.criteria.get(i);
            String prefix="Criterion "+(i+1)+": ";
            if(!valid(c.name))return prefix+"enter a valid name.";
            if(!names.add(QuizReview.key(c.name)))return prefix+"criterion duplicates another criterion.";
            if(!distinctValid(c.descriptors))return prefix+"complete four distinct descriptors.";
        }
        return null;
    }
    /** Plain text projection of the desktop scoring guide, including blank score fields, not learner marks. */
    public static String rubricText(RubricDraft draft){
        String problem=problem(draft);if(problem!=null)throw new IllegalArgumentException(problem);
        boolean fil="Filipino".equals(draft.language);
        String total=fil?"Kabuuang iskor":"Total score", score=fil?"Iskor":"Score", points=fil?"Puntos":"Points", criterion=fil?"Pamantayan":"Criterion";
        StringBuilder out=new StringBuilder(QuizReview.trimmed(draft.title)).append('\n')
          .append(fil?"Pangalan":"Name").append(": ______________________________    ").append(total).append(": ____ / ").append(draft.maximumScore())
          .append('\n').append(QuizReview.trimmed(draft.instructions)).append('\n');
        for(int i=0;i<draft.criteria.size();i++){
            RubricDraft.Criterion c=draft.criteria.get(i);
            out.append('\n').append(criterion).append(' ').append(i+1).append(": ").append(QuizReview.trimmed(c.name)).append('\n');
            for(int j=0;j<4;j++)out.append(4-j).append(' ').append(points).append(" | ").append(QuizReview.trimmed(draft.levels[j])).append(" | ").append(QuizReview.trimmed(c.descriptors[j])).append('\n');
            out.append(score).append(": ____ / 4\n");
        }
        return out.append('\n').append(total).append(": ____ / ").append(draft.maximumScore()).toString();
    }
}
