package org.teachmate.offline;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class QuizDraftContract {
    private static int count;
    private static void check(boolean ok) { if (!ok) throw new AssertionError("contract " + count); count++; }
    private static byte[] bytes(String s) { return s.getBytes(StandardCharsets.UTF_8); }
    private static void rejects(byte[] raw) {
        try { QuizDraft.decode(raw); throw new AssertionError("accepted invalid draft"); }
        catch (IllegalArgumentException expected) { count++; }
    }
    public static void main(String[] args) throws Exception {
        if (args.length == 2 && args[0].equals("roundtrip")) {
            System.out.write(QuizDraft.decode(Files.readAllBytes(Path.of(args[1]))).encode());
            return;
        }
        if (args.length == 2 && args[0].equals("reject")) {
            rejects(Files.readAllBytes(Path.of(args[1])));
            return;
        }
        QuizDraft source = new QuizDraft();
        check(source.items.size() == 1 && source.items.get(0).answer == -1);
        source.language = "Filipino";
        source.title = "Pagsusulit — \"aralin\" \uD83C\uDF1F";
        QuizDraft.Item q = source.items.get(0);
        q.question = "Tanong?\nMay tab\t at backslash \\";
        q.choices[0] = "A";
        q.choices[1] = "A"; // duplicate and incomplete drafts remain recoverable
        q.answer = 3;
        String valid = new String(source.encode(), StandardCharsets.UTF_8);
        QuizDraft reopen = QuizDraft.decode(source.encode());
        check(source.title.equals(reopen.title));
        check(source.language.equals(reopen.language));
        check(q.question.equals(reopen.items.get(0).question));
        check(reopen.items.get(0).answer == 3);
        check(reopen.items.get(0).choices[1].equals("A"));
        check(java.util.Arrays.equals(source.encode(), reopen.encode()));
        check(QuizDraft.decode(bytes(" \n" + valid + "\r\t")).items.size() == 1);
        check(QuizDraft.decode(bytes(valid.replace("\"schemaVersion\":1", "\"schemaVersion\":1.0"))).items.size() == 1);
        check(QuizDraft.decode(bytes(valid.replace("\"answer\":3", "\"answer\":3e0"))).items.get(0).answer == 3);
        rejects(bytes(valid.replace("\"schemaVersion\":1", "\"schemaVersion\":2")));
        rejects(bytes(valid.replace("\"assessment\"", "\"worksheet\"")));
        rejects(bytes(valid.replace("\"Filipino\"", "\"Other\"")));
        rejects(bytes(valid.replace("\"answer\":3", "\"answer\":4")));
        rejects(bytes(valid.replace("\"answer\":3", "\"answer\":-2")));
        rejects(bytes(valid.replace("\"answer\":3", "\"answer\":1.5")));
        rejects(bytes(valid.replace("\"answer\":3", "\"answer\":\"3\"")));
        rejects(bytes(valid.replace("\"answer\":3", "\"answer\":true")));
        rejects(bytes(valid.replace("\"answer\":3", "\"answer\":03")));
        rejects(bytes(valid.replace("\"answer\":3", "\"answer\":3,\"reviewed\":true")));
        rejects(bytes(valid.replace("\"schemaVersion\":1", "\"schemaVersion\":1,\"schemaVersion\":1")));
        rejects(bytes(valid.replace("\"A\",\"A\",\"\",\"\"", "\"A\"")));
        rejects(bytes(valid + "{}"));
        rejects(bytes(valid.substring(0, valid.length() - 1)));
        rejects(bytes(valid.replace("\"Filipino\"", "\"\\uD800\"")));
        rejects(new byte[]{(byte) 0xc0, (byte) 0xaf});
        rejects(new byte[QuizDraft.MAX_BYTES + 1]);
        rejects(bytes("[".repeat(1000)));
        rejects(bytes(valid.replace("\"A\"", "\"" + "a".repeat(4001) + "\"")));
        q.question = "a".repeat(4000);
        check(QuizDraft.decode(source.encode()).items.get(0).question.length() == 4000);
        for (int i = 1; i < 50; i++) source.items.add(new QuizDraft.Item());
        check(QuizDraft.decode(source.encode()).items.size() == 50);
        source.items.add(new QuizDraft.Item());
        try { source.encode(); throw new AssertionError(); } catch (IllegalArgumentException expected) { count++; }
        try { QuizDraft.readBounded(new ByteArrayInputStream(new byte[QuizDraft.MAX_BYTES + 1])); throw new AssertionError(); }
        catch (IOException expected) { count++; }
        check(QuizDraft.readBounded(new ByteArrayInputStream(new byte[QuizDraft.MAX_BYTES])).length == QuizDraft.MAX_BYTES);
        System.out.println("PASS " + count + " native Java quiz-draft contracts");
    }
}
