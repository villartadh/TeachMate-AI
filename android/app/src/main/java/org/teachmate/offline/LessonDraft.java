package org.teachmate.offline;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** Native recovery, using the desktop lesson-plan fields and limits. No review state. */
public final class LessonDraft implements TeachingDraft {
    public static final int CONTEXT_MAX=2000, SECTION_MAX=8000, LIST_MAX=20, ITEM_MAX=2000;
    static final String[] GRADES={"Grade 4","Grade 5","Grade 6"};
    static final String[] SUBJECTS={"English","Filipino","Mathematics","Science","Araling Panlipunan","GMRC"};
    static final String[] FORMATS={"ILAW","DLL"};
    static final String[] KEYS={"learningCompetency","objectives","learnerContext","materials","preLesson",
        "learningExperience","guidedPractice","independentPractice","assessment","assignment","remediation","enrichment"};
    static final String[] EN={"Learning Competency","Learning Objectives","Learner Context","Learning Materials","Pre-Lesson Activity",
        "Learning Experience","Guided Practice","Independent Practice","Assessment","Assignment","Remediation","Enrichment"};
    static final String[] FIL={"Kasanayang Pampagkatuto","Mga Layunin","Konteksto ng Mag-aaral","Mga Kagamitang Pampagkatuto","Panimulang Gawain",
        "Karanasan sa Pagkatuto","Pinatnubayang Pagsasanay","Malayang Pagsasanay","Pagtataya","Takdang-Aralin","Pagwawasto at Paghahabol","Pagpapayaman"};
    public String topic="",language="English",gradeLevel=GRADES[0],subject=SUBJECTS[0],format=FORMATS[0];
    private final String[] sections=new String[KEYS.length];
    public final List<String> objectives=new ArrayList<>(), materials=new ArrayList<>();
    public LessonDraft(){Arrays.fill(sections,"");objectives.add("");materials.add("");}
    static boolean isList(int section){return section==1||section==3;}
    List<String> entries(int section){
        if(section==1)return objectives;
        if(section==3)return materials;
        throw new IllegalArgumentException("Not a list section");
    }
    String section(int i){QuizDraft.require(!isList(i));return sections[i];}
    void setSection(int i,String value){QuizDraft.require(!isList(i));sections[i]=value;}
    static int limit(int section){return section==0?CONTEXT_MAX:SECTION_MAX;}
    String label(int i){return ("Filipino".equals(language)?FIL:EN)[i];}
    @Override public String kind(){return "lesson";}
    @Override public String getTitle(){return topic;}
    @Override public void setTitle(String value){topic=value;}
    @Override public String getLanguage(){return language;}
    @Override public void setLanguage(String value){language=value;}
    @Override public int itemCount(){return KEYS.length;}
    @Override public int minItems(){return KEYS.length;}
    @Override public int maxItems(){return KEYS.length;}
    @Override public void addBlankItem(){throw new IllegalArgumentException("Lesson sections are fixed");}
    @Override public void removeItem(int position){throw new IllegalArgumentException("Lesson sections are fixed");}

    static LessonDraft fromEnvelope(Map<?,?> envelope){
        QuizDraft.require("lesson".equals(envelope.get("kind")));
        LessonDraft d=fromInput(QuizDraft.object(envelope.get("draft"),"gradeLevel","subject","topic","format","plan"));
        d.language=QuizDraft.checkedText(envelope.get("language"));return d;
    }
    static LessonDraft fromInput(Map<?,?> raw){
        LessonDraft d=new LessonDraft();
        d.gradeLevel=choice(raw.get("gradeLevel"),GRADES);d.subject=choice(raw.get("subject"),SUBJECTS);
        d.format=choice(raw.get("format"),FORMATS);d.topic=QuizDraft.checkedText(raw.get("topic"),CONTEXT_MAX);
        Map<?,?> plan=QuizDraft.object(raw.get("plan"),KEYS);
        for(int i=0;i<KEYS.length;i++){
            if(isList(i)){
                List<String> list=d.entries(i);list.clear();
                for(Object entry:QuizDraft.array(plan.get(KEYS[i]),1,LIST_MAX))list.add(QuizDraft.checkedText(entry,ITEM_MAX));
            }else d.setSection(i,QuizDraft.checkedText(plan.get(KEYS[i]),limit(i)));
        }
        return d;
    }
    static String choice(Object value,String[] options){
        String text=QuizDraft.checkedText(value,CONTEXT_MAX);QuizDraft.require(Arrays.asList(options).contains(text));return text;
    }
    private static void key(StringBuilder out,String key){QuizDraft.quote(out,key);out.append(':');}
    private static void field(StringBuilder out,String key,String value){key(out,key);QuizDraft.quote(out,value);}
    String inputJson(){
        StringBuilder out=new StringBuilder("{");
        field(out,"gradeLevel",choice(gradeLevel,GRADES));out.append(',');
        field(out,"subject",choice(subject,SUBJECTS));out.append(',');
        field(out,"topic",QuizDraft.checkedText(topic,CONTEXT_MAX));out.append(',');
        field(out,"format",choice(format,FORMATS));out.append(",\"plan\":{");
        for(int i=0;i<KEYS.length;i++){
            if(i>0)out.append(',');key(out,KEYS[i]);
            if(isList(i)){
                List<String> list=entries(i);QuizDraft.require(list.size()>=1&&list.size()<=LIST_MAX);out.append('[');
                for(int j=0;j<list.size();j++){if(j>0)out.append(',');QuizDraft.quote(out,QuizDraft.checkedText(list.get(j),ITEM_MAX));}
                out.append(']');
            }else QuizDraft.quote(out,QuizDraft.checkedText(section(i),limit(i)));
        }
        return out.append("}}").toString();
    }
    @Override public byte[] encode(){
        QuizDraft.require("English".equals(language)||"Filipino".equals(language));
        StringBuilder out=new StringBuilder("{\"schemaVersion\":1,\"kind\":\"lesson\",\"language\":");
        QuizDraft.quote(out,language);out.append(",\"draft\":").append(inputJson()).append('}');
        byte[] bytes=out.toString().getBytes(StandardCharsets.UTF_8);QuizDraft.require(bytes.length<=QuizDraft.MAX_BYTES);return bytes;
    }
    @Override public String reviewProblem(){
        try{encode();}catch(IllegalArgumentException invalid){return "Invalid lesson text, context or size.";}
        if(QuizReview.trimmed(topic).isEmpty())return "Enter a lesson topic.";
        for(int i=0;i<KEYS.length;i++){
            if(isList(i)){for(String entry:entries(i))if(QuizReview.trimmed(entry).isEmpty())return EN[i]+": complete every list item.";}
            else if(QuizReview.trimmed(section(i)).isEmpty())return EN[i]+": enter a complete section.";
        }
        return null;
    }
    String metadata(){return gradeLevel+" · "+subject+" · "+format;}
    @Override public String classroomText(boolean teacher){
        String problem=reviewProblem();if(problem!=null)throw new IllegalArgumentException(problem);
        StringBuilder out=new StringBuilder(QuizReview.trimmed(topic)).append('\n').append(metadata()).append('\n');
        for(int i=0;i<KEYS.length;i++){
            out.append('\n').append(label(i)).append('\n');
            if(isList(i)){for(String entry:entries(i))out.append("• ").append(QuizReview.trimmed(entry)).append('\n');}
            else out.append(QuizReview.trimmed(section(i))).append('\n');
        }
        return out.toString();
    }
}
