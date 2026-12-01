package org.teachmate.offline;

import java.util.Arrays;

public final class OfflineTemplateContract {
    private static int checks;
    static void check(boolean pass,String desc){if(!pass)throw new AssertionError(desc);checks++;}
    static void reject(Runnable r){try{r.run();}catch(IllegalArgumentException|IllegalStateException expected){checks++;return;}throw new AssertionError("Unexpected success");}
    static OfflineTemplates.Proposal create(String kind,String topic,String lang,int n){
        return OfflineTemplates.create(kind,topic,lang,n,"Grade 6","Science","DLL","Mixed readiness; use picture cards.");
    }
    public static void main(String[] args)throws Exception{
        for(String kind:new String[]{"assessment","worksheet","reviewer","rubric","lesson"}){
            for(String lang:new String[]{"English","Filipino"}){
                for(int count=OfflineTemplates.minimum(kind);count<=OfflineTemplates.maximum(kind);count++){
                    String topic="  Water cycle 🌊  ";
                    OfflineTemplates.Proposal p=create(kind,topic,lang,count);
                    TeachingDraft d=p.newDraft();
                    check(d.kind().equals(kind)&&d.getTitle().equals("Water cycle 🌊")&&d.getLanguage().equals(lang)&&d.itemCount()==count,"topic/language/size");
                    check(d.reviewProblem()!=null,"never complete without teacher input");
                    check(Arrays.equals(d.encode(),create(kind,topic,lang,count).newDraft().encode()),"deterministic");
                    check(Arrays.equals(d.encode(),TeachingDraft.decode(d.encode()).encode()),"canonical native roundtrip");
                    check(p.preview().contains("[teacher must complete]")&&p.preview().contains("Water cycle 🌊")&&p.preview().contains(lang),"explicit preview blank markers");
                    check(!p.preview().contains("schemaVersion"),"human-readable preview");
                    ReviewGate gate=new ReviewGate();reject(()->gate.approve(d));reject(()->gate.export(d,false));reject(()->gate.prepareDocx(d,false));reject(()->gate.preparePdf(d,false));
                    byte[] snapshot=d.encode();d.setTitle("Edited independently");
                    check(Arrays.equals(snapshot,p.newDraft().encode()),"proposal not mutable by editor");
                    TeachingDraft fresh=p.newDraft();
                    if(fresh instanceof QuizDraft){
                        QuizDraft q=(QuizDraft)fresh;
                        check(q.items.stream().allMatch(i->!i.question.isEmpty()&&i.answer==-1&&Arrays.stream(i.choices).allMatch(String::isEmpty)),"no fabricated choices or answers");
                        check(q.items.get(0).question.startsWith(lang.equals("Filipino")?"Alin":"Which"),"localized stems");
                    }else if(fresh instanceof WorksheetDraft){
                        WorksheetDraft w=(WorksheetDraft)fresh;
                        check(w.items.stream().allMatch(i->!i.activity.isEmpty()&&i.answer.isEmpty()),"no fabricated expected answers");
                        check(w.instructions.startsWith(lang.equals("Filipino")?"Sagutin":"Complete"),"localized instructions");
                    }else if(fresh instanceof ReviewerDraft){
                        ReviewerDraft r=(ReviewerDraft)fresh;
                        check(r.items.stream().allMatch(i->i.concept.contains("Water cycle")&&i.explanation.isEmpty()),"no fabricated explanation");
                        check(r.items.get(0).concept.startsWith(lang.equals("Filipino")?"Kahulugan":"Meaning"),"localized concept heading");
                    }else if(fresh instanceof RubricDraft){
                        RubricDraft r=(RubricDraft)fresh;
                        check(r.criteria.stream().allMatch(c->!c.name.isEmpty()&&Arrays.stream(c.descriptors).allMatch(String::isEmpty)),"no fabricated descriptors");
                        check(r.levels[0].equals(lang.equals("Filipino")?"Napakahusay":"Excellent")&&r.maximumScore()==count*4,"localized levels and score");
                    }else if(fresh instanceof LessonDraft){
                        LessonDraft l=(LessonDraft)fresh;
                        check(l.gradeLevel.equals("Grade 6")&&l.subject.equals("Science")&&l.format.equals("DLL"),"explicit lesson selections");
                        check(l.section(0).isEmpty()&&l.materials.equals(java.util.List.of("")),"no fabricated competency or materials");
                        check(l.section(2).equals("Mixed readiness; use picture cards."),"teacher-supplied context");
                        check(l.objectives.size()==2&&!l.section(11).isEmpty(),"lesson scaffold");
                    }
                }
            }
        }
        reject(()->create("unknown","Topic","English",2));
        reject(()->create(null,"Topic","English",2));
        reject(()->create("assessment","Topic","French",2));
        reject(()->create("assessment","  \u00a0","English",2));
        reject(()->create("assessment","X".repeat(121),"English",2));
        reject(()->create("assessment","a\u0000b","English",2));
        reject(()->create("assessment","a\nb","English",2));
        reject(()->create("assessment","bad\ud800","English",2));
        reject(()->create("assessment","Topic","English",0));
        reject(()->create("assessment","Topic","English",5));
        reject(()->create("rubric","Topic","English",1));
        reject(()->create("lesson","Topic","English",11));
        reject(()->OfflineTemplates.create("lesson","Topic","English",12,"Grade 9","Science","DLL",""));
        reject(()->OfflineTemplates.create("lesson","Topic","English",12,"Grade 4","Science","DLL","x".repeat(501)));
        check(create("rubric","X".repeat(120),"English",4).newDraft().getTitle().length()==120,"bounded title");
        LessonDraft noContext=(LessonDraft)OfflineTemplates.create("lesson","Topic","English",12,"Grade 4","Science","ILAW","").newDraft();
        check(noContext.section(2).isEmpty()&&noContext.format.equals("ILAW"),"optional blank context, ILAW");
        QuizDraft prior=new QuizDraft();prior.title="Reviewed old draft";prior.items.get(0).question="Teacher question";
        prior.items.get(0).choices[0]="One";prior.items.get(0).choices[1]="Two";prior.items.get(0).choices[2]="Three";prior.items.get(0).choices[3]="Four";prior.items.get(0).answer=1;
        ReviewGate gate=new ReviewGate();gate.approve(prior);byte[] before=prior.encode();
        OfflineTemplates.Proposal proposal=create("assessment","New topic","Filipino",3);
        check(gate.authorized(prior)&&Arrays.equals(prior.encode(),before),"opening/previewing does not affect reviewed draft");
        reject(()->create("assessment","","English",3));check(gate.authorized(prior),"invalid proposal retains prior authorization");
        TeachingDraft applied=proposal.newDraft();check(!gate.authorized(applied),"replacement not reviewed");
        check(Arrays.equals(prior.encode(),before),"old draft unchanged");
        QuizDraft filled=(QuizDraft)applied;
        for(QuizDraft.Item i:filled.items){i.choices[0]="One";i.choices[1]="Two";i.choices[2]="Three";i.choices[3]="Four";i.answer=0;}
        gate.approve(filled);check(gate.authorized(filled),"explicit review after filling");
        check(!new String(gate.export(filled,false),java.nio.charset.StandardCharsets.UTF_8).contains("Susi sa Pagwawasto"),"completed student copy still isolated");
        if(args.length==1){
            java.nio.file.Path dir=java.nio.file.Path.of(args[0]);java.nio.file.Files.createDirectories(dir);
            for(String kind:new String[]{"assessment","worksheet","reviewer","rubric","lesson"})for(String lang:new String[]{"English","Filipino"}){
                byte[] bytes=create(kind,"Synthetic topic",lang,kind.equals("lesson")?12:2).newDraft().encode();
                java.nio.file.Files.write(dir.resolve("template-"+kind+"-"+lang+".json"),bytes);
            }
        }
        System.out.println("PASS OfflineTemplateContract "+checks+" checks");
    }
}
