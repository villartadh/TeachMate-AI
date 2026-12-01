package org.teachmate.offline;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Desktop schema-1 analytic rubric; recovery permits incomplete drafts, not review. */
public final class RubricDraft implements TeachingDraft {
    public static final int MIN_CRITERIA=2, MAX_CRITERIA=8, TITLE_MAX=160, INSTRUCTIONS_MAX=600,
        LEVEL_MAX=40, NAME_MAX=120, DESCRIPTOR_MAX=300;
    public String title="", instructions="Select the appropriate performance level for each criterion.", language="English";
    public final String[] levels={"Excellent","Proficient","Developing","Beginning"};
    public final List<Criterion> criteria=new ArrayList<>();
    public static final class Criterion {
        public String name="";
        public final String[] descriptors={"","","",""};
    }
    public RubricDraft() { addBlankItem(); addBlankItem(); }
    public String kind(){return "rubric";}
    public String getTitle(){return title;}
    public void setTitle(String value){title=value;}
    public String getLanguage(){return language;}
    public void setLanguage(String value){language=value;}
    public int itemCount(){return criteria.size();}
    public int minItems(){return MIN_CRITERIA;}
    public int maxItems(){return MAX_CRITERIA;}
    public void addBlankItem(){criteria.add(new Criterion());}
    public void removeItem(int position){criteria.remove(position);}
    public int maximumScore(){return itemCount()*4;}
    public String reviewProblem(){return RubricReview.problem(this);}
    public String classroomText(boolean teacher){return RubricReview.rubricText(this);}
    private static String bounded(Object value,int maximum){
        String text=QuizDraft.checkedText(value);
        QuizDraft.require(text.length()<=maximum);
        return text;
    }
    public static RubricDraft decode(byte[] bytes){return fromEnvelope(QuizDraft.parseEnvelope(bytes));}
    static RubricDraft fromEnvelope(Map<?,?> envelope){
        QuizDraft.require("rubric".equals(envelope.get("kind")));
        Map<?,?> record=QuizDraft.object(envelope.get("draft"),"title","instructions","levels","criteria");
        RubricDraft result=new RubricDraft();
        result.language=QuizDraft.checkedText(envelope.get("language"));
        result.title=bounded(record.get("title"),TITLE_MAX);
        result.instructions=bounded(record.get("instructions"),INSTRUCTIONS_MAX);
        List<?> labels=QuizDraft.array(record.get("levels"),4,4);
        for(int i=0;i<4;i++)result.levels[i]=bounded(labels.get(i),LEVEL_MAX);
        result.criteria.clear();
        for(Object row:QuizDraft.array(record.get("criteria"),MIN_CRITERIA,MAX_CRITERIA)){
            Map<?,?> obj=QuizDraft.object(row,"name","descriptors");
            Criterion c=new Criterion();
            c.name=bounded(obj.get("name"),NAME_MAX);
            List<?> values=QuizDraft.array(obj.get("descriptors"),4,4);
            for(int i=0;i<4;i++)c.descriptors[i]=bounded(values.get(i),DESCRIPTOR_MAX);
            result.criteria.add(c);
        }
        return result;
    }
    public byte[] encode(){
        QuizDraft.require("English".equals(language)||"Filipino".equals(language));
        QuizDraft.require(itemCount()>=MIN_CRITERIA&&itemCount()<=MAX_CRITERIA);
        StringBuilder out=new StringBuilder("{\"schemaVersion\":1,\"kind\":\"rubric\",\"language\":");
        QuizDraft.quote(out,language);
        out.append(",\"draft\":{\"title\":");
        QuizDraft.quote(out,bounded(title,TITLE_MAX));
        out.append(",\"instructions\":");
        QuizDraft.quote(out,bounded(instructions,INSTRUCTIONS_MAX));
        out.append(",\"levels\":[");
        for(int i=0;i<4;i++){if(i>0)out.append(',');QuizDraft.quote(out,bounded(levels[i],LEVEL_MAX));}
        out.append("],\"criteria\":[");
        for(int i=0;i<itemCount();i++){
            if(i>0)out.append(',');
            Criterion c=criteria.get(i);QuizDraft.require(c!=null);
            out.append("{\"name\":");QuizDraft.quote(out,bounded(c.name,NAME_MAX));
            out.append(",\"descriptors\":[");
            for(int j=0;j<4;j++){if(j>0)out.append(',');QuizDraft.quote(out,bounded(c.descriptors[j],DESCRIPTOR_MAX));}
            out.append("]}");
        }
        byte[] result=out.append("]}}").toString().getBytes(StandardCharsets.UTF_8);
        QuizDraft.require(result.length<=QuizDraft.MAX_BYTES);
        return result;
    }
}
