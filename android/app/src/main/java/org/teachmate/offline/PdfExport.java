package org.teachmate.offline;

import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.os.CancellationSignal;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** Local, text-based PDF with bounded, line-aware pagination. All units are points. */
final class PdfExport {
    static final int MAX_PAGES=150, MAX_BYTES=24*1024*1024;
    static final class Spec {
        final int width,height,left,top,right,bottom;
        Spec(int w,int h,int l,int t,int r,int b){
            width=w;height=h;left=l;top=t;right=r;bottom=b;
            if(w<216||h<216||w>1440||h>1440||w-l-r<100||h-t-b<100)
                throw new IllegalArgumentException("Unsupported paper or margins");
        }
        static Spec letter(){return paper(PdfPaper.letter());}
        static Spec paper(PdfPaper paper){return new Spec(paper.width(),paper.height(),54,54,54,54);}
        static Spec print(PrintAttributes attrs){
            PrintAttributes.MediaSize m=attrs.getMediaSize();PrintAttributes.Margins g=attrs.getMinMargins();
            if(m==null)return letter();
            return new Spec(points(m.getWidthMils()),points(m.getHeightMils()),
                g==null?54:Math.max(54,points(g.getLeftMils())),g==null?54:Math.max(54,points(g.getTopMils())),
                g==null?54:Math.max(54,points(g.getRightMils())),g==null?54:Math.max(54,points(g.getBottomMils())));
        }
        private static int points(int mils){return (int)Math.ceil(mils*72.0/1000);}
    }
    private static final class Piece {
        final StaticLayout text;final int start,end,x,y;
        Piece(StaticLayout text,int start,int end,int x,int y){this.text=text;this.start=start;this.end=end;this.x=x;this.y=y;}
        void draw(Canvas c){
            int top=text.getLineTop(start), bottom=text.getLineTop(end);
            c.save();c.clipRect(x,y,x+text.getWidth(),y+bottom-top);
            c.translate(x,y-top);text.draw(c);c.restore();
        }
    }
    static final class Pages {
        final Spec spec;
        final List<List<Piece>> pages=new ArrayList<>();
        Pages(Spec spec){this.spec=spec;newPage();}
        void newPage(){if(pages.size()>=MAX_PAGES)throw new IllegalArgumentException("PDF page limit");pages.add(new ArrayList<>());}
        List<Piece> last(){return pages.get(pages.size()-1);}
        int count(){return pages.size();}
    }
    private static StaticLayout measure(PdfPlan.Block b,int width){
        TextPaint p=new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
        p.setColor(Color.BLACK);
        p.setTypeface(b.style==PdfPlan.TITLE||b.style==PdfPlan.HEADING?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        p.setTextSize(b.style==PdfPlan.TITLE?20:b.style==PdfPlan.HEADING?13:11);
        return StaticLayout.Builder.obtain(b.text,0,b.text.length(),p,width).setIncludePad(true)
            .setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE).setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE).build();
    }
    static Pages layout(PdfPlan plan,Spec s,CancellationSignal cancel){
        Pages pages=new Pages(s);
        int y=s.top,limit=s.height-s.bottom-22;
        for(int i=0;i<plan.blocks.size();i++){
            if(cancel!=null)cancel.throwIfCanceled();
            PdfPlan.Block b=plan.blocks.get(i);int indent=b.style==PdfPlan.INDENT?16:0;
            StaticLayout l=measure(b,s.width-s.left-s.right-indent);
            int gap=b.style==PdfPlan.TITLE?12:b.style==PdfPlan.HEADING?9:4;
            int following=0;
            if((b.style==PdfPlan.TITLE||b.style==PdfPlan.HEADING)&&i+1<plan.blocks.size()&&!plan.blocks.get(i+1).newPage){
                PdfPlan.Block next=plan.blocks.get(i+1);
                StaticLayout n=measure(next,s.width-s.left-s.right-(next.style==PdfPlan.INDENT?16:0));
                following=gap+n.getLineTop(1);
            }
            if(!pages.last().isEmpty()&&(b.newPage||y+l.getHeight()+following>limit&&l.getHeight()+following<=limit-s.top)){
                pages.newPage();y=s.top;
            }
            for(int start=0;start<l.getLineCount();){
                int end=start;
                while(end<l.getLineCount()&&y+l.getLineTop(end+1)-l.getLineTop(start)<=limit)end++;
                if(end==start){
                    if(pages.last().isEmpty())throw new IllegalArgumentException("PDF line exceeds page");
                    pages.newPage();y=s.top;continue;
                }
                pages.last().add(new Piece(l,start,end,s.left+indent,y));
                y+=l.getLineTop(end)-l.getLineTop(start);start=end;
                if(start<l.getLineCount()){pages.newPage();y=s.top;}
            }
            y+=gap;
        }
        return pages;
    }
    static byte[] bytes(PdfPlan plan)throws IOException{return bytes(layout(plan,Spec.letter(),null));}
    static byte[] bytes(Pages pages)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        write(pages,new PageRange[]{PageRange.ALL_PAGES},out,null);
        if(out.size()>MAX_BYTES)throw new IOException("PDF size limit");
        return out.toByteArray();
    }
    /** Preview and PDF use the same drawing code, same measured blocks, and original page number. */
    private static void drawPage(Canvas c,Pages pages,int index){
        Spec s=pages.spec;
        for(Piece part:pages.pages.get(index))part.draw(c);
        TextPaint footer=new TextPaint(TextPaint.ANTI_ALIAS_FLAG);footer.setTextSize(9);footer.setColor(Color.DKGRAY);
        String label="Page "+(index+1)+" / "+pages.count();
        c.drawText(label,s.width-s.right-footer.measureText(label),s.height-s.bottom-3,footer);
    }
    static Bitmap preview(Pages pages,int index,CancellationSignal cancel){
        if(index<0||index>=pages.count())throw new IllegalArgumentException("Page index");
        if(cancel!=null)cancel.throwIfCanceled();
        Spec s=pages.spec;float scale=1440f/Math.max(s.width,s.height);
        Bitmap image=Bitmap.createBitmap((int)Math.ceil(s.width*scale),(int)Math.ceil(s.height*scale),Bitmap.Config.ARGB_8888);
        try{
            image.eraseColor(Color.WHITE);
            Canvas canvas=new Canvas(image);canvas.scale(scale,scale);drawPage(canvas,pages,index);
            if(cancel!=null)cancel.throwIfCanceled();return image;
        }catch(RuntimeException failure){image.recycle();throw failure;}
    }
    static String pageText(Pages pages,int index){
        StringBuilder out=new StringBuilder();
        for(Piece part:pages.pages.get(index)){
            int start=part.text.getLineStart(part.start),end=part.text.getLineStart(part.end);
            out.append(part.text.getText(),start,end).append('\n');
        }
        return out.toString()+"Page "+(index+1)+" / "+pages.count();
    }
    static PrintAttributes attributes(PdfPaper p){
        PrintAttributes.MediaSize m=p.size==PdfPaper.Size.A4?PrintAttributes.MediaSize.ISO_A4:
            p.size==PdfPaper.Size.LEGAL?PrintAttributes.MediaSize.NA_LEGAL:PrintAttributes.MediaSize.NA_LETTER;
        return new PrintAttributes.Builder().setMediaSize(p.landscape?m.asLandscape():m.asPortrait())
            .setMinMargins(new PrintAttributes.Margins(750,750,750,750))
            .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME).build();
    }
    static PageRange[] write(Pages pages,PageRange[] ranges,OutputStream out,CancellationSignal cancel)throws IOException{
        List<PageRange> actual=new ArrayList<>();
        PdfDocument doc=new PdfDocument();
        try {
            int start=-1,last=-1;
            for(int i=0;i<pages.count();i++){
                if(cancel!=null)cancel.throwIfCanceled();
                boolean selected=false;
                for(PageRange range:ranges)if(i>=range.getStart()&&i<=range.getEnd()){selected=true;break;}
                if(!selected)continue;
                if(start<0)start=i;
                else if(i!=last+1){actual.add(new PageRange(start,last));start=i;}
                last=i;
                Spec s=pages.spec;
                PdfDocument.Page p=doc.startPage(new PdfDocument.PageInfo.Builder(s.width,s.height,i+1).create());
                try{
                    drawPage(p.getCanvas(),pages,i);
                }finally{doc.finishPage(p);}
            }
            if(start>=0) actual.add(new PageRange(start,last));
            if(actual.isEmpty())throw new IOException("No selected pages");
            if(cancel!=null)cancel.throwIfCanceled();
            // Limit both SAF and print spool output before writing to the destination.
            ByteArrayOutputStream buffer=new ByteArrayOutputStream(){@Override public synchronized void write(byte[] b,int off,int len){
                if((long)count+len>MAX_BYTES)throw new IllegalArgumentException("PDF size limit");
                super.write(b,off,len);
            }};
            doc.writeTo(buffer);
            if(cancel!=null)cancel.throwIfCanceled();
            buffer.writeTo(out);out.flush();
            return actual.toArray(new PageRange[0]);
        }finally{doc.close();}
    }
}
