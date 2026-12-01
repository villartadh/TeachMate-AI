package org.teachmate.offline;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Explicit one-lesson desktop schema-1 backup transfer, not synchronization or bulk restore. */
final class LessonInterchange {
    private LessonInterchange(){}
    static byte[] exportBackup(LessonDraft lesson){
        lesson.encode(); // strict native validation, incomplete sections allowed as private recovery
        QuizDraft.require(!QuizReview.trimmed(lesson.topic).isEmpty());
        String input=lesson.inputJson();
        // Content identity makes repeat imports deduplicate on desktop; an edited plan is a new copy.
        // Desktop has no language field: native display language does not affect identity.
        String id=UUID.nameUUIDFromBytes(input.getBytes(StandardCharsets.UTF_8)).toString();
        String timestamp=Instant.now().toString();
        String result="{\"schemaVersion\":1,\"lessons\":["+input.substring(0,input.length()-1)
            +",\"id\":\""+id+"\",\"createdAt\":\""+timestamp+"\",\"updatedAt\":\""+timestamp+"\"}]}";
        byte[] bytes=result.getBytes(StandardCharsets.UTF_8);QuizDraft.require(bytes.length<=QuizDraft.MAX_BYTES);return bytes;
    }
    static LessonDraft importBackup(byte[] bytes,String language){
        Map<?,?> backup=QuizDraft.object(QuizDraft.parseJson(bytes),"schemaVersion","lessons");
        QuizDraft.require(QuizDraft.number(backup.get("schemaVersion"))==1);
        Map<?,?> record=QuizDraft.object(QuizDraft.array(backup.get("lessons"),1,1).get(0),
            "gradeLevel","subject","topic","format","plan","id","createdAt","updatedAt");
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
