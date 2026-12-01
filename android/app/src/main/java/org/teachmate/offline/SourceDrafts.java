package org.teachmate.offline;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Local extraction from explicit teacher-provided pairs, never inference or curriculum validation. */
public final class SourceDrafts {
    public static final int MAX_ROWS=8, MAX_SOURCE=4000, MAX_TERM=100, MAX_FACT=280;
    private SourceDrafts(){}
    private static final class Row {
        final String term,fact;
        Row(String term,String fact){this.term=term;this.fact=fact;}
    }
    private static IllegalArgumentException invalid(String message){return new IllegalArgumentException(message);}
    static int minimum(String kind){return "assessment".equals(kind)?4:"rubric".equals(kind)?2:1;}
    private static String nonblank(String raw,int max,String error){
        final String v;
        try{v=OfflineTemplates.safe(raw,max,false);}catch(IllegalArgumentException e){throw invalid(error);}
        if(v.isEmpty())throw invalid(error);
        // Disallow hidden direction/format controls in source pairs, including zero-width spoofing.
        for(int i=0;i<v.length();i++)if(Character.getType(v.charAt(i))==Character.FORMAT)throw invalid(error);
        return v;
    }
    private static List<Row> parse(String kind,String raw){
        final String cleaned;
        try{cleaned=OfflineTemplates.safe(raw,MAX_SOURCE,true);}
        catch(IllegalArgumentException e){throw invalid("Source must contain supported text within 4,000 characters.");}
        List<Row> rows=new ArrayList<>();
        Set<String> terms=new HashSet<>(),facts=new HashSet<>();
        String[] lines=cleaned.split("\r\n|\n|\r",-1);
        for(int i=0;i<lines.length;i++){
            String line=QuizReview.trimmed(lines[i]);if(line.isEmpty())continue;
            int sep=line.indexOf('|');
            if(sep<0||sep!=line.lastIndexOf('|'))throw invalid("Row "+(i+1)+": use one | between concept and explanation.");
            String term=nonblank(line.substring(0,sep),MAX_TERM,"Row "+(i+1)+": enter a concept (1–100 characters).");
            String fact=nonblank(line.substring(sep+1),MAX_FACT,"Row "+(i+1)+": enter an explanation (1–280 characters).");
            if(!terms.add(QuizReview.key(term)))throw invalid("Row "+(i+1)+": repeated concept; resolve conflicting or duplicate source rows.");
            // A repeated definition makes the proposed alternatives ambiguous; reject in every workspace
            // so the same source file has a consistent, portable meaning.
            if(!facts.add(QuizReview.key(fact)))throw invalid("Row "+(i+1)+": repeated explanation; use distinct source rows.");
            rows.add(new Row(term,fact));
            if(rows.size()>MAX_ROWS)throw invalid("Use at most eight source rows.");
        }
        if(rows.size()<minimum(kind))throw invalid("Enter at least "+minimum(kind)+" distinct source rows for this tool.");
        return rows;
    }
    public static DraftProposal create(String kind,String topic,String language,String raw,
                                       String grade,String subject,String format,String context){
        if(!("assessment".equals(kind)||"worksheet".equals(kind)||"reviewer".equals(kind)||"rubric".equals(kind)||"lesson".equals(kind)))
            throw invalid("Unsupported teaching tool.");
        String title=nonblank(topic,OfflineTemplates.TOPIC_MAX,"Enter a topic (1–120 characters).");
        if(!"English".equals(language)&&!"Filipino".equals(language))throw invalid("Choose English or Filipino.");
        boolean fil="Filipino".equals(language);
        List<Row> rows=parse(kind,raw);TeachingDraft draft;
        switch(kind){
            case "assessment":{
                QuizDraft q=new QuizDraft();q.items.clear();
                // All distractors and the proposed key are supplied definitions, never fabricated.
                for(int i=0;i<rows.size();i++){
                    Row row=rows.get(i);q.addBlankItem();QuizDraft.Item item=q.items.get(i);
                    item.question=fil?"Ayon sa aralin, alin ang paglalarawan sa "+row.term+"?":"According to the lesson, which statement describes "+row.term+"?";
                    int answer=i%4;
                    item.answer=answer;
                    for(int j=0;j<4;j++)item.choices[(answer+j)%4]=rows.get((i+j)%rows.size()).fact;
                }
                draft=q;break;
            }
            case "worksheet":{
                WorksheetDraft w=new WorksheetDraft();w.items.clear();
                w.instructions=fil?"Ipaliwanag ang bawat konsepto batay sa araling ibinigay ng guro.":"Explain each concept based on the lesson provided by the teacher.";
                for(Row row:rows){w.addBlankItem();WorksheetDraft.Item item=w.items.get(w.items.size()-1);
                    item.activity=fil?"Ipaliwanag ang "+row.term+" batay sa aralin.":"Explain "+row.term+" based on the lesson.";
                    item.answer=row.fact;}
                draft=w;break;
            }
            case "reviewer":{
                ReviewerDraft r=new ReviewerDraft();r.items.clear();
                r.overview=fil?"Balikan ang mga konseptong ibinigay ng guro.":"Review the concepts provided by the teacher.";
                for(Row row:rows){r.addBlankItem();ReviewerDraft.Item item=r.items.get(r.items.size()-1);item.concept=row.term;item.explanation=row.fact;}
                draft=r;break;
            }
            case "rubric":{
                RubricDraft r=new RubricDraft();r.criteria.clear();
                r.instructions=fil?"Suriin ang bawat pamantayan ayon sa mga antas na itinakda ng guro.":"Assess each criterion using the teacher-defined performance levels.";
                if(fil)System.arraycopy(new String[]{"Napakahusay","Mahusay","Umuunlad","Nagsisimula"},0,r.levels,0,4);
                // Rubric mode requests criterion | highest-performance descriptor, not a concept definition.
                // Lower levels require teacher-authored descriptors.
                for(Row row:rows){r.addBlankItem();RubricDraft.Criterion c=r.criteria.get(r.criteria.size()-1);c.name=row.term;c.descriptors[0]=row.fact;}
                draft=r;break;
            }
            default:{
                LessonDraft l=(LessonDraft)OfflineTemplates.create("lesson",title,language,12,grade,subject,format,context).newDraft();
                l.objectives.clear();StringBuilder facts=new StringBuilder();
                for(Row row:rows){
                    l.objectives.add(fil?"Ipaliwanag ang "+row.term+" batay sa aralin.":"Explain "+row.term+" based on the lesson.");
                    if(facts.length()>0)facts.append('\n');facts.append(row.term).append(": ").append(row.fact);
                }
                l.setSection(5,facts.toString()); // Source text, not official competency; other missing fields stay blank.
                l.setSection(6,fil?"Gabayan ang klase sa pagtutugma ng mga konsepto at paliwanag.":"Guide the class in matching the supplied concepts and explanations.");
                l.setSection(7,fil?"Ipasulat ang paliwanag sa bawat konsepto sa sariling salita.":"Ask learners to explain each concept in their own words.");
                draft=l;break;
            }
        }
        draft.setTitle(title);draft.setLanguage(language);
        if(("assessment".equals(kind)||"worksheet".equals(kind)||"reviewer".equals(kind))&&draft.reviewProblem()!=null)
            throw invalid("Source could not produce a complete draft. Check the supplied rows.");
        return DraftProposal.fromSource(draft,rows.size());
    }
}
