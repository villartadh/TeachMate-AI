package org.teachmate.offline;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;

/** Private atomic library persistence; all writers use a compare-before-commit revision. */
public final class LibraryStore {
    private final File file;

    public LibraryStore(File directory) {
        file = new File(directory, "teachmate-library-v1.tmlib");
    }
    public static final class Current {
        public final DraftLibrary library; // null for corrupt but bounded existing file
        private final byte[] revision;     // null only when file does not exist
        private Current(DraftLibrary library, byte[] revision) {
            this.library = library; this.revision = revision;
        }
        public boolean corrupt() { return library == null; }
    }

    public Current inspect() throws IOException {
        synchronized (LibraryStore.class) { return read(); }
    }
    private Current read() throws IOException {
        if (Files.notExists(file.toPath())) return new Current(new DraftLibrary(), null);
        final byte[] bytes;
        try (FileInputStream input = new FileInputStream(file)) { bytes = DraftLibrary.readBounded(input); }
        byte[] revision = DraftLibrary.sha256(bytes, bytes.length);
        try { return new Current(DraftLibrary.decode(bytes), revision); }
        catch (IllegalArgumentException corrupt) { return new Current(null, revision); }
    }
    /** A normal save must not overwrite corrupt data or silently discard previous snapshots. */
    public DraftLibrary append(TeachingDraft draft) throws IOException {
        synchronized (LibraryStore.class) {
            Current current = read();
            if (current.corrupt()) throw new IOException("Private library is corrupt");
            DraftLibrary next = current.library.append(draft);
            write(next);
            return next;
        }
    }
    /** Replacement/deletion requires the exact catalog revision that was presented to the teacher. */
    public void replace(Current expected, DraftLibrary next) throws IOException {
        synchronized (LibraryStore.class) {
            Current actual = read();
            if (expected == null || !same(expected.revision, actual.revision))
                throw new IOException("Private library changed; review it again");
            write(next);
        }
    }
    private static boolean same(byte[] a, byte[] b) {
        return a == null || b == null ? a == b : MessageDigest.isEqual(a, b);
    }
    private void write(DraftLibrary next) throws IOException {
        final byte[] bytes = next.encode();
        File directory = file.getParentFile();
        if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("Private library unavailable");
        // Fixed adjacent pending name; serialized writers never expose an incomplete new state.
        // A process death may leave a private pending file; the next write replaces it.
        File temporary = new File(directory, "teachmate-library-v1.pending");
        try {
            try (FileOutputStream output = new FileOutputStream(temporary)) {
                output.write(bytes);
                output.getFD().sync();
            }
            // No non-atomic fallback: failure preserves the previous complete library.
            Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            if (temporary.exists()) temporary.delete();
        }
    }
}
