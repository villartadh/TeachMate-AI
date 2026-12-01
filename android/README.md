# TeachMate AI Offline for Android — 0.1.0-alpha.1 candidate

A distinct native Android client, initially limited to manual multiple-choice quiz drafting. It does not embed a browser, depend on the desktop server, or call a model provider. This is not feature parity with the desktop tools or a release-ready APK.

## Implemented
- Native title, English/Filipino draft-language selection, question and four-choice editing, optional correct answer, 1–50 question navigation/add/delete.
- Explicit system document picker save/open; bounded UTF-8 schema-1 assessment private draft compatible with the desktop Alpha.21+ format. Reject wrong kind, malformed input, unknown/review fields, duplicates in JSON object keys, invalid Unicode and oversized data. Incomplete/duplicate question content is recoverable, not classroom-ready.
- Replacement requires confirmation after validation. Cancellation or invalid input keeps current edits. No automatic disk persistence, network permission, analytics, embedded credential, Android backup, shared-storage permissions or provider calls. Document picker requests local-only; the selected document provider is still controlled by Android/the user. Files contain answer keys, so keep them private.
- Manual review and classroom export are on the desktop. No DOCX export, worksheet/reviewer/rubric/lesson authoring, in-app library, live AI, platform release signing, Play Store promotion or physical-device acceptance yet.
- In-memory session survives ordinary orientation changes; process death/exit can lose unsaved edits. Explicitly save a file before leaving. A failed user-selected file write may leave a partial file; current in-memory content remains.

## Build and acceptance
JDK 17, Gradle 8.9, Android Gradle Plugin 8.7.3, compile/target SDK API 35, build-tools 35.0.0, min API 26. Gradle debug signing uses an ephemeral runner-managed test key; no production signing material. Build with `gradle -p android --no-daemon :app:assembleDebug`. No new app runtime libraries.

The dedicated branch workflow runs standalone Java contracts, exact desktop TypeScript interoperability, APK compile/lint/signature/no-permission checks, and separately the API 35 emulator with networking disabled (native launch, codec, question navigation/cancellation/URI refusal). Actual document-provider save/open confirmation, rotation and accessibility/device acceptance remain separate pending gates. Build/test status is only confirmed from the exact commit's completed run, not this README.

Official tooling and document picker references:
- https://developer.android.com/build/releases/agp-8-7-0-release-notes
- https://developer.android.com/training/data-storage/shared/documents-files

Desktop Alpha.22 source and release markers are not modified by this Android branch.
