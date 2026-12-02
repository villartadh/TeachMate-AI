package org.teachmate.offline;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Versioned, bounded library snapshots. Each entry is an ordinary schema-1 teaching
 * draft, without review approval. No paths, executable data or platform metadata.
 * SHA-256 detects accidental corruption, not authenticity or confidentiality.
 */
public final class DraftLibrary {
    public static final int MAX_ENTRIES = 30;
    public static final int MAX_PAYLOAD = 8 * 1024 * 1024;
    private static final byte[] MAGIC = "TEACHMATE-LIBRARY".getBytes(StandardCharsets.US_ASCII);
    private static final int QUIZ_VERSION = 1, MIXED_VERSION = 2, TOOLKIT_VERSION = 3, LESSON_VERSION = 4, DIGEST = 32;
    private static final int HEADER = MAGIC.length + 8;
    public static final int MAX_BYTES = HEADER + MAX_ENTRIES * 4 + MAX_PAYLOAD + DIGEST;
    private final List<byte[]> entries;
    private final int payloadBytes, worksheetCount, advancedCount, lessonCount;

    public DraftLibrary() { this(Collections.emptyList(), 0, 0, 0, 0); }
    private DraftLibrary(List<byte[]> entries, int payloadBytes, int worksheetCount, int advancedCount, int lessonCount) {
        this.entries = Collections.unmodifiableList(entries);
        this.payloadBytes = payloadBytes;
        this.worksheetCount = worksheetCount;
        this.advancedCount = advancedCount;
        this.lessonCount = lessonCount;
    }
    public int size() { return entries.size(); }
    public int formatVersion() { return lessonCount > 0 ? LESSON_VERSION : advancedCount > 0 ? TOOLKIT_VERSION : worksheetCount > 0 ? MIXED_VERSION : QUIZ_VERSION; }
    private static boolean advanced(TeachingDraft draft) { return "reviewer".equals(draft.kind()) || "rubric".equals(draft.kind()); }
    public int payloadBytes() { return payloadBytes; }

    /** Decode anew on every open, so approval cannot be inherited from any previous draft. */
    public QuizDraft open(int position) { return QuizDraft.decode(entries.get(position)); }
    public TeachingDraft openDraft(int position) { return TeachingDraft.decode(entries.get(position)); }
    public DraftLibrary append(TeachingDraft draft) {
        byte[] bytes = draft.encode();
        if (size() >= MAX_ENTRIES || bytes.length > MAX_PAYLOAD - payloadBytes)
            throw new IllegalArgumentException("Private library capacity reached");
        List<byte[]> next = new ArrayList<>(entries);
        next.add(0, bytes);
        return new DraftLibrary(next, payloadBytes + bytes.length, worksheetCount + ("worksheet".equals(draft.kind()) ? 1 : 0), advancedCount + (advanced(draft) ? 1 : 0), lessonCount + ("lesson".equals(draft.kind()) ? 1 : 0));
    }
    /** Non-destructive, content-based snapshot merge. Candidate is immutable and capacity checked. */
    public DraftLibrary merge(DraftLibrary incoming) {
        java.util.Set<String> seen=new java.util.HashSet<>();
        for(int i=0;i<size();i++)seen.add(new String(openDraft(i).encode(),StandardCharsets.UTF_8));
        List<TeachingDraft> additions=new ArrayList<>();
        for(int i=0;i<incoming.size();i++){
            TeachingDraft draft=incoming.openDraft(i);
            if(seen.add(new String(draft.encode(),StandardCharsets.UTF_8)))additions.add(draft);
        }
        DraftLibrary next=this;
        for(int i=additions.size()-1;i>=0;i--)next=next.append(additions.get(i));
        return next;
    }
    public DraftLibrary remove(int position) {
        List<byte[]> next = new ArrayList<>(entries);
        int removed = next.remove(position).length;
        TeachingDraft draft = openDraft(position);
        return new DraftLibrary(next, payloadBytes - removed, worksheetCount - ("worksheet".equals(draft.kind()) ? 1 : 0), advancedCount - (advanced(draft) ? 1 : 0), lessonCount - ("lesson".equals(draft.kind()) ? 1 : 0));
    }
    public byte[] encode() {
        ByteBuffer out = ByteBuffer.allocate(HEADER + size() * 4 + payloadBytes + DIGEST);
        out.put(MAGIC).putInt(formatVersion()).putInt(size());
        for (byte[] entry : entries) out.putInt(entry.length).put(entry);
        byte[] bytes = out.array();
        out.put(sha256(bytes, bytes.length - DIGEST));
        return bytes;
    }
    public static DraftLibrary decode(byte[] bytes) {
        require(bytes != null && bytes.length >= HEADER + DIGEST && bytes.length <= MAX_BYTES);
        int end = bytes.length - DIGEST;
        require(MessageDigest.isEqual(sha256(bytes, end), Arrays.copyOfRange(bytes, end, bytes.length)));
        ByteBuffer in = ByteBuffer.wrap(bytes, 0, end);
        for (byte value : MAGIC) require(in.get() == value);
        int version = in.getInt();
        require(version == QUIZ_VERSION || version == MIXED_VERSION || version == TOOLKIT_VERSION || version == LESSON_VERSION);
        int count = in.getInt();
        require(count >= 0 && count <= MAX_ENTRIES);
        List<byte[]> entries = new ArrayList<>();
        int payload = 0, worksheets = 0, advanced = 0, lessons = 0;
        for (int i = 0; i < count; i++) {
            require(in.remaining() >= 4);
            int length = in.getInt();
            require(length > 0 && length <= QuizDraft.MAX_BYTES && length <= MAX_PAYLOAD - payload && length <= in.remaining());
            byte[] entry = new byte[length];
            in.get(entry);
            TeachingDraft draft = TeachingDraft.decode(entry); // strict schema, no review state
            if ("worksheet".equals(draft.kind())) worksheets++;
            if (advanced(draft)) advanced++;
            if ("lesson".equals(draft.kind())) lessons++;
            entries.add(entry);
            payload += length;
        }
        require(!in.hasRemaining());
        require(version == (lessons > 0 ? LESSON_VERSION : advanced > 0 ? TOOLKIT_VERSION : worksheets > 0 ? MIXED_VERSION : QUIZ_VERSION));
        return new DraftLibrary(entries, payload, worksheets, advanced, lessons);
    }
    public static byte[] readBounded(InputStream source) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int n; (n = source.read(buffer)) != -1;) {
            if (n > MAX_BYTES - output.size()) throw new IOException("Library exceeds size limit");
            output.write(buffer, 0, n);
        }
        return output.toByteArray();
    }
    static byte[] sha256(byte[] bytes, int count) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(bytes, 0, count);
            return digest.digest();
        } catch (NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
    private static void require(boolean ok) {
        if (!ok) throw new IllegalArgumentException("Invalid TeachMate private library backup");
    }
}
