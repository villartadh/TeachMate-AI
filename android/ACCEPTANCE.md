# Android physical-device acceptance — Alpha.2

Status: NOT RUN. Use only synthetic quiz data on a test device; do not use real student records. The SDK-only APK uses an ephemeral debug signing key, not a production key. A prior debug APK signed with another key may not accept an in-place upgrade; preserve any user-selected private drafts before uninstalling or replacing a debug installation. Do not remove an existing installation without the operator's consent.

## Device and offline workflow
- Confirm the exact CI artifact SHA256 and source commit before installing. Record device model, Android API, locale, font scale and tested APK hash.
- On an authorized test device (minimum API 26), install the debug APK locally. Switch off Wi-Fi and mobile data; launch it and confirm no sign-in, network permissions or provider call is required.
- Draft an English synthetic quiz with at least two questions; leave a question incomplete. Save a private JSON snapshot to a user-selected local folder, reopen it, and check title, each question, choices and answers. Verify Cancel leaves current unsaved edits intact.
- Finish all questions; verify review is refused for missing answers and duplicate choices. Correct them, explicitly confirm teacher review, then export student and teacher text to separately named local files. Verify student output contains no appended answer key; teacher output contains correct answer key. Verify any edit or successful replacement relocks export.
- Open an invalid JSON or student text and check that the current draft/review remains intact. Cancel the system picker, and confirm the current draft remains. Save private drafts before leaving; unsaved edits are not automatically persisted after process death.
- Repeat with a Filipino quiz and accent/Unicode input. Exercise portrait and landscape, large font scale, TalkBack, and touch targets. Verify process-death recovery by explicitly reopening a saved file.
- Record observed results and screenshots with only synthetic content. Document any accessibility, storage-provider or platform differences. No classroom acceptance, platform signing, release or publication follows solely from this checklist.

## Remaining acceptance
Physical-device acceptance, Gradle/Android lint (SDK-only hosted gate does not run lint), native DOCX integration, toolkit parity, offline library and backups, classroom/operator acceptance, stable release signing and public distribution remain separate gates.


## Alpha.3 private library checks (NOT RUN)
- Explicitly save a completed reviewed synthetic draft and an incomplete draft as separate snapshots. Verify later unsaved edits do not alter either snapshot. Reopen both after closing or force-stopping the app; review must be locked for reopened content.
- Export a full .tmlib backup into a user-selected local folder. Cancel and confirm a snapshot deletion; verify the current editor is untouched. Cancel and confirm library restoration after previewing counts; restoration replaces the entire saved library, not the editor. Verify an invalid file is refused and the existing library is retained.
- Retain a separate backup before debug APK replacement/uninstall. App-private data disappears on uninstall/clear storage; backup contains answers in plaintext. Verify backup availability and restoration on an authorized device. Do not remove existing app data without consent.


## Alpha.4 native worksheet checks (NOT RUN on physical devices)
- Switch quiz/worksheet with confirmation; Cancel retains unsaved data. Create English and Filipino worksheets, add/navigate/delete activities, edit instructions and answers. Check review is refused when incomplete or duplicate and that edits clear approval.
- Export student/teacher text via local picker; verify only the teacher copy appends expected answers. Save worksheet schema-1 JSON, reopen by confirmation, reject quiz or malformed file in worksheet editor.
- Save complete and incomplete worksheet plus quiz snapshots, export v2 mixed backup, restore old v1 quiz-only backup and restore mixed backup explicitly; verify cross-tool reopen and review reset. Keep separate backups before debug APK changes. Test font scaling, orientation, screen reader, and physical document provider. Native DOCX remains pending.

## Alpha.5 extension (NOT RUN on physical devices)
- Switch to reviewer and rubric; verify overview/concepts, fixed rubric levels and 2–8 criteria, scrolling, large font, screen reader and orientation on authorized test devices.
- Review incomplete/duplicate fields, confirm review, export single text documents, edit to relock, save/reopen private JSON and v3 backup; confirm earlier v1/v2 backups still restore. Confirm cross-tool reopen resets review and leaves current editor unchanged on cancellation. Verify no personal student data or network needed.

## Alpha.6 Word export extension (NOT RUN on physical devices)
- Confirm all four writers open their Word documents in an authorized local Word-capable app. Test both languages, long wrapped rubric descriptors and multiple pages with repeated headings; inspect print layout. Teacher keys are separate pages; check student packages contain no marking or expected answers. Cancel Word picker and verify review retained; edit/reopen and verify text and Word buttons relock. Verify no network or new permission and no private content sent to another provider without user action.

Hosted engineering validation PASS; physical-device and Microsoft Word acceptance remain NOT RUN. See [Alpha.6 evidence](../docs/evidence/android-native-alpha6-2026-12-01.md).


## Alpha.7 native lesson planner
Physical device acceptance remains NOT RUN. Use both ILAW/DLL and English/Filipino, all grade/subject selections, long multiline section content, 1–20 list items, cancel list removal, navigate all twelve sections and check text retention. Review must refuse empty sections and relock on any metadata/content/language edit or reopen. Test native private draft and single-record desktop lesson backup transfer, cancel/reject without data loss, and v1/v2/v3/v4 restore with cross-tool reopening. Verify actual Word/text content, page flow, classroom suitability and print in local Word-capable software. Desktop import/export is private copy transfer, not synchronization; no official form acceptance claimed. Test non-Latin text and talkback, rotation and process restart.

Hosted Alpha.7 engineering acceptance PASS. Physical, Microsoft Word, classroom/print and native visual/accessibility acceptance remain NOT RUN. See [Alpha.7 evidence](../docs/evidence/android-native-alpha7-2026-12-01.md).


## Alpha.8 PDF, Android print and navigation extension

