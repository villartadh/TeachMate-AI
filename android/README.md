# TeachMate AI Offline for Android — 0.1.0-alpha.1 candidate

A distinct native Android client, initially limited to manual multiple-choice quiz drafting. It does not embed a browser, depend on the desktop server, or call a model provider. This is not feature parity with the desktop tools or a release-ready APK.

## Implemented
- Native title, English/Filipino draft-language selection, question and four-choice editing, optional correct answer, 1–50 question navigation/add/delete.
- Explicit system document picker save/open; bounded UTF-8 schema-1 assessment private draft compatible with the desktop Alpha.21+ format. Reject wrong kind, malformed input, unknown/review fields, duplicates in JSON object keys, invalid Unicode and oversized data. Incomplete/duplicate question content is recoverable, not classroom-ready.
- Replacement requires confirmation after validation. Cancellation or invalid input keeps current edits. No automatic disk persistence, network permission, analytics, embedded credential, Android backup, shared-storage permissions or provider calls. Document picker requests local-only; the selected document provider is still controlled by Android/the user. Files contain answer keys, so keep them private.
- Manual review and classroom export are on the desktop. No DOCX export, worksheet/reviewer/rubric/lesson authoring, in-app library, live AI, platform release signing, Play Store promotion or physical-device acceptance yet.
- In-memory session survives ordinary orientation changes; process death/exit can lose unsaved edits. Explicitly save a file before leaving. A failed user-selected file write may leave a partial file; current in-memory content remains.

## Build and acceptance
JDK 17, Gradle 8.9, Android Gradle Plugin 8.7.3, compile/target SDK API 35, build-tools 35.0.0, min API 26. Build locally with `gradle -p android --no-daemon :app:assembleDebug` when repositories are available. The initial hosted run failed on Maven Central HTTP 429 before Android compilation, so the hosted gate uses preinstalled SDK tools and javac: `bash android/build-debug-apks.sh NEW_OUTPUT_DIR`. Both use throwaway debug signing; SDK-only builds create a temporary key and delete it, which is not production signing material. No new app runtime libraries. Gradle/Android lint is not run by the SDK-only gate.

The dedicated branch workflow runs standalone Java contracts, exact desktop TypeScript interoperability, SDK-only Java compilation, AAPT2 packaging, D8, alignment, debug signature and no-permission checks, and separately the API 35 emulator with networking disabled (native launch, codec, question navigation/cancellation/URI refusal). Actual document-provider save/open confirmation, rotation and accessibility/device acceptance remain separate pending gates. Build/test status is only confirmed from the exact commit's completed run, not this README.

Official tooling and document picker references:
- https://developer.android.com/build/releases/agp-8-7-0-release-notes
- https://developer.android.com/training/data-storage/shared/documents-files

Desktop Alpha.22 source and release markers are not modified by this Android branch.

SDK tools: https://developer.android.com/tools/aapt2, https://developer.android.com/tools/d8, https://developer.android.com/tools/apksigner.


## Verified Android engineering checkpoint

Android 0.1.0-alpha.1 exact tested source b98cbb9c2fe68d292f61c7c312ae03471e7582bb, tree dc0264a268d73b23df9c96005bd37e27a91933b3, run 46553622909 SUCCESS: build job 142323050023, real API 35 emulator job 142323269496 all steps passed. 34 JDK 17 contract assertions, three exact desktop round trips, five shared rejection fixtures; direct SDK compile/D8/debug signing/permission check PASS. Both APKs installed with Wi-Fi and mobile data disabled; actual native activity launch, codec, add, navigation, retention, cancellation and unsupported URI boundary passed (INSTRUMENTATION_CODE -1). APK artifact 15441503834 independently downloaded; outer SHA256 89ecaf7dec2ed9ee6fc5b2dec0f463b32d317a31158a21cd79fa510bb8afa794, inner APK SHA256 5587c1ddb45b56e1710a74ff41467cdc8e7c45eb3c31c6647083a54138e42e80, 25,003 bytes, exact provenance, CRC and inventory PASS. Emulator evidence artifact 15442028238 independently downloaded, outer SHA256 d2c99890fbaafe8864b4a3a4daafbb11a470a9c15c06f306fe3b015bf1eef699, smoke marker PASS. Android API 26 minimum / 35 target, ephemeral debug certificate (not stable release signing). Actual SAF provider save/open, cancellation of replacement after valid file preview, rotation/accessibility and physical-device acceptance NOT RUN; Gradle lint NOT RUN. Next engineering: exercise real document-picker/provider I/O, validate import retention and review-gated exports, then extend toolkit/library. Preserve desktop Alpha.22 and pinned handoff, main and hourly schedule unchanged. No merge, deployment, production signing or paid calls.


## Android 0.1.0-alpha.2 candidate

Android 0.1.0-alpha.2 candidate: explicit teacher review for complete distinct questions/choices, selected answers and language; review authorization is memory-only and exact-source fingerprint bound, cleared by edits or successful draft replacement. Separate student and teacher text copies use native Storage Access Framework; desktop byte-identical formats (answer key appended only to teacher copy). Private draft remains schema 1, including incomplete work; no permission, storage migration, account or live provider. Android version identity is centralized in android/VERSION and VERSION_CODE for SDK and Gradle. Local 34 draft + 24 review assertions, 3 draft round trips/5 draft rejects, 2 desktop-exact student/teacher pairs/5 review refusals PASS; SDK APK compile and real DocumentsUI save/open/cancel/replace, invalid refusal and independent synthetic Downloads byte check require exact-source hosted CI. Alpha.1 validated APK remains prior candidate; no Gradle lint, physical-device/native Word/classroom acceptance, stable signing, store or deployment claim.
