# TeachMate private library formats v1, v2 and v3

Android Alpha.3 adds a distinct **private** whole-library backup, not a classroom export or desktop interchange file. Alpha.4 also supports worksheets; Alpha.5 adds reviewers and rubrics. Individual teaching snapshots remain the corresponding strict desktop schema-1 JSON. The current editor is never automatically saved. Only explicit library Save creates a new immutable snapshot, including unfinished work. Up to 30 snapshots, newest first, with a combined maximum of 8,388,608 bytes of JSON payload. The user can browse, preview, explicitly reopen or delete a snapshot. Opening a snapshot replaces the editor, switches to the appropriate tool when necessary, and invalidates teacher-review authorization. Deleting or restoring the library does not change the current editor.

## File and validation
All integers are unsigned-equivalent positive bounded 32-bit big-endian values (the decoder explicitly rejects negative/overflow values).
- ASCII magic `TEACHMATE-LIBRARY` (17 bytes).
- Version integer 1 for quiz-only or empty libraries, 2 for libraries containing at least one worksheet and no reviewer/rubric, 3 for libraries containing reviewer/rubric; entry-count integer 0–30. Version 1 entries must all be assessments. Version 2 entries may be assessment or worksheet and must include at least one worksheet. Version 3 contains at least one reviewer or rubric and may include all four kinds. The version is determined by content, not the running app version.
- For each entry: length integer followed by the exact validated UTF-8 schema-1 assessment, worksheet, reviewer or rubric JSON bytes; aggregate payload ≤8 MiB.
- 32-byte SHA-256 digest of every preceding byte. No extra data, paths, compression, executable entries, account metadata or review state.
- Read size is bounded before decoding. Every entry uses the strict draft codec. Unknown version/tool, invalid UTF-8/JSON, excess count/length/payload, truncation, trailing data and digest mismatches are refused. SHA-256 detects corruption, not malicious authorship or encryption. The backup may contain answer keys and is **plaintext**. Keep it private.

## Persistence and recovery
- One app-private file (`getNoBackupFilesDir()/teachmate-library-v1.tmlib`) with a transient adjacent pending file. A completed pending write is flushed/synced then atomically renamed with replace; no non-atomic fallback. Concurrent library operations in the process are serialized; deletion or restore compares the exact presented file revision. A stale revision refuses replacement. A failed write leaves the previous library; power-loss durability of the directory rename is not independently tested.
- Normal save refuses a corrupt library. A valid backup may replace bounded corrupt data only after explicit confirmation. Oversized/unreadable existing data fails closed rather than automatically deleting it.
- The local-only Android picker creates/opens `teachmate-private-library.tmlib` (v1 quiz-only) or `teachmate-private-library-v2.tmlib` (v2 mixed), or `teachmate-private-library-v3.tmlib` (v3 reviewer/rubric); the user chooses the document provider. A failed external write may leave a partial file. Restore validates the complete candidate and shows counts before replacing the entire library, not merging. Cancel/invalid data retains library and editor. External backups are never silently updated or deleted.
- App-private storage is removed by uninstall or app-data clearing. Android automatic backup stays disabled. An external backup may survive uninstall depending on the selected provider. Preserve it before replacing debug APKs with differently signed builds.
- No network or new Android permissions, analytics, external dependencies or production signing. No encryption promise; the app sandbox is the local access boundary.


## Backward compatibility
Alpha.4 can read and restore existing quiz-only v1 backups byte-for-byte, without migration on read. Adding the first worksheet creates a version 2 library; deleting the last worksheet returns to v1. Alpha.3 cannot read version 2: preserve a separate v1 backup before changing debug versions. Restore of either format is explicit and replaces the whole library, not the editor. The fixed private filename is retained to discover existing libraries; its content header determines the version. SHA-256 is not a signature or encryption.

Alpha.5 reads v1 and v2 byte-for-byte. Adding a reviewer/rubric produces v3. Removing the last reviewer/rubric returns to v2 when worksheets remain, otherwise v1. Earlier apps cannot read v3; keep a compatible earlier backup separately. Incomplete reviewer/rubric entries remain recoverable, not export-approved.
