package org.teachmate.offline;

import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Map;
import java.util.zip.ZipInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

public final class LessonContract {
    private static int checks;
    static void check(boolean yes,String name){if(!yes)throw new AssertionError(name);checks++;}
    static void reject(Runnable r,String name){try{r.run();}catch(IllegalArgumentException|IllegalStateException e){checks++;return;}throw new AssertionError("Accepted "+name);}
    static String utf(byte[] bytes){return new String(bytes,StandardCharsets.UTF_8);}
    static byte[] bytes(String s){return s.getBytes(StandardCharsets.UTF_8);}
    static LessonDraft read(byte[] b){return (LessonDraft)TeachingDraft.decode(b);}
    static LessonDraft sample(){
        LessonDraft d=new LessonDraft();d.topic="Synthetic lesson: Water & Life";d.gradeLevel="Grade 6";d.subject="Science";d.format="DLL";
        for(int i=0;i<d.itemCount();i++)if(LessonDraft.isList(i)){
            d.entries(i).set(0,"List item "+i+" — first");d.entries(i).add("List item "+i+" — second\ncontinued");
        }else d.setSection(i,"Section "+i+" content <literal> & evidence.");
        return d;
    }
    static byte[] version(byte[] raw,int version){
        byte[] b=raw.clone();ByteBuffer.wrap(b).putInt("TEACHMATE-LIBRARY".length(),version);
        System.arraycopy(DraftLibrary.sha256(b,b.length-32),0,b,b.length-32,32);return b;
    }
    static String docXml(byte[] b)throws Exception{
        try(ZipInputStream z=new ZipInputStream(new ByteArrayInputStream(b))){
            for(java.util.zip.ZipEntry entry;(entry=z.getNextEntry())!=null;)if(entry.getName().equals("word/document.xml")){
                ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] block=new byte[8192];for(int n;(n=z.read(block))!=-1;)out.write(block,0,n);return utf(out.toByteArray());
            }
        }
        throw new AssertionError("missing document XML");
    }
    public static void main(String[] args)throws Exception {
        if(args.length==2){
            byte[] b=Files.readAllBytes(Paths.get(args[1]));
            if(args[0].equals("import"))System.out.print(utf(LessonInterchange.importBackup(b,"Filipino").encode()));
            else if(args[0].equals("bulk-import")){
                LessonInterchange.Merge merge=LessonInterchange.previewMerge(new DraftLibrary(),b,"Filipino");
                System.out.print(utf(LessonInterchange.exportLibrary(merge.candidate)));
            }
            else if(args[0].equals("export"))System.out.print(utf(LessonInterchange.exportBackup(read(b))));
            else if(args[0].equals("validate"))System.out.print(read(b).reviewProblem()==null?"valid":"invalid");
            else if(args[0].equals("roundtrip"))System.out.print(utf(read(b).encode()));
            else if(args[0].equals("docx"))System.out.write(DocxExport.generate(read(b),false));
            else throw new AssertionError("unknown command");return;
        }
        LessonDraft empty=new LessonDraft(),d=sample();
        check(empty.itemCount()==12&&empty.minItems()==12&&empty.maxItems()==12,"fixed sections");
        check(Arrays.equals(empty.encode(),read(empty.encode()).encode()),"incomplete recovery");
        check(empty.reviewProblem()!=null,"incomplete review refused");
        reject(empty::addBlankItem,"add fixed section");reject(()->empty.removeItem(0),"remove fixed section");
        check(Arrays.equals(d.encode(),read(d.encode()).encode()),"canonical lesson round trip");
        String json=utf(d.encode());
        for(String[] r:new String[][]{{"\"kind\":\"lesson\"","\"kind\":\"unknown\""},{"\"schemaVersion\":1","\"schemaVersion\":2"},{"\"gradeLevel\":\"Grade 6\"","\"gradeLevel\":\"Grade 7\""},{"\"subject\":\"Science\"","\"subject\":\"History\""},{"\"format\":\"DLL\"","\"format\":\"Other\""},{"\"learningCompetency\":","\"unknown\":"},{"\"plan\":{","\"plan\":{\"reviewed\":1,"},{"\"topic\":","\"topic\":\"duplicate\",\"topic\":"},{"\"objectives\":[","\"objectives\":{\"x\":["}}){
            reject(()->read(bytes(json.replace(r[0],r[1]))),"bad native "+r[0]);
        }
        for(int i=0;i<12;i++){
            LessonDraft bad=sample();if(LessonDraft.isList(i))bad.entries(i).set(0," \t");else bad.setSection(i," ");
            check(bad.reviewProblem()!=null,"all twelve required "+i);
        }
        LessonDraft limits=sample();
        limits.setSection(0,repeat("x",2000));limits.setSection(5,repeat("é",8000));
        limits.objectives.clear();for(int i=0;i<20;i++)limits.objectives.add(repeat("a",2000));
        check(Arrays.equals(limits.encode(),read(limits.encode()).encode()),"boundary text/list lengths");
        check(limits.reviewProblem()==null,"max inputs valid");
        limits.setSection(0,repeat("x",2001));reject(limits::encode,"long competency");
        limits.setSection(0,"competency");limits.setSection(5,repeat("x",8001));reject(limits::encode,"long section");
        limits.setSection(5,"activity");limits.objectives.add("extra");reject(limits::encode,"21 entries");
        limits.objectives.remove(20);limits.objectives.set(0,repeat("x",2001));reject(limits::encode,"long entry");
        limits.objectives.clear();reject(limits::encode,"empty list");
        LessonDraft invalid=sample();invalid.topic="\ud800";reject(invalid::encode,"invalid Unicode");
        ReviewGate gate=new ReviewGate();
        reject(()->gate.export(d,false),"unreviewed lesson text");reject(()->gate.exportDocx(d,false),"unreviewed lesson Word");
        reject(()->gate.approve(empty),"incomplete approval");
        gate.approve(d);String text=utf(gate.export(d,false));byte[] word=gate.exportDocx(d,false);
        check(text.startsWith(d.topic+"\nGrade 6 · Science · DLL"),"metadata");
        for(String label:LessonDraft.EN)check(text.contains("\n"+label+"\n"),"text section "+label);
        String xml=docXml(word);
        for(String label:LessonDraft.EN)check(xml.contains(label),"Word section "+label);
        check(xml.contains("&lt;literal&gt; &amp; evidence."),"escaped content");
        check(xml.contains("<w:br/>"),"multiline entry");
        check(!xml.contains("Answer Key")&&!xml.contains("schemaVersion"),"no private envelope/answer key");
        check(Arrays.equals(word,gate.exportDocx(d,true)),"teacher-only plan single format");
        check(!gate.authorized(read(d.encode())),"even exact reopened object relocks");
        gate.approve(d);d.format="ILAW";check(!gate.authorized(d),"metadata edit relocks");
        gate.approve(d);d.objectives.add("New objective");check(!gate.authorized(d),"list edit relocks");
        gate.approve(d);java.util.function.Supplier<byte[]> frozen=gate.prepareDocx(d,false);
        d.topic="Changed";check(docXml(frozen.get()).contains("Water &amp; Life")&&!gate.authorized(d),"frozen reviewed Word");
        d.topic="Synthetic lesson: Water & Life";d.format="DLL";d.objectives.remove(d.objectives.size()-1);d.language="Filipino";gate.approve(d);
        check(utf(gate.export(d,false)).contains("Mga Layunin"),"Filipino text");
        check(docXml(gate.exportDocx(d,false)).contains("Mga Layunin"),"Filipino Word");
        if(args.length==1){Files.createDirectories(Paths.get(args[0]));Files.write(Paths.get(args[0],"lesson-filipino.docx"),gate.exportDocx(d,false));d.language="English";gate.approve(d);Files.write(Paths.get(args[0],"lesson-english.docx"),gate.exportDocx(d,false));}
        byte[] backup=LessonInterchange.exportBackup(d);
        LessonDraft imported=LessonInterchange.importBackup(backup,d.language);
        check(Arrays.equals(d.encode(),imported.encode()),"desktop transfer exact native fields");
        Map<?,?> b=(Map<?,?>)QuizDraft.parseJson(backup),b2=(Map<?,?>)QuizDraft.parseJson(LessonInterchange.exportBackup(d));
        Map<?,?> r=(Map<?,?>)((java.util.List<?>)b.get("lessons")).get(0),r2=(Map<?,?>)((java.util.List<?>)b2.get("lessons")).get(0);
        check(r.get("id").equals(r2.get("id")),"stable desktop identity");
        d.topic="New topic";check(!utf(LessonInterchange.exportBackup(d)).contains((String)r.get("id")),"edited transfer new identity");
        check(!gate.authorized(imported),"desktop import review reset");
        reject(()->LessonInterchange.exportBackup(empty),"empty transfer topic");
        empty.topic="Unfinished";check(LessonInterchange.importBackup(LessonInterchange.exportBackup(empty),"English").reviewProblem()!=null,"incomplete private transfer");
        reject(()->LessonInterchange.importBackup(bytes("{\"schemaVersion\":1,\"lessons\":[]}"),"English"),"empty desktop backup");
        String record=utf(backup).substring(utf(backup).indexOf('[')+1,utf(backup).length()-2);
        reject(()->LessonInterchange.importBackup(bytes("{\"schemaVersion\":1,\"lessons\":["+record+","+record+"]}"),"English"),"multi-lesson refusal");
        reject(()->LessonInterchange.importBackup(bytes(utf(backup).replace((String)r.get("createdAt"),"not-a-date")),"English"),"timestamp refusal");
        reject(()->LessonInterchange.importBackup(bytes(utf(backup).replace("\"schemaVersion\":1","\"schemaVersion\":2")),"English"),"future desktop version");
        LessonDraft first=sample(),second=sample();second.topic="Second";
        DraftLibrary original=new DraftLibrary().append(new QuizDraft()).append(first);
        DraftLibrary source=new DraftLibrary().append(first).append(second).append(first);
        byte[] bulk=LessonInterchange.exportLibrary(source);
        LessonInterchange.Merge merge=LessonInterchange.previewMerge(original,bulk,"English");
        check(merge.total==2&&merge.added==1&&merge.candidate.size()==3,"bulk unique merge preserves quiz and prior lesson");
        check(merge.candidate.openDraft(0).getTitle().equals("Second"),"new lesson first");
        check(LessonInterchange.previewMerge(merge.candidate,bulk,"English").added==0,"repeat merge idempotent");
        check(original.size()==2,"preview immutable");
        DraftLibrary full=new DraftLibrary();
        for(int i=0;i<DraftLibrary.MAX_ENTRIES;i++)full=full.append(new QuizDraft());
        final DraftLibrary capacity=full;
        reject(()->LessonInterchange.previewMerge(capacity,bulk,"English"),"capacity refusal atomic");
        String duplicate=record+","+record;
        reject(()->LessonInterchange.previewMerge(original,bytes("{\"schemaVersion\":1,\"lessons\":["+duplicate+"]}"),"English"),"duplicate incoming ID refusal");
        check(LessonInterchange.previewMerge(original,LessonInterchange.exportLibrary(new DraftLibrary()),"English").added==0,"empty bulk no-op");

        DraftLibrary old=new DraftLibrary().append(new QuizDraft()).append(new WorksheetDraft()).append(new ReviewerDraft()).append(new RubricDraft());
        DraftLibrary four=old.append(empty).append(d);
        check(four.formatVersion()==4&&four.size()==6,"mixed version 4");
        check(Arrays.equals(four.encode(),DraftLibrary.decode(four.encode()).encode()),"v4 round trip");
        check(Arrays.equals(old.encode(),four.remove(0).remove(0).encode()),"remove lessons canonical v3 byte identical");
        reject(()->DraftLibrary.decode(version(four.encode(),3)),"forged v3");
        reject(()->DraftLibrary.decode(version(old.encode(),4)),"noncanonical v4");
        System.out.println("PASS "+checks+" native lesson, review, Word, desktop transfer and v4 library checks");
    }
    static String repeat(String text,int n){StringBuilder b=new StringBuilder();for(int i=0;i<n;i++)b.append(text);return b.toString();}
}
