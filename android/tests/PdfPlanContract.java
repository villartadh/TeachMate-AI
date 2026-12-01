package org.teachmate.offline;

public final class PdfPlanContract {
    private static int checks;
    private static void check(boolean b,String name){if(!b)throw new AssertionError(name);checks++;}
    private static void reject(Runnable r){try{r.run();}catch(IllegalArgumentException|IllegalStateException e){checks++;return;}throw new AssertionError("unexpected approval");}
    private static String text(PdfPlan plan){StringBuilder b=new StringBuilder();for(PdfPlan.Block part:plan.blocks)b.append(part.text).append('\n');return b.toString();}
    private static PdfPlan plan(TeachingDraft d,boolean key){ReviewGate g=new ReviewGate();g.approve(d);return g.preparePdf(d,key);}
    public static void main(String[] args){
        QuizDraft q=new QuizDraft();q.title="Quiz title";
        for(int i=0;i<q.items.size();i++){QuizDraft.Item item=q.items.get(i);item.question="Question "+i;for(int j=0;j<4;j++)item.choices[j]="Choice "+j;item.answer=2;}
        ReviewGate gate=new ReviewGate();
        reject(()->gate.preparePdf(q,false));gate.approve(q);
        PdfPlan student=gate.preparePdf(q,false),teacher=gate.preparePdf(q,true);
        check(student.filename.equals("teachmate-student-quiz.pdf"),"student filename");
        check(teacher.filename.equals("teachmate-teacher-quiz.pdf"),"teacher filename");
        check(!text(student).contains("Answer Key"),"student no answer heading");
        check(student.blocks.stream().noneMatch(b->b.newPage),"student no key page");
        check(teacher.blocks.stream().filter(b->b.newPage&&b.text.equals("Answer Key")).count()==1,"teacher separate key");
        check(text(teacher).contains("1. C\n"),"actual quiz answer");
        q.title="Edited";reject(()->gate.preparePdf(q,false));check(text(student).startsWith("Quiz title"),"frozen projection");
        gate.approve(q);reject(()->gate.preparePdf(TeachingDraft.decode(q.encode()),false));
        WorksheetDraft w=new WorksheetDraft();w.title="Gawain";w.language="Filipino";w.instructions="Sundin ang panuto.";
        for(int i=0;i<w.items.size();i++){w.items.get(i).activity="Activity "+i;w.items.get(i).answer="SECRET-"+i;}
        check(!text(plan(w,false)).contains("SECRET"),"private answers absent");
        PdfPlan key=plan(w,true);
        check(text(key).contains("SECRET-0")&&key.blocks.stream().anyMatch(b->b.newPage&&b.text.equals("Susi sa Pagwawasto")),"localized key");
        check(text(plan(w,false)).contains("Pangalan:"),"localized student fields");
        w.items.get(0).answer="Secret\u0000control";check(!text(plan(w,false)).contains("Secret"),"student doesn't consume unsupported private answer");
        reject(()->plan(w,true));
        ReviewerDraft r=new ReviewerDraft();r.title="Reviewer";r.overview="Overview";
        for(int i=0;i<r.items.size();i++){r.items.get(i).concept="Concept "+i;r.items.get(i).explanation="Explanation "+i+"\r\nSecond line";}
        check(text(plan(r,true)).equals(text(plan(r,false))),"single reviewer copy");
        check(text(plan(r,false)).contains("Explanation 0\nSecond line"),"line normalization");
        RubricDraft u=new RubricDraft();u.title="Rubric";u.instructions="Score each criterion";
        for(int i=0;i<u.criteria.size();i++){u.criteria.get(i).name="Criterion "+i;for(int j=0;j<4;j++)u.criteria.get(i).descriptors[j]="Descriptor "+j;}
        for(int j=0;j<4;j++)u.levels[j]="Level "+j;
        check(text(plan(u,false)).contains("Total score: ____ / "+4*u.criteria.size()),"rubric total");
        check(text(plan(u,false)).contains("4 points — Level 0: Descriptor 0"),"rubric levels");
        LessonDraft l=LessonContract.sample();l.language="Filipino";
        PdfPlan lp=plan(l,false);check(lp.filename.equals("teachmate-lesson.pdf"),"lesson filename");
        check(text(lp).contains(l.metadata()),"lesson metadata");
        for(int i=0;i<l.itemCount();i++)check(text(lp).contains(l.label(i)),"lesson section "+i);
        check(lp.blocks.stream().noneMatch(b->b.newPage),"lesson has no answer key");
        try{lp.blocks.clear();throw new AssertionError("mutable plan");}catch(UnsupportedOperationException expected){checks++;}
        l.setSection(5,"Bad\u0000control");reject(()->plan(l,false));
        System.out.println("PASS PdfPlanContract "+checks+" checks");
    }
}