Hosted SDK build, API35 emulator with Wi-Fi/data disabled, all five tools, review gating, local PDF files, print dialog launch/cancel, actual page range renderer, restart and independent PDF inspection PASS. Physical acceptance NOT RUN. Verify keyboard/large type/rotation/TalkBack and sticky navigation; jump offscreen items/sections, retain unsaved data and review if unchanged. Verify all seven PDFs in local viewer with both languages, long multiline content, blank scores and student/teacher answer-key separation; test unsupported characters and size refusal. Confirm Android print selection (Save as PDF and authorized physical printer), Letter/A4, portrait/landscape, page ranges, cancellation and selected-copy content. Print service may have its own connectivity; use synthetic data only. No automatic print. See [Alpha.8 evidence](../docs/evidence/android-native-alpha8-2026-12-01.md).


## Alpha.9 preview, selected paper, and accessibility extension

Hosted API35 engineering gate PASS; physical acceptance NOT RUN. Use only synthetic records. On physical Android API26+ verify all reviewed tools can preview, navigate pages, read page text, switch paper/orientation, cancel without editing or exporting, save the chosen media with SAF, and confirm a teacher/private copy only after explicit selection. Test screen reader focus order, all field labels, 200% font scaling or maximum available setting, keyboard, landscape and rotation, scroll reachability (including Legal portrait page), review invalidation, private library reopen, and leaving an unsaved editor. Verify all six paper/orientation sizes in an independent viewer; verify blank scores and answer-key separation in English and Filipino. Select Android system Save as PDF and an authorized physical printer, check printer service paper/margin overrides, requested page ranges and output, cancellation, and no unexpected auto-print. This system-print acceptance is separate from the verified SAF PDF save. Review Word and classroom suitability and debug install/update behavior; no production signing claim. See [Alpha.9 evidence](../docs/evidence/android-native-alpha9-2026-12-01.md).


## Alpha.10 offline templates extension

Physical acceptance NOT RUN. Use synthetic topics and general learner context without names or records. On a physical API26+ device open Start offline template in each tool, select English or Filipino and permitted item counts, confirm 120-character topic and optional 500-character lesson context limits, empty topic refusal, scroll and keyboard access, TalkBack field labels and proposal text, and cancel both dialogs without replacing any unsaved or reviewed draft. Confirm preview explicitly marks missing fields, warns about replacement and is not classroom output; apply a proposal and verify correct draft type, metadata, incomplete choices/answer keys, activities, explanations, rubric descriptors and lesson competency/materials. Confirm all classroom text/Word/PDF/print actions stay locked until completion and explicit teacher review; verify editing/reopen relocks. Save/reopen local private draft and confirm private library snapshots do not change implicitly. Test file-picker cancellation, portrait/landscape, large fonts and accessibility. Templates are suggestions, not AI inference or official curriculum alignment. Real-device, classroom/Word/printer and production signing acceptance remain separate.

Hosted engineering PASS. See [Alpha.10 evidence](../docs/evidence/android-native-alpha10-2026-12-01.md).

## Alpha.11 source-assisted drafting extension

Physical acceptance NOT RUN. With only synthetic or teacher-approved non-personal source material, open Draft from teacher source in each workspace. Enter one concept | explanation per line (rubric: criterion | highest performance descriptor), 4–8 rows for quiz, 2–8 for rubric, 1–8 otherwise, topic up to 120 characters, source up to 4,000 characters, term up to 100 and explanation up to 280; check malformed, duplicate/conflicting, missing and oversized input refusal and retention. Check English/Filipino prompt selection (source copied, not translated or verified), scrolling with keyboard, TalkBack/large fonts, private preview including proposed answer letters, cancellation retaining reviewed drafts, explicit apply clearing review, editing/reopen clearing review, private save and reopen, and no implicit library writes. Complete lower rubric levels and lesson competency/materials; check all classroom outputs remain unavailable until explicit teacher review, including structurally complete quiz/worksheet/reviewer. Confirm exact teacher facts and quiz student/teacher answer-key separation, local destination and export cancellation. For physical-device model work, record device model, Android API/ABI, RAM, available storage, thermals and acceptable response time; no model is bundled and no inference performance is currently established. Preserve manual workflow and no-network permission boundary. Do not use real student records.

Hosted engineering PASS; see [Alpha.11 evidence](../docs/evidence/android-native-alpha11-2026-12-01.md).

## Alpha.12 offline device evidence extension

Physical acceptance NOT RUN. Open **Offline AI device check** from each teaching workspace, with an existing unsaved or reviewed synthetic draft. Confirm current Android API/ABI, memory, storage, charging, thermal/power observations against device information where available. Run baseline on a cool device only; confirm three timings or explicit safety refusal, cancellation, no stale/partial results, foreground exit, orientation, large fonts/TalkBack and return to the same editor with unchanged review. This is a fixed single-thread Java workload, not a model throughput measure. Optional candidate integrity check: use a teacher/operator-selected local GGUF v3 file and trusted publisher SHA-256; check matching digest, mismatched digest, unsupported header, cancelled picker and cancellation of a large file read. The stream is bounded at 4 GiB, but provider I/O cancellation occurs only at read boundaries; an unresponsive provider may delay cancellation. No tensor parsing, license/authenticity or runtime compatibility validation. Explicitly save a private JSON evidence report; inspect field whitelist and verify no teaching data, file path/name/URI, account IDs or serial identifiers. Device model and aggregate hardware metrics are included; share only if desired. No network permission, no automatic upload or saving. No actual model inferred yet. Physical device, classroom, Word/printer/TalkBack and stable release signing remain separate gates.

Hosted engineering PASS; see [Alpha.12 evidence](../docs/evidence/android-native-alpha12-2026-12-01.md).
