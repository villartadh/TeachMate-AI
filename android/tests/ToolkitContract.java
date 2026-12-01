package org.teachmate.offline;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Comparator;

public final class ToolkitContract {
    private static int checks;
    private static void check(boolean value,String label){if(!value)throw new AssertionError(label);checks++;}
    private interface Action{void run() throws Exception;}
    private static void reject(Action action,String label)throws Exception{
        try{action.run();}catch(IllegalArgumentException|IllegalStateException|java.io.IOException expected){checks++;return;}
        throw new AssertionError("Accepted "+label);
    }
    private static byte[] bytes(String s){return s.getBytes(StandardCharsets.UTF_8);}
    private static byte[] version(byte[] b,int v){
        byte[] copy=b.clone();ByteBuffer.wrap(copy).putInt(17,v);
        System.arraycopy(DraftLibrary.sha256(copy,copy.length-32),0,copy,copy.length-32,32);return copy;
    }
    private static ReviewerDraft reviewer(){
        ReviewerDraft d=new ReviewerDraft();d.title="  Reviewer 🌟 ";d.overview="  Review concepts. ";
        d.items.get(0).concept="  First concept ";d.items.get(0).explanation=" First explanation ";
        d.addBlankItem();d.items.get(1).concept="Second concept";d.items.get(1).explanation="Second explanation";
        return d;
    }
    private static RubricDraft rubric(){
        RubricDraft d=new RubricDraft();d.title="  Rubric 🌟 ";d.instructions="  Assess work. ";
        for(int i=0;i<2;i++){d.criteria.get(i).name=" Criterion "+(i+1)+" ";for(int j=0;j<4;j++)d.criteria.get(i).descriptors[j]=" Descriptor "+(i+1)+"-"+(4-j)+" ";}
        return d;
    }
    private static String repeated(int count){char[] a=new char[count];Arrays.fill(a,'x');return new String(a);}
    private static String text(byte[] b){return new String(b,StandardCharsets.UTF_8);}
    public static void main(String[] args)throws Exception{
        if(args.length>0){
            TeachingDraft d=TeachingDraft.decode(Files.readAllBytes(Paths.get(args[1])));
            if("roundtrip".equals(args[0]))System.out.write(d.encode());
            else if("validate".equals(args[0]))System.out.print(d.reviewProblem()==null?"valid":"invalid");
            else if("export".equals(args[0])){ReviewGate gate=new ReviewGate();gate.approve(d);System.out.write(gate.export(d,false));}
            else throw new IllegalArgumentException("Unknown command");
            return;
        }
        ReviewerDraft r=reviewer();RubricDraft u=rubric();
        check(r.reviewProblem()==null,"reviewer ready");check(u.reviewProblem()==null,"rubric ready");
        check(new ReviewerDraft().reviewProblem()!=null,"blank reviewer");
        check(new RubricDraft().reviewProblem()!=null,"blank rubric");
        check(new RubricDraft().minItems()==2&&u.maxItems()==8&&u.maximumScore()==8,"rubric bounds and equal weight");
        for(TeachingDraft d:new TeachingDraft[]{r,u,new ReviewerDraft(),new RubricDraft()}){
            byte[] raw=d.encode();check(Arrays.equals(raw,TeachingDraft.decode(raw).encode()),"exact codec");
            reject(()->TeachingDraft.decode(bytes(text(raw).replace("\"schemaVersion\":1","\"schemaVersion\":2"))),"bad schema");
            reject(()->TeachingDraft.decode(bytes(text(raw).replace("\"language\":","\"reviewed\":true,\"language\":"))),"approval injection");
            reject(()->TeachingDraft.decode(bytes(text(raw).replace("\"English\"","\"Spanish\""))),"bad language");
        }
        reject(()->ReviewerDraft.decode(u.encode()),"cross type reviewer");
        reject(()->RubricDraft.decode(r.encode()),"cross type rubric");
        r.items.get(1).concept="ＦＩＲＳＴ\u3000concept";
        check(r.reviewProblem()!=null,"reviewer duplicate");check(ReviewerDraft.decode(r.encode()).itemCount()==2,"duplicate recoverable");
        r.items.get(1).concept="Second concept";r.overview="\u00a0";check(r.reviewProblem()!=null,"blank overview");r.overview="Review concepts.";
        r.items.get(1).explanation="";check(r.reviewProblem()!=null,"blank explanation");r.items.get(1).explanation="Second explanation";
        ReviewerDraft limit=reviewer();while(limit.itemCount()<50)limit.addBlankItem();
        check(ReviewerDraft.decode(limit.encode()).itemCount()==50,"50 concepts");
        limit.addBlankItem();reject(limit::encode,"51 concepts");
        limit.removeItem(50);limit.title=repeated(4001);reject(limit::encode,"oversize reviewer title");
        u.criteria.get(1).name="ＣＲＩＴＥＲＩＯＮ 1";check(u.reviewProblem()!=null,"duplicate criteria");u.criteria.get(1).name="Criterion 2";
        u.levels[1]="ＥＸＣＥＬＬＥＮＴ";check(u.reviewProblem()!=null,"duplicate labels");u.levels[1]="Proficient";
        u.criteria.get(1).descriptors[1]=u.criteria.get(1).descriptors[0];check(u.reviewProblem()!=null,"duplicate descriptors");
        u.criteria.get(1).descriptors[1]="Descriptor 2-3";
        u.instructions="Illegal\u0000control";check(u.reviewProblem()!=null,"illegal XML control");u.instructions="Assess work.";
        u.title=repeated(160);check(RubricDraft.decode(u.encode()).title.length()==160,"max title");
        u.title=repeated(161);reject(u::encode,"oversize rubric title");u.title="Rubric";
        u.levels[0]=repeated(41);reject(u::encode,"oversize level");u.levels[0]="Excellent";
        u.criteria.get(0).descriptors[0]=repeated(301);reject(u::encode,"oversize descriptor");u.criteria.get(0).descriptors[0]="Descriptor 1-4";
        u.criteria.get(0).name=repeated(121);reject(u::encode,"oversize criterion name");u.criteria.get(0).name="Criterion 1";
        u.instructions=repeated(601);reject(u::encode,"oversize instructions");u.instructions="Assess work.";
        RubricDraft max=rubric();while(max.itemCount()<8)max.addBlankItem();
        check(RubricDraft.decode(max.encode()).maximumScore()==32,"eight criteria");
        max.addBlankItem();reject(max::encode,"nine criteria");while(max.itemCount()>1)max.removeItem(max.itemCount()-1);reject(max::encode,"one criterion");
        ReviewGate gate=new ReviewGate();
        for(TeachingDraft d:new TeachingDraft[]{r,u}){
            reject(()->gate.export(d,false),"unreviewed");gate.approve(d);
            check(Arrays.equals(gate.export(d,false),gate.export(d,true)),"single classroom document");
            check(!gate.authorized(TeachingDraft.decode(d.encode())),"reopen clears approval");
            gate.approve(d);d.setLanguage("Filipino");check(!gate.authorized(d),"language edit resets approval");
        }
        gate.approve(r);check(text(gate.export(r,false)).equals("Reviewer 🌟\nReview concepts.\n\n1. First concept\nFirst explanation\n\n2. Second concept\nSecond explanation\n"),"reviewer exact text");
        r.items.get(0).explanation="Changed";check(!gate.authorized(r),"explanation edit");
        gate.approve(u);String out=text(gate.export(u,false));
        check(out.contains("Kabuuang iskor: ____ / 8")&&out.contains("4 Puntos | Excellent | Descriptor 1-4")&&out.contains("Iskor: ____ / 4"),"localized score fields");
        u.criteria.get(0).descriptors[0]="Changed";check(!gate.authorized(u),"descriptor edit");
        DraftLibrary one=new DraftLibrary().append(new QuizDraft()),two=one.append(new WorksheetDraft()),three=two.append(r).append(u);
        check(one.formatVersion()==1&&two.formatVersion()==2&&three.formatVersion()==3,"three canonical versions");
        check(Arrays.equals(three.encode(),DraftLibrary.decode(three.encode()).encode()),"v3 exact");
        check(three.openDraft(0) instanceof RubricDraft&&three.openDraft(1) instanceof ReviewerDraft,"v3 order");
        check(Arrays.equals(three.remove(0).remove(0).encode(),two.encode()),"downgrade exact v2");
        check(Arrays.equals(two.remove(0).encode(),one.encode()),"downgrade exact v1");
        reject(()->DraftLibrary.decode(version(three.encode(),2)),"v3 forged v2");
        reject(()->DraftLibrary.decode(version(three.encode(),1)),"v3 forged v1");
        reject(()->DraftLibrary.decode(version(two.encode(),3)),"noncanonical v3");
        DraftLibrary incomplete=three.append(new ReviewerDraft()).append(new RubricDraft());
        check(incomplete.openDraft(0).reviewProblem()!=null&&incomplete.openDraft(1).reviewProblem()!=null,"recover incomplete new tools");
        java.io.File dir=Files.createTempDirectory("toolkit-library").toFile();
        try{
            LibraryStore store=new LibraryStore(dir);store.replace(store.inspect(),two);LibraryStore.Current previous=store.inspect();
            store.append(r);store.append(u);check(Arrays.equals(three.encode(),new LibraryStore(dir).inspect().library.encode()),"v3 persists");
            reject(()->store.replace(previous,two),"stale replacement");
            store.replace(store.inspect(),one);check(Arrays.equals(store.inspect().library.encode(),one.encode()),"v1 restore");
            store.replace(store.inspect(),three);check(Arrays.equals(store.inspect().library.encode(),three.encode()),"v3 restore");
        }finally{try(java.util.stream.Stream<java.nio.file.Path> p=Files.walk(dir.toPath())){p.sorted(Comparator.reverseOrder()).forEach(x->{try{Files.delete(x);}catch(java.io.IOException e){throw new RuntimeException(e);}});}}
        System.out.println("PASS "+checks+" reviewer, rubric and v3 library contracts");
    }
}
