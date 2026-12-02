package org.teachmate.offline;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import java.util.UUID;

/** Explicit desktop schema-1 lesson backup and non-destructive snapshot merge; no live sync. */
final class LessonInterchange {
    private LessonInterchange(){}
    static byte[] exportBackup(LessonDraft lesson){
        String result="{\"schemaVersion\":1,\"lessons\":["+record(lesson,Instant.now().toString())+"]}";
        byte[] bytes=result.getBytes(StandardCharsets.UTF_8);QuizDraft.require(bytes.length<=QuizDraft.MAX_BYTES);return bytes;
    }
    private static String identity(LessonDraft lesson){
        return UUID.nameUUIDFromBytes(lesson.inputJson().getBytes(StandardCharsets.UTF_8)).toString();
    }
    private static String record(LessonDraft lesson,String timestamp){
        lesson.encode(); // strict native validation, incomplete sections allowed as private recovery
        QuizDraft.require(!QuizReview.trimmed(lesson.topic).isEmpty());
        String input=lesson.inputJson();
        // Content identity makes repeat imports deduplicate on desktop; an edited plan is a new copy.
        // Desktop has no language field: native display language does not affect identity.
        String id=identity(lesson);
        return input.substring(0,input.length()-1)
            +",\"id\":\""+id+"\",\"createdAt\":\""+timestamp+"\",\"updatedAt\":\""+timestamp+"\"}";
    }
    static byte[] exportLibrary(DraftLibrary library){
        List<String> records=new ArrayList<>();
        Set<String> seen=new HashSet<>();
        String timestamp=Instant.now().toString();
        for(int i=0;i<library.size();i++){
            TeachingDraft draft=library.openDraft(i);
            if(!(draft instanceof LessonDraft))continue;
            LessonDraft lesson=(LessonDraft)draft;
            if(QuizReview.trimmed(lesson.topic).isEmpty())continue;
            if(seen.add(lesson.inputJson()))records.add(record(lesson,timestamp));
        }
        byte[] bytes=("{\"schemaVersion\":1,\"lessons\":["+String.join(",",records)+"]}").getBytes(StandardCharsets.UTF_8);
        QuizDraft.require(bytes.length<=QuizDraft.MAX_BYTES);
        return bytes;
    }
    static final class Merge {
        final DraftLibrary candidate;
        final int total,added;
        Merge(DraftLibrary candidate,int total,int added){this.candidate=candidate;this.total=total;this.added=added;}
    }
    static Merge previewMerge(DraftLibrary existing,byte[] bytes,String language){
        Map<?,?> backup=QuizDraft.object(QuizDraft.parseJson(bytes),"schemaVersion","lessons");
        QuizDraft.require(QuizDraft.number(backup.get("schemaVersion"))==1);
        List<?> records=QuizDraft.array(backup.get("lessons"),0,DraftLibrary.MAX_ENTRIES);
        Set<String> ids=new HashSet<>(),content=new HashSet<>();
        for(int i=0;i<existing.size();i++){
            TeachingDraft draft=existing.openDraft(i);
            if(draft instanceof LessonDraft)content.add(((LessonDraft)draft).inputJson());
        }
        List<LessonDraft> additions=new ArrayList<>();
        for(Object value:records){
            Map<?,?> record=QuizDraft.object(value,"gradeLevel","subject","topic","format","plan","id","createdAt","updatedAt");
            String id=QuizDraft.checkedText(record.get("id"),2000);
            QuizDraft.require(ids.add(id));
            LessonDraft draft=decodeRecord(record,language);
            if(content.add(draft.inputJson()))additions.add(draft);
        }
        DraftLibrary next=existing;
        // Preserve incoming order, existing snapshots, and the all-or-nothing capacity boundary.
        for(int i=additions.size()-1;i>=0;i--)next=next.append(additions.get(i));
        return new Merge(next,records.size(),additions.size());
    }
    static LessonDraft importBackup(byte[] bytes,String language){
        Map<?,?> backup=QuizDraft.object(QuizDraft.parseJson(bytes),"schemaVersion","lessons");
        QuizDraft.require(QuizDraft.number(backup.get("schemaVersion"))==1);
        Map<?,?> record=QuizDraft.object(QuizDraft.array(backup.get("lessons"),1,1).get(0),
            "gradeLevel","subject","topic","format","plan","id","createdAt","updatedAt");
        return decodeRecord(record,language);
    }
    private static LessonDraft decodeRecord(Map<?,?> record,String language){
        QuizDraft.require(!QuizReview.trimmed(QuizDraft.checkedText(record.get("id"),2000)).isEmpty());
        try{
            Instant.parse(QuizDraft.checkedText(record.get("createdAt"),100));
            Instant.parse(QuizDraft.checkedText(record.get("updatedAt"),100));
        }catch(DateTimeParseException invalid){throw new IllegalArgumentException("Invalid lesson timestamps");}
        Map<String,Object> input=new LinkedHashMap<>();
        for(String k:new String[]{"gradeLevel","subject","topic","format","plan"})input.put(k,record.get(k));
        LessonDraft draft=LessonDraft.fromInput(input);draft.language=language;
        QuizDraft.require(!QuizReview.trimmed(draft.topic).isEmpty());draft.encode();return draft;
    }
}
