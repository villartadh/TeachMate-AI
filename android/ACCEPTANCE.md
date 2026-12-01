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
