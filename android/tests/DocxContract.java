package org.teachmate.offline;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;

public final class DocxContract {
    private static int checks;
    private static final String W="http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    private static final String[] PARTS={"[Content_Types].xml","_rels/.rels","word/document.xml","word/styles.xml","word/_rels/document.xml.rels"};
    private static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);checks++;}
    private interface Action{void run()throws Exception;}
    private static void reject(Action action,String what)throws Exception{
        try{action.run();}catch(IllegalArgumentException|IllegalStateException expected){checks++;return;}
        throw new AssertionError("Accepted "+what);
    }
    private static Map<String,byte[]> parts(byte[] data)throws Exception {
        Map<String,byte[]> result=new LinkedHashMap<>();
        try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(data))){
            for(ZipEntry next;(next=zip.getNextEntry())!=null;){
                ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] block=new byte[4096];
                for(int n;(n=zip.read(block))!=-1;)out.write(block,0,n);
                check(!result.containsKey(next.getName()),"unique ZIP parts");
                result.put(next.getName(),out.toByteArray());zip.closeEntry();
            }
        }
        check(Arrays.equals(result.keySet().toArray(new String[0]),PARTS),"exact closed package inventory");
        for(byte[] value:result.values())parse(value);
        check(result.values().stream().noneMatch(x->new String(x,StandardCharsets.UTF_8).contains("TargetMode=\"External\"")),"no external links");
        return result;
    }
    private static Document parse(byte[] data)throws Exception{
        DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();f.setNamespaceAware(true);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        f.setFeature("http://xml.org/sax/features/external-general-entities",false);
        f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);
        return f.newDocumentBuilder().parse(new ByteArrayInputStream(data));
    }
    private static String all(Map<String,byte[]> parts){
        StringBuilder b=new StringBuilder();for(byte[] p:parts.values())b.append(new String(p,StandardCharsets.UTF_8));return b.toString();
    }
    private static String documentText(Map<String,byte[]> parts)throws Exception {
        return parse(parts.get("word/document.xml")).getDocumentElement().getTextContent();
    }
    private static byte[] make(TeachingDraft d, boolean key,Path dest,String filename)throws Exception {
        ReviewGate gate=new ReviewGate();reject(()->gate.exportDocx(d,key),"unreviewed Word");
        gate.approve(d);byte[] bytes=gate.exportDocx(d,key);
        check(Arrays.equals(bytes,gate.exportDocx(d,key)),"repeat exact Word bytes in same runtime");
        if(dest!=null)Files.write(dest.resolve(filename),bytes);
        return bytes;
    }
    public static void main(String[] args)throws Exception {
        Path dest=args.length==1?Paths.get(args[0]):null;if(dest!=null)Files.createDirectories(dest);
        QuizDraft q=new QuizDraft();q.title="Quiz & <Science>";q.items.get(0).question="Which element?";q.items.get(0).choices[0]="Oxygen";q.items.get(0).choices[1]="Hydrogen";q.items.get(0).choices[2]="Carbon";q.items.get(0).choices[3]="Nitrogen";q.items.get(0).answer=1;
        byte[] student=make(q,false,dest,"student-quiz.docx"),teacher=make(q,true,dest,"teacher-quiz.docx");
        Map<String,byte[]> qs=parts(student),qt=parts(teacher);
        check(documentText(qs).contains("Quiz & <Science>"),"ampersand and XML text preserved");
        check(!all(qs).contains("Answer Key")&&!all(qs).contains("AnswerHeading"),"no answer heading or style in quiz student");
        check(documentText(qt).contains("Answer Key1. B"),"quiz answer is marked only teacher");
        check(new String(qt.get("word/styles.xml"),StandardCharsets.UTF_8).contains("pageBreakBefore"),"teacher key starts new page");
        WorksheetDraft w=new WorksheetDraft();w.language="Filipino";w.title="Pagsasanay sa Filipino";w.instructions="Sagutin ang bawat gawain.";w.items.get(0).activity="Isulat ang halimbawa.";w.items.get(0).answer="PRIVATE <key> & sagot";
        Map<String,byte[]> ws=parts(make(w,false,dest,"student-worksheet.docx")),wt=parts(make(w,true,dest,"teacher-worksheet.docx"));
        check(!all(ws).contains("PRIVATE")&&!all(ws).contains("Susi sa Pagwawasto")&&!all(ws).contains("AnswerHeading"),"no private worksheet answer or key in any part");
        check(documentText(wt).contains("Susi sa Pagwawasto1. PRIVATE <key> & sagot"),"worksheet teacher key preserves text");
        check(documentText(ws).contains("Pangalan:")&&documentText(ws).contains("________________________________________"),"localized response field");
        ReviewerDraft r=new ReviewerDraft();r.title="Reviewer";r.overview="Overview\r\nSecond line\tTabbed";r.items.get(0).concept="A & B";r.items.get(0).explanation="Literal <w:p> and 🌟.";
        byte[] review=make(r,false,dest,"reviewer.docx");Map<String,byte[]> rp=parts(review);Document rd=parse(rp.get("word/document.xml"));
        check(rd.getElementsByTagNameNS(W,"br").getLength()==1&&rd.getElementsByTagNameNS(W,"tab").getLength()==1,"CRLF and tab encoded as Word elements");
        check(documentText(rp).contains("Literal <w:p> and 🌟."),"escaped markup and supplementary character");
        check(Arrays.equals(review,make(r,true,null,"")),"one reviewer copy");
        RubricDraft u=new RubricDraft();u.language="Filipino";u.title="Rubric na pangklase";u.instructions="Piliin ang angkop na antas.";
        u.levels[0]="Napakahusay";u.levels[1]="Mahusay";u.levels[2]="Umuunlad";u.levels[3]="Nagsisimula";
        for(int i=0;i<2;i++){u.criteria.get(i).name="Pamantayan "+(i+1);for(int j=0;j<4;j++)u.criteria.get(i).descriptors[j]="Paglalarawan "+(i+1)+"-"+(4-j);}
        byte[] rub=make(u,false,dest,"rubric.docx");Map<String,byte[]> up=parts(rub);Document ud=parse(up.get("word/document.xml"));
        check(ud.getElementsByTagNameNS(W,"tbl").getLength()==2,"one table per criterion");
        check(ud.getElementsByTagNameNS(W,"tr").getLength()==10&&ud.getElementsByTagNameNS(W,"tc").getLength()==30,"fixed five rows and three columns");
        check(ud.getElementsByTagNameNS(W,"tblHeader").getLength()==2,"repeated header rows");
        check(documentText(up).contains("PuntosAntasPaglalarawan4Napakahusay")&&documentText(up).contains("Kabuuang iskor: ____ / 8"),"localized fixed points and total");
        check(Arrays.equals(rub,make(u,true,null,"")),"one rubric copy");
        ReviewGate gate=new ReviewGate();gate.approve(q);
        java.util.function.Supplier<byte[]> frozen=gate.prepareDocx(q,false);q.title="Edited";
        reject(()->gate.exportDocx(q,false),"edit invalidates Word review");
        check(Arrays.equals(student,frozen.get()),"explicitly prepared output freezes exact approved bytes");
        gate.approve(q);reject(()->gate.exportDocx(TeachingDraft.decode(q.encode()),false),"reopened object requires review");
        reject(()->gate.approve(new ReviewerDraft()),"incomplete review required");
        r.items.get(0).explanation="Bad\u0000control";gate.approve(r);
        reject(()->gate.exportDocx(r,false),"invalid XML character refuses Word");
        check(gate.authorized(r)&&gate.export(r,false).length>0,"Word refusal preserves approved text path");
        w.items.get(0).answer="Bad\u0000private key";gate.approve(w);
        check(gate.exportDocx(w,false).length>0,"student Word doesn't read private answer");
        reject(()->gate.exportDocx(w,true),"invalid XML key refuses teacher Word");
        System.out.println("PASS "+checks+" Word package, review and privacy contracts");
    }
}
