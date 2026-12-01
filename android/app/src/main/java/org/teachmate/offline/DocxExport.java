package org.teachmate.offline;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Minimal, self-contained WordprocessingML: no macros, external relationships, private draft or identity metadata. */
final class DocxExport {
    static final String MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    private static final String W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    private static final String R = "http://schemas.openxmlformats.org/package/2006/relationships";
    private static final String OFFICE = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/";
    private static final String XML = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>";
    // Letter, portrait, one-inch margins, fixed 6.5-inch content width.
    private static final int[] WIDTHS = {960, 2020, 6380};
    private DocxExport() {}

    /** Refuse characters XML 1.0 cannot represent rather than silently altering approved content. */
    static final class InvalidXmlText extends IllegalArgumentException {
        private static final long serialVersionUID = 1L;
        InvalidXmlText() { super("Word export cannot represent one or more control characters."); }
    }

    private static String escapeText(String value) {
        StringBuilder out = new StringBuilder();
        for (int i=0; i<value.length();) {
            int cp=value.codePointAt(i); i+=Character.charCount(cp);
            if (!(cp==9 || cp==10 || cp==13 || cp>=0x20 && cp<=0xd7ff || cp>=0xe000 && cp<=0xfffd || cp>=0x10000 && cp<=0x10ffff))
                throw new InvalidXmlText();
            switch(cp) {
                case '&': out.append("&amp;"); break;
                case '<': out.append("&lt;"); break;
                case '>': out.append("&gt;"); break;
                default: out.appendCodePoint(cp);
            }
        }
        return out.toString();
    }
    private static void paragraph(StringBuilder out,String style,String value) {
        out.append("<w:p><w:pPr><w:pStyle w:val=\"").append(style).append("\"/></w:pPr><w:r>");
        String normalized=QuizReview.trimmed(value).replace("\r\n","\n").replace('\r','\n');
        // Word preserves internal spaces, line breaks and tabs as their own run elements.
        StringBuilder text=new StringBuilder();
        for (int i=0;i<normalized.length();i++) {
            char c=normalized.charAt(i);
            if(c=='\n' || c=='\t') {
                appendText(out,text.toString()); text.setLength(0);
                out.append(c=='\n'?"<w:br/>":"<w:tab/>");
            } else text.append(c);
        }
        appendText(out,text.toString());
        out.append("</w:r></w:p>");
    }
    private static void appendText(StringBuilder out,String value) {
        out.append("<w:t xml:space=\"preserve\">").append(escapeText(value)).append("</w:t>");
    }
    private static void title(StringBuilder out,TeachingDraft d) { paragraph(out,"Title",d.getTitle()); }
    private static boolean filipino(TeachingDraft d) { return "Filipino".equals(d.getLanguage()); }
    private static void nameScore(StringBuilder out,TeachingDraft draft) {
        paragraph(out,"Normal",filipino(draft)?"Pangalan: ____________________    Iskor: ______":"Name: ____________________    Score: ______");
    }
    private static void answerHeading(StringBuilder out,TeachingDraft d) {
        paragraph(out,"AnswerHeading",filipino(d)?"Susi sa Pagwawasto":"Answer Key");
    }
    private static void quiz(StringBuilder out,QuizDraft draft,boolean teacher) {
        title(out,draft); nameScore(out,draft);
        paragraph(out,"Normal",filipino(draft)?"Piliin ang tamang sagot.":"Choose the correct answer.");
        for(int i=0;i<draft.items.size();i++) {
            QuizDraft.Item item=draft.items.get(i);
            paragraph(out,"Heading2",(i+1)+". "+QuizReview.trimmed(item.question));
            for(int j=0;j<4;j++) paragraph(out,"Choice",(char)('A'+j)+". "+QuizReview.trimmed(item.choices[j]));
        }
        if(teacher) {
            answerHeading(out,draft);
            for(int i=0;i<draft.items.size();i++) paragraph(out,"Normal",(i+1)+". "+(char)('A'+draft.items.get(i).answer));
        }
    }
    private static void worksheet(StringBuilder out,WorksheetDraft draft,boolean teacher) {
        title(out,draft); nameScore(out,draft); paragraph(out,"Normal",draft.instructions);
        for(int i=0;i<draft.items.size();i++) {
            paragraph(out,"Heading2",(i+1)+". "+QuizReview.trimmed(draft.items.get(i).activity));
            paragraph(out,"Response","________________________________________");
        }
        if(teacher) {
            answerHeading(out,draft);
            for(int i=0;i<draft.items.size();i++) paragraph(out,"Normal",(i+1)+". "+QuizReview.trimmed(draft.items.get(i).answer));
        }
    }
    private static void reviewer(StringBuilder out,ReviewerDraft draft) {
        title(out,draft); paragraph(out,"Normal",draft.overview);
        for(int i=0;i<draft.items.size();i++) {
            ReviewerDraft.Item item=draft.items.get(i);
            paragraph(out,"Heading2",(i+1)+". "+QuizReview.trimmed(item.concept));
            paragraph(out,"Normal",item.explanation);
        }
    }
    private static void lesson(StringBuilder out,LessonDraft draft) {
        title(out,draft); paragraph(out,"Normal",draft.metadata());
        for(int i=0;i<draft.itemCount();i++){
            paragraph(out,"LessonHeading",draft.label(i));
            if(LessonDraft.isList(i)){
                for(String entry:draft.entries(i)) paragraph(out,"Choice","• "+QuizReview.trimmed(entry));
            }else paragraph(out,"LessonBody",draft.section(i));
        }
    }
    private static void rubric(StringBuilder out,RubricDraft draft) {
        boolean fil=filipino(draft);
        String points=fil?"Puntos":"Points", level=fil?"Antas":"Level", descriptor=fil?"Paglalarawan":"Descriptor",
            criterion=fil?"Pamantayan":"Criterion", score=fil?"Iskor":"Score", total=fil?"Kabuuang iskor":"Total score";
        title(out,draft);
        paragraph(out,"Normal",(fil?"Pangalan":"Name")+": ______________________________    "+total+": ____ / "+draft.maximumScore());
        paragraph(out,"Normal",draft.instructions);
        for(int i=0;i<draft.criteria.size();i++) {
            RubricDraft.Criterion c=draft.criteria.get(i);
            paragraph(out,"Heading2",criterion+" "+(i+1)+": "+QuizReview.trimmed(c.name));
            tableStart(out);
            row(out,new String[]{points,level,descriptor},true);
            for(int j=0;j<4;j++) row(out,new String[]{String.valueOf(4-j),draft.levels[j],c.descriptors[j]},false);
            out.append("</w:tbl>");
            paragraph(out,"Score",score+": ____ / 4");
        }
        paragraph(out,"Heading2",total+": ____ / "+draft.maximumScore());
    }
    private static void tableStart(StringBuilder out) {
        out.append("<w:tbl><w:tblPr><w:tblW w:w=\"9360\" w:type=\"dxa\"/><w:tblBorders>");
        for(String edge:new String[]{"top","left","bottom","right","insideH","insideV"})
            out.append("<w:").append(edge).append(" w:val=\"single\" w:sz=\"4\" w:color=\"D9D9D9\"/>");
        out.append("</w:tblBorders><w:tblLayout w:type=\"fixed\"/><w:tblCellMar>");
        for(String edge:new String[]{"top","left","bottom","right"})
            out.append("<w:").append(edge).append(" w:w=\"100\" w:type=\"dxa\"/>");
        out.append("</w:tblCellMar></w:tblPr><w:tblGrid>");
        for(int width:WIDTHS)out.append("<w:gridCol w:w=\"").append(width).append("\"/>");
        out.append("</w:tblGrid>");
    }
    private static void row(StringBuilder out,String[] values,boolean header) {
        out.append("<w:tr>");
        if(header)out.append("<w:trPr><w:tblHeader/></w:trPr>");
        for(int j=0;j<3;j++) {
            out.append("<w:tc><w:tcPr><w:tcW w:w=\"").append(WIDTHS[j]).append("\" w:type=\"dxa\"/>");
            if(header)out.append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"DDE8F2\"/>");
            out.append("<w:vAlign w:val=\"center\"/></w:tcPr>");
            paragraph(out,header?(j==0?"TableHeadCenter":"TableHead"):(j==0?"TableCenter":"TableBody"),values[j]);
            out.append("</w:tc>");
        }
        out.append("</w:tr>");
    }
    private static String style(String id,String name,String pPr,String rPr) {
        return "<w:style w:type=\"paragraph\" w:styleId=\""+id+"\""+("Normal".equals(id)?" w:default=\"1\"":"")+"><w:name w:val=\""+name+"\"/>"
            +("Normal".equals(id)?"":"<w:basedOn w:val=\"Normal\"/>")
            +"<w:pPr>"+pPr+"</w:pPr>"+(rPr.isEmpty()?"":"<w:rPr>"+rPr+"</w:rPr>")+"</w:style>";
    }
    private static String styles(String language, boolean includeAnswerStyle, boolean includeLessonStyle) {
        String base="<w:rFonts w:ascii=\"Arial\" w:hAnsi=\"Arial\" w:eastAsia=\"Arial\" w:cs=\"Arial\"/><w:color w:val=\"000000\"/><w:sz w:val=\"22\"/><w:szCs w:val=\"22\"/><w:lang w:val=\""+("Filipino".equals(language)?"fil-PH":"en-US")+"\"/>";
        String cell="<w:spacing w:after=\"0\" w:line=\"260\" w:lineRule=\"auto\"/>";
        String small="<w:sz w:val=\"21\"/><w:szCs w:val=\"21\"/>";
        return XML+"<w:styles xmlns:w=\""+W+"\">"
            +style("Normal","Normal","<w:spacing w:after=\"120\" w:line=\"276\" w:lineRule=\"auto\"/>",base)
            +style("Title","Title","<w:keepNext/><w:spacing w:after=\"240\"/>","<w:b/><w:sz w:val=\"34\"/><w:szCs w:val=\"34\"/>")
            +style("Heading2","Heading 2","<w:keepNext/><w:spacing w:before=\"160\" w:after=\"80\"/><w:outlineLvl w:val=\"1\"/>","<w:b/><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/>")
            +style("Choice","Choice","<w:spacing w:after=\"40\"/><w:ind w:left=\"360\"/>","")
            +style("Response","Response","<w:spacing w:before=\"120\" w:after=\"200\"/>","")
            +(includeAnswerStyle?style("AnswerHeading","Answer Key","<w:keepNext/><w:pageBreakBefore/><w:spacing w:after=\"160\"/><w:outlineLvl w:val=\"0\"/>","<w:b/><w:sz w:val=\"28\"/>"):"")
            +style("Score","Score Line","<w:spacing w:before=\"100\" w:after=\"180\"/>","<w:b/>")
            +style("TableBody","Table Body",cell,small)
            +style("TableCenter","Table Center",cell+"<w:jc w:val=\"center\"/>",small)
            +style("TableHead","Table Header",cell,"<w:b/>"+small)
            +style("TableHeadCenter","Centered Table Header",cell+"<w:jc w:val=\"center\"/>","<w:b/>"+small)
            +(includeLessonStyle?style("LessonHeading","Lesson section heading","<w:keepNext/><w:spacing w:before=\"80\" w:after=\"40\"/><w:outlineLvl w:val=\"1\"/>","<w:b/><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/>")
                +style("LessonBody","Lesson body","<w:spacing w:after=\"60\" w:line=\"264\" w:lineRule=\"auto\"/>",""):"")
            +"</w:styles>";
    }
    static byte[] generate(TeachingDraft draft,boolean teacher) {
        StringBuilder body=new StringBuilder(XML+"<w:document xmlns:w=\""+W+"\"><w:body>");
        switch(draft.kind()) {
            case "assessment": quiz(body,(QuizDraft)draft,teacher);break;
            case "worksheet": worksheet(body,(WorksheetDraft)draft,teacher);break;
            case "reviewer": reviewer(body,(ReviewerDraft)draft);break;
            case "rubric": rubric(body,(RubricDraft)draft);break;
            case "lesson": lesson(body,(LessonDraft)draft);break;
            default: throw new IllegalArgumentException("Unsupported kind");
        }
        body.append("<w:sectPr><w:pgSz w:w=\"12240\" w:h=\"15840\"/><w:pgMar w:top=\"1440\" w:right=\"1440\" w:bottom=\"1440\" w:left=\"1440\" w:header=\"720\" w:footer=\"720\" w:gutter=\"0\"/></w:sectPr></w:body></w:document>");
        String types=XML+"<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/><Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/></Types>";
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(bytes)) {
            entry(zip,"[Content_Types].xml",types);
            entry(zip,"_rels/.rels",XML+"<Relationships xmlns=\""+R+"\"><Relationship Id=\"rId1\" Type=\""+OFFICE+"officeDocument\" Target=\"word/document.xml\"/></Relationships>");
            entry(zip,"word/document.xml",body.toString());
            entry(zip,"word/styles.xml",styles(draft.getLanguage(),teacher && ("assessment".equals(draft.kind()) || "worksheet".equals(draft.kind())),"lesson".equals(draft.kind())));
            entry(zip,"word/_rels/document.xml.rels",XML+"<Relationships xmlns=\""+R+"\"><Relationship Id=\"rId1\" Type=\""+OFFICE+"styles\" Target=\"styles.xml\"/></Relationships>");
        }catch(IOException failure){throw new IllegalStateException("Unable to generate Word document",failure);}
        return bytes.toByteArray();
    }
    private static void entry(ZipOutputStream zip,String path,String content)throws IOException {
        ZipEntry e=new ZipEntry(path);e.setTime(315532800000L);zip.putNextEntry(e);
        zip.write(content.getBytes(StandardCharsets.UTF_8));zip.closeEntry();
    }
}
