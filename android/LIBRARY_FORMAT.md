# TeachMate private library format v1

Android Alpha.3 adds a distinct **private** whole-library backup, not a classroom export or desktop interchange file. Individual quiz snapshots remain the existing strict schema-1 JSON. The current editor is never automatically saved. Only explicit library Save creates a new immutable snapshot, including unfinished work. Up to 30 snapshots, newest first, with a combined maximum of 8,388,608 bytes of JSON payload. The user can browse, preview, explicitly reopen or delete a snapshot. Opening a snapshot replaces the editor and invalidates teacher-review authorization. Deleting or restoring the library does not change the current editor.

## File and validation
All integers are unsigned-equivalent positive bounded 32-bit big-endian values (the decoder explicitly rejects negative/overflow values).
- ASCII magic `TEACHMATE-LIBRARY` (17 bytes).
- Version integer 1; entry-count integer 0–30.
- For each entry: length integer followed by the exact validated UTF-8 schema-1 assessment JSON bytes; aggregate payload ≤8 MiB.
- 32-byte SHA-256 digest of every preceding byte. No extra data, paths, compression, executable entries, account metadata or review state.
- Read size is bounded before decoding. Every entry uses the strict draft codec. Unknown version/tool, invalid UTF-8/JSON, excess count/length/payload, truncation, trailing data and digest mismatches are refused. SHA-256 detects corruption, not malicious authorship or encryption. The backup may contain answer keys and is **plaintext**. Keep it private.

## Persistence and recovery
- One app-private file (`getNoBackupFilesDir()/teachmate-library-v1.tmlib`) with a transient adjacent pending file. A completed pending write is flushed/synced then atomically renamed with replace; no non-atomic fallback. Concurrent library operations in the process are serialized; deletion or restore compares the exact presented file revision. A stale revision refuses replacement. A failed write leaves the previous library; power-loss durability of the directory rename is not independently tested.
- Normal save refuses a corrupt library. A valid backup may replace bounded corrupt data only after explicit confirmation. Oversized/unreadable existing data fails closed rather than automatically deleting it.
- The local-only Android picker creates/opens `teachmate-private-library.tmlib`; the user chooses the document provider. A failed external write may leave a partial file. Restore validates the complete candidate and shows counts before replacing the entire library, not merging. Cancel/invalid data retains library and editor. External backups are never silently updated or deleted.
- App-private storage is removed by uninstall or app-data clearing. Android automatic backup stays disabled. An external backup may survive uninstall depending on the selected provider. Preserve it before replacing debug APKs with differently signed builds.
- No network or new Android permissions, analytics, external dependencies or production signing. No encryption promise; the app sandbox is the local access boundary.
