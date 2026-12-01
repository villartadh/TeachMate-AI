package org.teachmate.offline;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable classroom-only projection of a reviewed private snapshot. */
final class PdfPlan {
    static final int TITLE=0, HEADING=1, BODY=2, INDENT=3;
    static final int MAX_CHARS=150000;
    static final class Block {
        final String text;
        final int style;
        final boolean newPage;
        Block(String text,int style,boolean newPage){this.text=text;this.style=style;this.newPage=newPage;}
    }
    final List<Block> blocks;
    final String filename;
    private PdfPlan(List<Block> blocks,String filename){
        this.blocks=Collections.unmodifiableList(new ArrayList<>(blocks));this.filename=filename;
    }
    static PdfPlan from(TeachingDraft d,boolean teacher){
        if(d.reviewProblem()!=null)throw new IllegalArgumentException("Review required");
        List<Block> b=new ArrayList<>();
        boolean fil="Filipino".equals(d.getLanguage()), paired=d instanceof QuizDraft||d instanceof WorksheetDraft;
        add(b,d.getTitle(),TITLE);
        if(paired) add(b,fil?"Pangalan: ____________________    Iskor: ______":"Name: ____________________    Score: ______",BODY);
        if(d instanceof QuizDraft){
            QuizDraft q=(QuizDraft)d;
            add(b,fil?"Piliin ang tamang sagot.":"Choose the correct answer.",BODY);
            for(int i=0;i<q.items.size();i++){
                QuizDraft.Item item=q.items.get(i);
                add(b,(i+1)+". "+trim(item.question),HEADING);
                for(int j=0;j<4;j++)add(b,"ABCD".charAt(j)+". "+trim(item.choices[j]),INDENT);
            }
            if(teacher){
                key(b,fil);
                for(int i=0;i<q.items.size();i++)add(b,(i+1)+". "+"ABCD".charAt(q.items.get(i).answer),BODY);
            }
        } else if(d instanceof WorksheetDraft){
            WorksheetDraft w=(WorksheetDraft)d;
            add(b,w.instructions,BODY);
            for(int i=0;i<w.items.size();i++){
                add(b,(i+1)+". "+trim(w.items.get(i).activity),HEADING);
                add(b,"________________________________________",BODY);
            }
            if(teacher){
                key(b,fil);
                for(int i=0;i<w.items.size();i++)add(b,(i+1)+". "+trim(w.items.get(i).answer),BODY);
            }
        } else if(d instanceof ReviewerDraft){
            ReviewerDraft r=(ReviewerDraft)d;add(b,r.overview,BODY);
            for(int i=0;i<r.items.size();i++){
                add(b,(i+1)+". "+trim(r.items.get(i).concept),HEADING);
                add(b,r.items.get(i).explanation,BODY);
            }
        } else if(d instanceof RubricDraft){
            RubricDraft r=(RubricDraft)d;
            add(b,fil?"Pangalan: ____________________":"Name: ____________________",BODY);
            add(b,r.instructions,BODY);
            for(int i=0;i<r.criteria.size();i++){
                RubricDraft.Criterion c=r.criteria.get(i);
                add(b,(fil?"Pamantayan ":"Criterion ")+(i+1)+": "+trim(c.name),HEADING);
                for(int j=0;j<4;j++)add(b,(4-j)+" "+(fil?"puntos":j==3?"point":"points")+" — "+trim(r.levels[j])+": "+trim(c.descriptors[j]),INDENT);
                add(b,(fil?"Iskor":"Score")+": ____ / 4",BODY);
            }
            add(b,(fil?"Kabuuang iskor":"Total score")+": ____ / "+(4*r.criteria.size()),HEADING);
        } else if(d instanceof LessonDraft){
            LessonDraft l=(LessonDraft)d;add(b,l.metadata(),BODY);
            for(int i=0;i<l.itemCount();i++){
                add(b,l.label(i),HEADING);
                if(LessonDraft.isList(i))for(String entry:l.entries(i))add(b,"• "+trim(entry),INDENT);
                else add(b,l.section(i),BODY);
            }
        } else throw new IllegalArgumentException("Unsupported draft");
        int count=0;for(Block block:b){count+=block.text.length();if(count>MAX_CHARS)throw new IllegalArgumentException("PDF text limit");}
        return new PdfPlan(b,"teachmate-"+(paired?(teacher?"teacher-":"student-"):"")+("assessment".equals(d.kind())?"quiz":d.kind())+".pdf");
    }
    private static String trim(String s){return QuizReview.trimmed(s);}
    private static void key(List<Block> b,boolean fil){b.add(new Block(fil?"Susi sa Pagwawasto":"Answer Key",TITLE,true));}
    private static void add(List<Block> b,String s,int style){
        // Decline unsupported control text rather than quietly discard teacher content.
        for(int i=0;i<s.length();i++){
            char c=s.charAt(i);
            if((c<32&&c!='\r'&&c!='\n'&&c!='\t')||c==127||c==0xfffe||c==0xffff)
                throw new IllegalArgumentException("Unsupported PDF control character");
        }
        b.add(new Block(trim(s).replace("\r\n","\n").replace('\r','\n'),style,false));
    }
}
