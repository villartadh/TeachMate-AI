package org.teachmate.offline;

/** Fixed, bounded paper choices shared by local preview, PDF saving, and Android print defaults. */
final class PdfPaper {
    enum Size {
        LETTER("Letter","letter",8500,11000),
        A4("A4","a4",8270,11690),
        LEGAL("Legal","legal",8500,14000);
        final String label,slug;
        final int widthMils,heightMils;
        Size(String label,String slug,int w,int h){this.label=label;this.slug=slug;widthMils=w;heightMils=h;}
    }
    final Size size;
    final boolean landscape;
    PdfPaper(Size size,boolean landscape){if(size==null)throw new IllegalArgumentException("Paper size required");this.size=size;this.landscape=landscape;}
    static PdfPaper letter(){return new PdfPaper(Size.LETTER,false);}
    int width(){return points(landscape?size.heightMils:size.widthMils);}
    int height(){return points(landscape?size.widthMils:size.heightMils);}
    private static int points(int mils){return (int)((mils*72L+999)/1000);}
    String label(){return size.label+" · "+(landscape?"Landscape":"Portrait");}
    String filename(String base){
        if(base==null||!base.endsWith(".pdf"))throw new IllegalArgumentException("PDF filename required");
        return base.substring(0,base.length()-4)+"-"+size.slug+"-"+(landscape?"landscape":"portrait")+".pdf";
    }
}
