package org.teachmate.offline;

import java.util.Arrays;

/** Deterministic teacher-editable scaffolds, not inference or curriculum/answer generation. */
public final class OfflineTemplates {
    public static final int TOPIC_MAX=120, CONTEXT_MAX=500, MAX_ITEMS=4;
    private OfflineTemplates(){}
    public static int minimum(String kind){return "rubric".equals(kind)?2:"lesson".equals(kind)?12:1;}
    public static int maximum(String kind){return "lesson".equals(kind)?12:MAX_ITEMS;}

    /** Independent immutable private bytes. Each application gets a fresh validated draft. */
    public static final class Proposal {
        private final byte[] snapshot;
        private Proposal(TeachingDraft draft){
            byte[] encoded=draft.encode();
            TeachingDraft copy=TeachingDraft.decode(encoded);
            if(!draft.kind().equals(copy.kind())||!Arrays.equals(encoded,copy.encode())||copy.reviewProblem()==null)
                throw new IllegalArgumentException("Invalid or unexpectedly classroom-ready template");
            snapshot=encoded.clone();
        }
        public TeachingDraft newDraft(){return TeachingDraft.decode(snapshot.clone());}
        public String preview(){return describe(newDraft());}
    }
    private static String safe(String raw,int max,boolean multiline){
        String value=QuizDraft.checkedText(raw,max);
        for(int i=0;i<value.length();i++){
            char c=value.charAt(i);
            if((Character.isISOControl(c)&&!(multiline&&(c=='\n'||c=='\r'||c=='\t')))
                ||(!multiline&&(c=='\u2028'||c=='\u2029'))||c=='\ufffe'||c=='\uffff')
                throw new IllegalArgumentException("Template contains unsupported text");
        }
        return QuizReview.trimmed(value);
    }
    public static Proposal create(String kind,String topic,String language,int count,
                                  String grade,String subject,String format,String context){
        if(kind==null)throw new IllegalArgumentException("Unsupported template tool");
        String name=safe(topic,TOPIC_MAX,false), learner=safe(context,CONTEXT_MAX,true);
        if(name.isEmpty())throw new IllegalArgumentException("Enter a topic");
        if(!"English".equals(language)&&!"Filipino".equals(language))throw new IllegalArgumentException("Unsupported language");
        if(count<minimum(kind)||count>maximum(kind))throw new IllegalArgumentException("Unsupported template size");
        boolean fil="Filipino".equals(language);
        TeachingDraft draft;
        switch(kind){
            case "assessment":{
                QuizDraft q=new QuizDraft();q.items.clear();
                String[] stems=fil?new String[]{
                    "Alin ang wastong paglalarawan sa "+name+"?",
                    "Alin ang halimbawa ng "+name+"?",
                    "Alin ang nagpapakita ng wastong paggamit ng "+name+"?",
                    "Alin ang nagpapaliwanag kung bakit mahalaga ang "+name+"?"
                }:new String[]{
                    "Which statement correctly describes "+name+"?",
                    "Which is an example of "+name+"?",
                    "Which shows an appropriate application of "+name+"?",
                    "Which explains why "+name+" is important?"
                };
                for(int i=0;i<count;i++){q.addBlankItem();q.items.get(i).question=stems[i];}
                draft=q;break;
            }
            case "worksheet":{
                WorksheetDraft w=new WorksheetDraft();w.items.clear();
                w.instructions=fil?"Sagutin ang bawat gawain gamit ang tinalakay na aralin.":"Complete each activity using the lesson discussed.";
                String[] stems=fil?new String[]{
                    "Ipaliwanag ang kahulugan ng "+name+" sa sariling salita.",
                    "Magbigay ng isang halimbawa ng "+name+" at ipaliwanag ito.",
                    "Ilarawan kung paano magagamit ang "+name+" sa isang sitwasyon.",
                    "Bumuo ng tanong tungkol sa "+name+" at ipaliwanag ang iyong sagot."
                }:new String[]{
                    "Explain "+name+" in your own words.",
                    "Give one example of "+name+" and explain it.",
                    "Describe how "+name+" could be applied in a situation.",
                    "Write a question about "+name+" and explain your answer."
                };
                for(int i=0;i<count;i++){w.addBlankItem();w.items.get(i).activity=stems[i];}
                draft=w;break;
            }
            case "reviewer":{
                ReviewerDraft r=new ReviewerDraft();r.items.clear();
                r.overview=fil?"Balikan ang mahahalagang ideya tungkol sa "+name+".":"Review key ideas about "+name+".";
                String[] prompts=fil?new String[]{"Kahulugan","Halimbawa","Paggamit","Pag-uugnay"}:
                    new String[]{"Meaning","Example","Application","Connection"};
                for(int i=0;i<count;i++){r.addBlankItem();r.items.get(i).concept=prompts[i]+": "+name;}
                draft=r;break;
            }
            case "rubric":{
                RubricDraft r=new RubricDraft();r.criteria.clear();
                r.instructions=fil?"Piliin ang angkop na antas para sa bawat pamantayan.":"Select the appropriate performance level for each criterion.";
                String[] levels=fil?new String[]{"Napakahusay","Mahusay","Umuunlad","Nagsisimula"}:
                    new String[]{"Excellent","Proficient","Developing","Beginning"};
                System.arraycopy(levels,0,r.levels,0,4);
                String[] criteria=fil?new String[]{"Kawastuhan","Pagpapaliwanag","Organisasyon","Paglalapat"}:
                    new String[]{"Accuracy","Explanation","Organization","Application"};
                for(int i=0;i<count;i++){r.addBlankItem();r.criteria.get(i).name=criteria[i];}
                draft=r;break;
            }
            case "lesson":{
                LessonDraft l=new LessonDraft();
                l.gradeLevel=LessonDraft.choice(grade,LessonDraft.GRADES);
                l.subject=LessonDraft.choice(subject,LessonDraft.SUBJECTS);
                l.format=LessonDraft.choice(format,LessonDraft.FORMATS);
                // The curriculum competency and materials require an actual teacher source.
                l.setSection(2,learner);
                l.objectives.clear();
                l.objectives.add(fil?"Ipaliwanag ang "+name+" gamit ang isang napagtibay na halimbawa.":"Explain "+name+" using a teacher-verified example.");
                l.objectives.add(fil?"Ilapat ang "+name+" sa isang gawaing inihanda ng guro.":"Apply "+name+" in a teacher-prepared activity.");
                String[] steps=fil?new String[]{
                    "Alamin ang dating kaalaman ng mga mag-aaral tungkol sa paksa.",
                    "Talakayin ang paksa gamit ang mga impormasyong sinuri ng guro.",
                    "Magbigay ng isang halimbawa at gabayan ang klase sa pagsasanay.",
                    "Magpagawa ng katulad na gawaing angkop sa mga mag-aaral.",
                    "Suriin ang pag-unawa gamit ang mga tanong na inihanda ng guro.",
                    "Magbigay ng gawaing maiuugnay sa tinalakay na paksa.",
                    "Balikan ang bahaging nangangailangan pa ng pagsasanay.",
                    "Magbigay ng karagdagang hamon na angkop sa natutuhan."
                }:new String[]{
                    "Activate prior knowledge about the topic.",
                    "Discuss the topic using teacher-verified information.",
                    "Model an example and guide the class through practice.",
                    "Assign a related task appropriate to the learners.",
                    "Check understanding with teacher-prepared questions.",
                    "Assign an activity connected to the lesson.",
                    "Revisit areas that need additional practice.",
                    "Offer a further challenge appropriate to the lesson."
                };
                for(int i=0;i<steps.length;i++)l.setSection(i+4,steps[i]);
                draft=l;break;
            }
            default:throw new IllegalArgumentException("Unsupported template tool");
        }
        draft.setTitle(name);draft.setLanguage(language);
        return new Proposal(draft);
    }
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
                line(b,"Correct answer","");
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
