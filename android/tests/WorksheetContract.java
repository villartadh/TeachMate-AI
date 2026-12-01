package org.teachmate.offline;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Comparator;

public final class WorksheetContract {
    private static int checks;
    private static void expect(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
        checks++;
    }
    private interface Action { void run() throws Exception; }
    private static void reject(Action action, String label) throws Exception {
        try { action.run(); }
        catch (IllegalArgumentException | IllegalStateException | java.io.IOException expected) { checks++; return; }
        throw new AssertionError("Accepted " + label);
    }
    private static WorksheetDraft sample() {
        WorksheetDraft d = new WorksheetDraft();
        d.title = "  Filipino 🌟  ";
        d.instructions = "  Sagutan ang mga tanong. ";
        d.language = "Filipino";
        d.items.get(0).activity = "  Ano ang pangngalan? ";
        d.items.get(0).answer = "  PRECISE ANSWER ONE  ";
        d.addBlankItem();
        d.items.get(1).activity = "Magbigay ng halimbawa.";
        d.items.get(1).answer = "PRECISE ANSWER TWO";
        return d;
    }
    private static byte[] bytes(String value) { return value.getBytes(StandardCharsets.UTF_8); }
    private static int version(byte[] data) { return ByteBuffer.wrap(data).getInt(17); }
    private static byte[] forceVersion(byte[] input, int version) {
        byte[] result = input.clone();
        ByteBuffer.wrap(result).putInt(17, version);
        System.arraycopy(DraftLibrary.sha256(result, result.length - 32),0,result,result.length-32,32);
        return result;
    }
    public static void main(String[] args) throws Exception {
        if (args.length > 0) {
            WorksheetDraft draft = WorksheetDraft.decode(Files.readAllBytes(Paths.get(args[1])));
            if ("roundtrip".equals(args[0])) System.out.write(draft.encode());
            else if ("validate".equals(args[0])) System.out.print(draft.reviewProblem() == null ? "valid" : "invalid");
            else if ("export".equals(args[0])) {
                WorksheetReview gate = new WorksheetReview();
                gate.approve(draft);
                System.out.write(gate.export(draft, "teacher".equals(args[2])));
            } else throw new IllegalArgumentException("Unknown command");
            return;
        }
        WorksheetDraft complete = sample(), incomplete = new WorksheetDraft();
        expect(complete.itemCount()==2 && incomplete.itemCount()==1, "initial items");
        expect("worksheet".equals(complete.kind()), "kind");
        expect(complete.reviewProblem()==null, "valid worksheet");
        expect(incomplete.reviewProblem()!=null, "incomplete refused for review");
        byte[] raw = complete.encode();
        expect(Arrays.equals(raw, WorksheetDraft.decode(raw).encode()), "exact codec");
        expect(TeachingDraft.decode(raw) instanceof WorksheetDraft, "shared dispatcher");
        expect(TeachingDraft.decode(new QuizDraft().encode()) instanceof QuizDraft, "quiz dispatcher");
        expect(Arrays.equals(incomplete.encode(), WorksheetDraft.decode(incomplete.encode()).encode()), "incomplete recovery");
        expect(WorksheetDraft.decode(raw).title.equals(complete.title), "Unicode and whitespace");
        reject(() -> QuizDraft.decode(raw), "worksheet rejected as quiz");
        reject(() -> WorksheetDraft.decode(new QuizDraft().encode()), "quiz rejected as worksheet");
        String json = new String(raw,StandardCharsets.UTF_8);
        for (String invalid : new String[]{
            json.replace("\"schemaVersion\":1","\"schemaVersion\":2"),
            json.replace("\"worksheet\"","\"reviewer\""),
            json.replace("\"Filipino\"","\"Spanish\""),
            json.replace("\"language\":","\"reviewed\":1,\"language\":"),
            json.replace("\"title\":","\"title\":\"duplicate\",\"title\":"),
            json.replace("\"instructions\":","\"extra\":"),
            json.replace("\"activity\":","\"question\":"),
            json.replace("\"answer\":","\"reviewed\":1,\"answer\":"),
            json.replace("\"PRECISE ANSWER TWO\"","3"),
            json+" trailing",
            json.replace("PRECISE ANSWER TWO","\\ud800"),
            "{\"schemaVersion\":1,\"kind\":\"worksheet\",\"language\":\"English\",\"draft\":{\"title\":\"\",\"instructions\":\"\",\"items\":[]}}"
        }) reject(() -> WorksheetDraft.decode(bytes(invalid)), "malformed schema");
        reject(() -> WorksheetDraft.decode(new byte[]{(byte)0xc0,(byte)0xaf}), "malformed UTF-8");
        reject(() -> WorksheetDraft.decode(new byte[QuizDraft.MAX_BYTES+1]), "oversized");
        WorksheetDraft oversized = sample();
        char[] marks = new char[QuizDraft.MAX_TEXT+1]; Arrays.fill(marks,'x');
        oversized.instructions = new String(marks);
        reject(oversized::encode, "oversized field");
        WorksheetDraft count = sample();
        while (count.itemCount()<50) count.addBlankItem();
        expect(WorksheetDraft.decode(count.encode()).itemCount()==50, "max activities");
        count.addBlankItem();
        reject(count::encode, "51 activities");
        WorksheetDraft missing = sample(); missing.instructions = "\u00a0\u3000";
        expect(missing.reviewProblem()!=null, "blank instructions");
        missing = sample(); missing.items.get(1).answer = "";
        expect(missing.reviewProblem()!=null, "blank expected answer");
        missing = sample(); missing.items.get(1).activity = "\u3000ＡＮＯ ANG PANGNGALAN? ";
        expect(missing.reviewProblem()!=null, "NFKC duplicate");
        expect(WorksheetDraft.decode(missing.encode()).itemCount()==2, "duplicate recoverable");
        WorksheetReview gate = new WorksheetReview();
        reject(() -> gate.export(complete,false), "unreviewed student");
        reject(() -> gate.export(complete,true), "unreviewed teacher");
        reject(() -> gate.approve(incomplete), "unreviewable incomplete");
        gate.approve(complete);
        String student = new String(gate.export(complete,false),StandardCharsets.UTF_8);
        String teacher = new String(gate.export(complete,true),StandardCharsets.UTF_8);
        expect(student.contains("Pangalan:") && student.contains("________________________________________"), "Filipino student layout");
        expect(!student.contains("PRECISE ANSWER") && !student.contains("Susi sa Pagwawasto"), "student does not append answers");
        expect(teacher.equals(student+"\nSusi sa Pagwawasto\n1. PRECISE ANSWER ONE\n2. PRECISE ANSWER TWO"), "teacher exact key");
        expect(!gate.authorized(WorksheetDraft.decode(raw)), "reopened object cannot inherit review");
        gate.approve(complete); complete.instructions = "Changed";
        expect(!gate.authorized(complete), "instructions edit invalidates");
        complete.instructions = "  Sagutan ang mga tanong. ";
        expect(!gate.authorized(complete), "reverting does not recover review");
        gate.approve(complete); complete.items.get(1).answer = "Changed";
        expect(!gate.authorized(complete), "answer edit invalidates");
        complete.items.get(1).answer="PRECISE ANSWER TWO";
        gate.approve(complete); complete.language="English";
        expect(!gate.authorized(complete), "language edit invalidates");
        gate.approve(complete);
        expect(new String(gate.export(complete,true),StandardCharsets.UTF_8).contains("\nAnswer Key\n"), "English key");
        expect(!gate.authorized(new QuizDraft()), "cross tool authorization rejected");
        DraftLibrary old = new DraftLibrary().append(new QuizDraft());
        expect(version(old.encode())==1,"legacy quiz-only version unchanged");
        expect(Arrays.equals(old.encode(), DraftLibrary.decode(old.encode()).encode()), "v1 backwards exact");
        DraftLibrary mixed = old.append(complete);
        expect(version(mixed.encode())==2 && mixed.size()==2, "mixed v2");
        expect(mixed.openDraft(0) instanceof WorksheetDraft && mixed.openDraft(1) instanceof QuizDraft, "mixed newest-first");
        expect(Arrays.equals(mixed.encode(),DraftLibrary.decode(mixed.encode()).encode()), "mixed exact roundtrip");
        expect(version(mixed.remove(0).encode())==1 && Arrays.equals(old.encode(), mixed.remove(0).encode()), "remove last worksheet returns exact v1");
        reject(() -> DraftLibrary.decode(forceVersion(mixed.encode(),1)), "v1 worksheet forged");
        reject(() -> DraftLibrary.decode(forceVersion(old.encode(),2)), "noncanonical v2 no worksheet");
        byte[] corrupt = mixed.encode(); corrupt[30]^=1;
        reject(() -> DraftLibrary.decode(corrupt), "mixed digest tampering");
        gate.approve(complete);
        expect(!gate.authorized(mixed.openDraft(0)), "library review reset");
        DraftLibrary mixedIncomplete=mixed.append(incomplete);
        expect(mixedIncomplete.openDraft(0).reviewProblem()!=null,"mixed incomplete saved");
        File directory = Files.createTempDirectory("worksheet-library-contract").toFile();
        try {
            LibraryStore store = new LibraryStore(directory);
            store.replace(store.inspect(),old);
            LibraryStore.Current oldRevision=store.inspect();
            expect(oldRevision.library.openDraft(0) instanceof QuizDraft,"legacy disk reads");
            store.append(complete);
            expect(version(store.inspect().library.encode())==2,"mixed disk migration");
            reject(() -> store.replace(oldRevision, old), "stale migration revision");
            LibraryStore.Current current=store.inspect();
            store.replace(current,old);
            expect(Arrays.equals(old.encode(),store.inspect().library.encode()),"explicit v1 recovery");
            store.replace(store.inspect(),mixed);
            expect(Arrays.equals(mixed.encode(),new LibraryStore(directory).inspect().library.encode()),"mixed persistent exact");
        } finally {
            try (java.util.stream.Stream<java.nio.file.Path> paths=Files.walk(directory.toPath())) {
                paths.sorted(Comparator.reverseOrder()).forEach(p -> { try { Files.delete(p); } catch(java.io.IOException e) { throw new RuntimeException(e); } });
            }
        }
        System.out.println("PASS " + checks + " worksheet and mixed library contracts");
    }
}
