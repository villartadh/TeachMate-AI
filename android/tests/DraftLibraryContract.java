package org.teachmate.offline;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Comparator;

public final class DraftLibraryContract {
    private static int checks;
    private static void expect(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
        checks++;
    }
    private interface Action { void run() throws Exception; }
    private static void reject(Action action, String label) throws Exception {
        try { action.run(); }
        catch (IllegalArgumentException | IOException expected) { checks++; return; }
        throw new AssertionError("Accepted " + label);
    }
    private static QuizDraft sample(String title) {
        QuizDraft q = new QuizDraft();
        q.title = title;
        q.language = "Filipino";
        q.items.get(0).question = "Sino?";
        q.items.get(0).choices[0] = "A";
        q.items.get(0).choices[1] = "B";
        q.items.get(0).choices[2] = "C";
        q.items.get(0).choices[3] = "D";
        q.items.get(0).answer = 2;
        return q;
    }
    private static byte[] rehash(byte[] bytes) {
        byte[] result = bytes.clone();
        byte[] digest = DraftLibrary.sha256(result, result.length - 32);
        System.arraycopy(digest, 0, result, result.length - 32, 32);
        return result;
    }
    private static byte[] alterInt(byte[] bytes, int offset, int value) {
        byte[] changed = bytes.clone();
        ByteBuffer.wrap(changed).putInt(offset, value);
        return rehash(changed);
    }
    public static void main(String[] args) throws Exception {
        if(args.length==2){
            if(args[0].equals("roundtrip")){
                System.out.write(DraftLibrary.decode(Files.readAllBytes(new File(args[1]).toPath())).encode());return;
            }
            if(args[0].equals("fixture")){
                DraftLibrary mixed=new DraftLibrary().append(sample("Quiz")).append(new WorksheetDraft())
                    .append(new ReviewerDraft()).append(new RubricDraft()).append(new LessonDraft());
                Files.write(new File(args[1]).toPath(),mixed.encode());return;
            }
            throw new IllegalArgumentException("Unknown command");
        }
        DraftLibrary empty = new DraftLibrary();
        expect(DraftLibrary.decode(empty.encode()).size() == 0, "empty roundtrip");
        QuizDraft complete = sample("Pagsusulit 🌟");
        QuizDraft incomplete = new QuizDraft();
        incomplete.title = "Unfinished";
        QuizReview review = new QuizReview();
        review.approve(complete);
        DraftLibrary one = empty.append(complete);
        DraftLibrary two = one.append(incomplete);
        expect(empty.size() == 0 && one.size() == 1 && two.size() == 2, "immutable append");
        expect(two.open(0).title.equals("Unfinished") && two.open(0).items.get(0).answer == -1, "incomplete recoverable");
        expect(two.open(1).title.equals("Pagsusulit 🌟") && two.open(1).language.equals("Filipino"), "newest first and Unicode");
        expect(!review.authorized(two.open(1)), "review not inherited");
        DraftLibrary mixed=empty.append(new WorksheetDraft()).append(new ReviewerDraft()).append(new RubricDraft()).append(new LessonDraft());
        DraftLibrary merged=two.merge(mixed);
        expect(merged.size()==6&&merged.formatVersion()==4&&two.size()==2,"mixed non-destructive merge");
        expect(merged.merge(mixed)==merged,"duplicate merge no-op");
        expect(merged.openDraft(0).kind().equals("lesson")&&merged.openDraft(5).kind().equals("assessment"),"incoming order and existing preserved");
        DraftLibrary limit=empty;
        for(int i=0;i<DraftLibrary.MAX_ENTRIES;i++)limit=limit.append(new QuizDraft());
        final DraftLibrary mergeFull=limit;
        reject(()->mergeFull.merge(mixed),"merge capacity refusal");
        byte[] original = two.encode();
        expect(Arrays.equals(original, DraftLibrary.decode(original).encode()), "backup exact roundtrip");
        complete.title = "mutated after save";
        expect(two.open(1).title.equals("Pagsusulit 🌟"), "saved snapshot independent");
        QuizDraft reopened = two.open(0);
        reopened.title = "mutation of opened copy";
        expect(two.open(0).title.equals("Unfinished"), "opened copy independent");
        expect(two.remove(0).size() == 1 && two.size() == 2, "immutable deletion");
        expect(two.remove(0).open(0).title.equals("Pagsusulit 🌟"), "correct snapshot deleted");
        expect(two.payloadBytes() == one.payloadBytes() + incomplete.encode().length, "payload accounting");
        expect(Arrays.equals(DraftLibrary.readBounded(new ByteArrayInputStream(original)), original), "bounded read");
        reject(() -> DraftLibrary.readBounded(new ByteArrayInputStream(new byte[DraftLibrary.MAX_BYTES + 1])), "oversized input");
        byte[] wrong = original.clone(); wrong[0] ^= 1;
        reject(() -> DraftLibrary.decode(wrong), "digest tamper");
        reject(() -> DraftLibrary.decode(rehash(wrong)), "wrong magic even with digest");
        int magic = "TEACHMATE-LIBRARY".getBytes(StandardCharsets.US_ASCII).length;
        reject(() -> DraftLibrary.decode(alterInt(original, magic, 2)), "unknown version");
        for (int count : new int[]{-1, 0, 1, 3, 31, Integer.MAX_VALUE})
            reject(() -> DraftLibrary.decode(alterInt(original, magic + 4, count)), "bad count " + count);
        for (int length : new int[]{-1, 0, 1, Integer.MAX_VALUE})
            reject(() -> DraftLibrary.decode(alterInt(original, magic + 8, length)), "bad length " + length);
        reject(() -> DraftLibrary.decode(Arrays.copyOf(original, original.length - 1)), "truncated backup");
        byte[] trailing = Arrays.copyOf(original, original.length + 1);
        reject(() -> DraftLibrary.decode(rehash(trailing)), "trailing data");
        byte[] malformed = original.clone(); malformed[magic + 12] = '[';
        reject(() -> DraftLibrary.decode(rehash(malformed)), "invalid embedded JSON");
        byte[] forged = original.clone();
        String encoded = new String(incomplete.encode(), StandardCharsets.UTF_8);
        int kind = encoded.indexOf("assessment");
        forged[magic + 12 + kind] = 'x';
        reject(() -> DraftLibrary.decode(rehash(forged)), "foreign embedded tool");
        DraftLibrary many = empty;
        for (int i = 0; i < DraftLibrary.MAX_ENTRIES; i++) many = many.append(incomplete);
        expect(DraftLibrary.decode(many.encode()).size() == DraftLibrary.MAX_ENTRIES, "count capacity");
        final DraftLibrary full = many;
        reject(() -> full.append(incomplete), "capacity overflow");
        QuizDraft large = new QuizDraft();
        char[] chars = new char[QuizDraft.MAX_TEXT];
        Arrays.fill(chars, '\u0001');
        String heavy = new String(chars);
        large.title = heavy;
        for (int i = 0; i < QuizDraft.MAX_ITEMS; i++) {
            if (i > 0) large.items.add(new QuizDraft.Item());
            QuizDraft.Item q = large.items.get(i);
            q.question = heavy;
            Arrays.fill(q.choices, heavy);
        }
        DraftLibrary heavyLibrary = empty.append(large);
        expect(heavyLibrary.payloadBytes() > DraftLibrary.MAX_PAYLOAD / 2, "large payload fixture");
        reject(() -> heavyLibrary.append(large), "total payload limit");
        File folder = Files.createTempDirectory("teachmate-library-contract").toFile();
        try {
            LibraryStore store = new LibraryStore(folder);
            expect(store.inspect().library.size() == 0, "missing store empty");
            store.append(incomplete);
            LibraryStore.Current first = store.inspect();
            expect(first.library.size() == 1, "first save");
            store.append(sample("Second"));
            LibraryStore.Current second = new LibraryStore(folder).inspect();
            expect(second.library.size() == 2 && second.library.open(0).title.equals("Second"), "reopened disk state");
            reject(() -> store.replace(first, empty), "stale deletion/restore");
            expect(store.inspect().library.size() == 2, "stale write retains state");
            store.replace(second, second.library.remove(0));
            expect(store.inspect().library.size() == 1, "confirmed removal");
            byte[] before = Files.readAllBytes(new File(folder,"teachmate-library-v1.tmlib").toPath());
            File pending = new File(folder, "teachmate-library-v1.pending");
            expect(pending.mkdir(), "simulate unavailable pending write");
            Files.write(new File(pending, "hold").toPath(), new byte[]{1});
            reject(() -> store.append(sample("should not save")), "failed write");
            expect(Arrays.equals(before, Files.readAllBytes(new File(folder,"teachmate-library-v1.tmlib").toPath())), "failed write preserves exact prior file");
            Files.delete(new File(pending,"hold").toPath());
            Files.delete(pending.toPath());
            store.replace(store.inspect(), two);
            expect(Arrays.equals(store.inspect().library.encode(), original), "restore exact backup");
            File persisted = new File(folder,"teachmate-library-v1.tmlib");
            Files.write(persisted.toPath(), wrong);
            LibraryStore.Current corrupt = store.inspect();
            expect(corrupt.corrupt(), "corrupt state detected");
            reject(() -> store.append(sample("must not overwrite")), "append to corrupt store");
            expect(Arrays.equals(Files.readAllBytes(persisted.toPath()), wrong), "corrupt data preserved until explicit restore");
            store.replace(corrupt, two);
            expect(store.inspect().library.size() == 2, "explicit valid recovery of corrupt store");
            Files.write(persisted.toPath(), new byte[DraftLibrary.MAX_BYTES + 1]);
            reject(store::inspect, "oversized private store");
            reject(() -> store.replace(second, two), "oversized storage never overwritten");
        } finally {
            try (java.util.stream.Stream<java.nio.file.Path> paths = Files.walk(folder.toPath())) {
                paths.sorted(Comparator.reverseOrder()).forEach(p -> { try { Files.delete(p); } catch(IOException e) { throw new RuntimeException(e); } });
            }
        }
        System.out.println("PASS " + checks + " private library and backup contracts");
    }
}
