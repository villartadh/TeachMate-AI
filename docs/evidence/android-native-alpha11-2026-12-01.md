# Android native Alpha.11 — verified engineering checkpoint — 2026-12-01

## Exact source and CI

- Source `6c60b2d1478b18cbfbc54e94ee28125e07b3dab0`, tree `43911c7e99ed04923a27857e32f1f5b9f1dbf8ef`, parent verified Alpha.10 record `a5e5b04696c3eb6148cd8806ae88355c7389b10a`.
- [Run 46606587007](https://github.com/villartadh/TeachMate-AI/actions/runs/46606587007) SUCCESS at that exact source on the first hosted attempt. Build job 142500809466 and actual API35 x86_64 emulator job 142501120707: every step success. JDK17/SDK35, API26 min, versionName 0.1.0-alpha.11 and versionCode 11, SDK-only D8/AAPT2 alignment/debug signatures and zero declared or implied permissions. Both APKs installed; Wi-Fi/mobile data disabled. Smoke/restart instrumentation codes -1; zero unrelated launcher ANRs dismissed.

## Functional increment

- New `Draft from teacher source` action in every native teaching workspace; distinct local form and immutable codec-roundtripped private proposal. One teacher-supplied concept | explanation per line, rubric criterion | highest-performance descriptor; 4–8 quiz, 2–8 rubric, 1–8 other rows. Limits: topic 120, source 4,000, concept 100, explanation 280, optional general lesson learner context 500 UTF-16 units. Malformed, empty, duplicate/conflicting normalized concepts or repeated explanations, unsupported controls and oversize inputs rejected by engine.
- All supplied pairs used. Quiz options drawn only from supplied explanations with deterministic alternating key positions; worksheet activities and matching private expected answers; reviewer literal concept/explanation pairs; analytic rubric supplied top-level descriptors with lower levels deliberately empty; lesson source facts and related objective/practice scaffolds with selected grade/subject/ILAW/DLL, no invented official competency or materials. English/Filipino prompts, not source translation. No independent fact-check, semantic ambiguity detection or curricular validation.
- Private preview explains provenance, review and replacement, shows proposed correct answer letters and incomplete fields; invalid input and cancellation retain existing reviewed draft. Apply explicitly replaces only current draft and clears review. Even structurally complete source drafts cannot export until teacher review; edits revoke approval. Private JSON remains schema 1, library v4 unchanged; no source-form persistence, automatic library save, persisted review flag, provider, credential, dependency, network permission or inference.
- Shared `DraftProposal` boundary also retains prior non-model scaffolds. Test-only picker cancellation stops issuing system Back once DocumentsUI leaves the foreground; no replay into app.

## Contract and emulator evidence

- 2,691 standalone Java checks including 904 previous checks and 1,787 source proposal checks covering both languages, every permitted row count, exact fact/choice/key preservation, review gate, immutable copies, malformed/duplicate/contradictory/oversize refusals and transparent missing fields; seven exact desktop interoperability suites, including ten new source fixtures (five tools x two languages).
- Actual emulator verified malformed source retaining approved work, cancelled preview, preview/apply and gate for all five tools, actual named Downloads private JSON saves for each, explicit quiz/worksheet/reviewer review, incomplete rubric/lesson refusal, exact proposed quiz answer letters, student and teacher text saves, edit relock; old smoke and real process restart still pass. No library mutation from proposal generation/preview or implicit save. Independent `verify-sources.py` re-run against downloaded real provider files PASS. Previous `verify-templates.py` PASS.
- Downloaded evidence contains 66 picker/private outputs (56 previous + 7 new data files + 3 screenshots). All 46 prior comparable non-image files byte-identical with Alpha.10, including five prior template JSONs, text, Word, PDF, pagination and library backups; desktop lesson transfer semantically identical after timestamp removal. All 12 picker screenshots inspected: the new source input and source lesson/quiz previews show the correct dialog, supplied facts and missing competency; the three previously obstructed legacy tools/lesson/landscape captures now show intended content with no stale leave confirmation. Print UI shows destination selection only, not an actual print submission.

## Exact-source artifacts independently downloaded

- [APK artifact 15466685744](https://github.com/villartadh/TeachMate-AI/actions/runs/46606587007/artifacts/15466685744), outer SHA256 `96410c241f1d806dcbc291722f97a4e3003824076d39517cfe396a53ee2bd753`, inner APK SHA256 `108d7087d06d84fc21705c78071387118b15934c9bf30ecfb3cd31d74a44e523`, 90,539 bytes; outer CRC and exact five-entry inventory, inner digest/CRC, provenance, version and no-permission manifest record verified. Expires 2026-12-15 08:24 UTC.
- [Emulator evidence artifact 15465729892](https://github.com/villartadh/TeachMate-AI/actions/runs/46606587007/artifacts/15465729892), outer SHA256 `d02d04a8401d46c645e460132b00d4a1fa97229d63b0b9d89b332ddb7cf1143c`, 1,308,300 bytes; ZIP CRC, smoke/restart markers, five source JSONs, two quiz text files, prior regression and screenshot verification PASS. Expires 2026-12-15 08:29 UTC.
- Instrumentation-only artifact 15465812459 is separate and not for operators.

| Actual synthetic source file | Bytes | SHA256 |
| --- | ---: | --- |
| source-lesson.json | 1122 | 97327bc1d85246481d73a69bef1412423682925bf8dceb4e591e023074c51b71 |
| source-quiz.json | 921 | 3262c6d7076ba87a85b2b958eccc0f9720b582b010da3b6632ca264d1a3ffb35 |
| source-reviewer.json | 425 | 4803bf00f91160d1258093ea08f1eb044592a27e3fdc15a55a7e493e8b34676f |
| source-rubric.json | 561 | 2abfcd388cb184ec2fdb98ac028cf23af1df0b1617c6bb984e4ece3f5bc72e42 |
| source-worksheet.json | 551 | 5e42e69c5f53dfda2dd0939e7e03fbfd0a3e354c9e87288ca0118f074a5e1c10 |
| source-student-quiz.txt | 832 | 2ae7c36221591833ad8b750a0125ae7a51c74222f157baab80ef94aca38f6250 |
| source-teacher-quiz.txt | 871 | a69e4e54bef4f6975d19a3ff20a182d6cd9e8c0df2b1f3d5c5a52c241899e261 |

## Remaining gates and constraints

This is an engineering debug APK with ephemeral debug signing, not a production update or store release. Physical Android API26+ acceptance, TalkBack/large font/keyboard behavior, native Word, Android printer and system Save as PDF destination, actual classroom/curriculum accuracy, stable production signing, Gradle lint and deployment remain NOT RUN. Source pairs are structured, not arbitrary document extraction; teachers must validate content and ambiguity. No model bundled or actual inference; no paid provider or added permission. Protected main `8d07ba3703d4ef7dcb942f57d36e2cb189dec51d`, desktop handoff selector `candidate-68fb070` and automation schedule unchanged. No merge or release promotion.

## Next engineering boundary: real on-device model feasibility (not inference implementation)

The teacher-source workflow completes the prior bounded source-proposal milestone. It accepts structured teacher pairs only; it is not arbitrary document extraction, semantic validation, translation, official curriculum alignment or AI inference. The next meaningful model milestone is a device-led compatibility and performance evaluation, not another template or unvalidated dependency. Obtain target Android API/ABI, RAM/free storage, acceptable latency and battery/thermal limits; assess redistribution/license, tokenizer/weights, signed checksums, cancellation, memory limits, structured output validation, teacher review and offline fallback with synthetic/approved inputs. Compare English/Filipino factual and curriculum quality only under a reproducible device protocol. Actual physical-device, TalkBack/large-font, Word, printer, classroom and stable signing still require operator acceptance. No paid model or provider and no model weights until these boundaries are established.
