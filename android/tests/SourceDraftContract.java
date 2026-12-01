package org.teachmate.offline;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class SourceDraftContract {
    static int checks;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    static void reject(Runnable action){try{action.run();}catch(IllegalArgumentException|IllegalStateException expected){checks++;return;}throw new AssertionError("Expected refusal");}
    static final String[] TERMS={"Water","Air","Soil","Sunlight","Roots","Leaves","Seeds","Stems"};
    static final String[] FACTS={"A liquid used by living things.","A mixture of gases.","Material that supports many plants.","Light from the sun.","Parts that anchor plants.","Parts that may capture light.","Structures from which plants may grow.","Parts that support leaves."};
    static String source(int n){StringBuilder s=new StringBuilder();for(int i=0;i<n;i++){if(i>0)s.append('\n');s.append(TERMS[i]).append(" | ").append(FACTS[i]);}return s.toString();}
    static DraftProposal create(String kind,String lang,int n){return SourceDrafts.create(kind,"Synthetic source "+kind,lang,source(n),"Grade 6","Science","DLL","Mixed readiness.");}
    public static void main(String[] args)throws Exception{
        for(String kind:new String[]{"assessment","worksheet","reviewer","rubric","lesson"})for(String lang:new String[]{"English","Filipino"})
            for(int n=SourceDrafts.minimum(kind);n<=SourceDrafts.MAX_ROWS;n++){
                DraftProposal p=create(kind,lang,n);TeachingDraft d=p.newDraft();
                check(p.sourceBased()&&p.sourceRows()==n,"source boundary");check(d.kind().equals(kind)&&d.getLanguage().equals(lang),"kind/language");
                check(d.itemCount()==(kind.equals("lesson")?12:n),"count");check(p.preview().contains("Teacher source rows used: "+n),"preview provenance");
                byte[] encoded=d.encode();check(Arrays.equals(encoded,create(kind,lang,n).newDraft().encode()),"deterministic");
                check(Arrays.equals(encoded,TeachingDraft.decode(encoded).encode()),"canonical schema");
                ReviewGate gate=new ReviewGate();reject(()->gate.export(d,false));reject(()->gate.prepareDocx(d,true));reject(()->gate.preparePdf(d,false));
                if(d instanceof QuizDraft){
                    QuizDraft q=(QuizDraft)d;Set<Integer> keys=new HashSet<>();
                    for(int i=0;i<n;i++){
                        QuizDraft.Item item=q.items.get(i);
                        check(item.question.contains(TERMS[i]),"question term");
                        check(item.answer==i%4&&item.choices[item.answer].equals(FACTS[i]),"literal proposed answer");
                        keys.add(item.answer);check(new HashSet<>(Arrays.asList(item.choices)).size()==4,"distinct choices");
                        for(String choice:item.choices)check(Arrays.asList(Arrays.copyOf(FACTS,n)).contains(choice),"no fabricated alternatives");
                    }
                    check(keys.size()==4,"balanced key positions");check(p.preview().contains("Correct answer: A"),"private key preview");
                    check(q.reviewProblem()==null,"structurally valid quiz");
                    gate.approve(d);String student=new String(gate.export(d,false),StandardCharsets.UTF_8);
                    String teacher=new String(gate.export(d,true),StandardCharsets.UTF_8);
                    String heading=lang.equals("Filipino")?"Susi sa Pagwawasto":"Answer Key";
                    check(!student.contains(heading)&&teacher.contains(heading),"answer key isolation");
                }else if(d instanceof WorksheetDraft){
                    WorksheetDraft w=(WorksheetDraft)d;
                    for(int i=0;i<n;i++)check(w.items.get(i).activity.contains(TERMS[i])&&w.items.get(i).answer.equals(FACTS[i]),"exact source answer");
                    check(d.reviewProblem()==null,"structural worksheet");
                    gate.approve(d);check(!new String(gate.export(d,false),StandardCharsets.UTF_8).contains(FACTS[0]),"worksheet answers private");
                    check(new String(gate.export(d,true),StandardCharsets.UTF_8).contains(FACTS[0]),"worksheet teacher answer");
                }else if(d instanceof ReviewerDraft){
                    ReviewerDraft r=(ReviewerDraft)d;
                    for(int i=0;i<n;i++)check(r.items.get(i).concept.equals(TERMS[i])&&r.items.get(i).explanation.equals(FACTS[i]),"exact source reviewer");
                    check(d.reviewProblem()==null,"structural reviewer");gate.approve(d);
                }else if(d instanceof RubricDraft){
                    RubricDraft r=(RubricDraft)d;
                    for(int i=0;i<n;i++){
                        check(r.criteria.get(i).name.equals(TERMS[i])&&r.criteria.get(i).descriptors[0].equals(FACTS[i]),"supplied top descriptor");
                        check(Arrays.equals(Arrays.copyOfRange(r.criteria.get(i).descriptors,1,4),new String[]{"","",""}),"missing levels not fabricated");
                    }
                    check(d.reviewProblem()!=null,"rubric not ready");reject(()->gate.approve(d));
                }else{
                    LessonDraft l=(LessonDraft)d;check(l.gradeLevel.equals("Grade 6")&&l.subject.equals("Science")&&l.format.equals("DLL"),"lesson metadata");
                    check(l.section(0).isEmpty()&&l.materials.equals(java.util.List.of("")),"competency and materials remain blank");
                    check(l.section(2).equals("Mixed readiness.")&&l.objectives.size()==n,"context plus objectives");
                    for(int i=0;i<n;i++)check(l.section(5).contains(TERMS[i]+": "+FACTS[i])&&l.objectives.get(i).contains(TERMS[i]),"exact facts and related objectives");
                    reject(()->gate.approve(d));
                }
                d.setTitle("mutated independently");check(Arrays.equals(encoded,p.newDraft().encode()),"immutable proposal");
                check(!gate.authorized(p.newDraft()),"new instance never reviewed");
            }
        reject(()->create("assessment","English",3));reject(()->create("rubric","English",1));
        reject(()->create("unknown","English",2));reject(()->create("reviewer","French",2));
        for(String invalid:new String[]{"","Term","Term | "," | Fact","a|b|c","A|x\na|y","Ａ|x\nA|y","a|same\nb| SAME ","a|x\u0000","a|x\u202eb","x".repeat(101)+"|a","a|"+"x".repeat(281),source(8)+"\nNinth|New","x".repeat(4001)})
            reject(()->SourceDrafts.create("reviewer","Topic","English",invalid,"","","",""));
        DraftProposal trim=SourceDrafts.create("reviewer"," Topic ","English","\n Term | Fact \r\n\nSecond | Value\n","","","","");
        ReviewerDraft normalized=(ReviewerDraft)trim.newDraft();check(normalized.items.size()==2&&normalized.items.get(0).concept.equals("Term")&&normalized.items.get(0).explanation.equals("Fact"),"trimmed and CRLF");
        QuizDraft prior=(QuizDraft)create("assessment","English",4).newDraft();ReviewGate reviewed=new ReviewGate();reviewed.approve(prior);
        byte[] old=prior.encode();DraftProposal candidate=create("assessment","Filipino",4);
        reject(()->create("assessment","English",1));check(reviewed.authorized(prior)&&Arrays.equals(old,prior.encode()),"failed generation retains review and bytes");
        candidate.preview();check(reviewed.authorized(prior),"preview does not revoke prior review");check(!reviewed.authorized(candidate.newDraft()),"apply different instance must review");
        if(args.length==1){
            Path dir=Path.of(args[0]);Files.createDirectories(dir);
            for(String kind:new String[]{"assessment","worksheet","reviewer","rubric","lesson"})for(String lang:new String[]{"English","Filipino"})
                Files.write(dir.resolve("source-"+kind+"-"+lang+".json"),create(kind,lang,4).newDraft().encode());
        }
        System.out.println("PASS SourceDraftContract "+checks+" checks");
    }
}
