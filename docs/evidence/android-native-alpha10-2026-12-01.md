# Android native Alpha.10 — verified engineering checkpoint — 2026-12-01

## Source and correction history

- Exact implementation source `cfbf3094340398f61ef25beef326c95a203da5d5`, tree `493152aa347eda90100297958aeafdc08bd3b95a`; Alpha.9 verified parent `166e3948af7b2176da95e95d96a3e95dfb65b502`.
- First [run 46592130469](https://github.com/villartadh/TeachMate-AI/actions/runs/46592130469): build PASS; emulator reached lesson template apply, metadata/context and export refusal then failed the test selector for the system filename editor. Captured the actual DocumentsUI save panel. No detected production failure.
- Test-only retry commit `90ddffeefe2b22fa11deb7c3a925203f21f9d705`, [run 46592911094](https://github.com/villartadh/TeachMate-AI/actions/runs/46592911094) SUCCESS, complete offline emulator, restart and independent checks; screenshot captures caught spinner and window transitions, not stable final screens.
- Final test-only commit `7d07e01d0b5e50def5a512676ed5c3af30309bf5`, tree `ee6164e7d9299ddcee44320888c5115370a944cd` waits for dialog settling before screenshots. All three independently downloaded debug APKs have byte-identical production `classes.dex` SHA-256 `4745d6c99daae70110b47f11762ed28f2783a2a227885bdf1440cbd877e2dfe4` and `AndroidManifest.xml` SHA-256 `ba37779c2abf8853338e76bd428c1fd7eda25efec7ffac2c79f47d29aa0ae42e`. Debug signing is ephemeral, so complete APK hashes differ. No production code changed in the two retries.

## Implemented

- Native Start offline template in each of five workspaces. English/Filipino independent suggestions, bounded 120 UTF-16-unit topic, 1–4 quiz/worksheet/reviewer items, 2–4 rubric criteria, fixed 12 lesson sections; lesson retains current grade, subject and ILAW/DLL format and optional general learner context (500 UTF-16 units).
- Generic question/activity stems, reviewer headings, scoring-level labels/criterion names and lesson sequence. No fabricated content facts, choices, correct answers, expected answers, review explanations, performance descriptors, learning competency, materials, official curricula or learner records. Explicit blank required fields remain structurally recoverable but not classroom-ready.
- Proposals round-trip through the existing strict native codec as immutable private bytes and create a fresh independent draft; preview displays all fields and missing-field markers, not a classroom export. Input failure and cancel (both stages) retain current draft/review; explicit Apply replaces only the editor, resets review, never saves to library, and normal human completion/review unlocks export. Reopen or edit relocks.
- No new library/dependency, network permission, runtime model, paid inference, account, deployment, promotion, schema change, desktop runtime change or main merge. App SDK debug v0.1.0-alpha.10 code 10, min SDK 26, target 35.

## Verification details

- 904 hosted Java assertions (34+25+50+61+68+81+88+54+443), six desktop interop suites, ten additional native-template fixtures (five kinds × two languages), both private recovery and shared classroom refusals. Local compiler module Java 21 source/target 17 used for local checks because standalone javac/ct.sym not present; actual hosted Temurin 17 --release 17 establishes Java 17 compatibility.
- Five actual synthetic private SAF saves, separately named via system picker, verified against independent deterministic expected bytes and structural checks. Original reviewed lesson survived input and proposal cancellation, then apply invalidated review; all five tools blocked text/Word/PDF/preview/print until completed and reviewed. Reopened quiz remained locked; manually completed quiz could be explicitly reviewed, then editing relocked. No test data implicitly added to private library.
- Nine actual classroom PDFs, six stress PDF layout fixtures, original Word/text/schema and exact page-range regressions, process restart. All 41 previous non-screenshot/non-timestamp outputs were byte-identical to Alpha.9, including all 17 PDFs, previously 40 rendered pages. Six prior screenshots are excluded from byte identity and desktop backup plan/stable UUID are identical except timestamps. Original v4 mixed library and actual restarted store remain 2913 bytes, SHA-256 `4fd81de3828b063272d538317cfb8d72c5e0c01af1c5c2e917119119eec17bf8`.
- Template JSON files: synthetic only, no review flag or preview marker persisted.

- Final [run 46593883219](https://github.com/villartadh/TeachMate-AI/actions/runs/46593883219) SUCCESS; exact head `7d07e01d0b5e50def5a512676ed5c3af30309bf5`; build job 142458109926, emulator job 142458427207, all steps PASS. Both instrumentation exit codes -1 and zero unrelated launcher ANRs; 56 picker files. Independently downloaded evidence ZIP and APK ZIP, CRC and SHA-256 match. Verified the three newly settled template screenshots by visual inspection: no transition overlay in the template input and quiz/lesson proposal dialogs; longer proposals scroll, bottom actions remain visible, missing required fields explicit. The legacy Tools, landscape and lesson screenshots include an unrelated-to-template leave confirmation (likely an extra test-harness Back after system picker closure); do not treat those three captures as clean editor visual proof. Existing native rotation, files, and review behavior pass the instrumentation and prior Alpha.9 visual evidence. Harden picker cancellation to send Back only while DocumentsUI owns the window in the next gate. No actual physical printing is claimed.

| Private file | Bytes | SHA-256 |
|---|---:|---|
| `template-lesson.json` | 1051 | `7ad5173d487ba61f7bf6f2492d53c278602adcd68ea587b77ed7000e76668ef0` |
| `template-quiz.json` | 322 | `267052402b7779b03c4c885be06d3d0fce64696803562f26e8279a2f4603d680` |
| `template-reviewer.json` | 341 | `a256aa8996a05df36ec163d276c0907e5082b71c14f48749667dd55b83123bc6` |
| `template-rubric.json` | 353 | `844ff2e3b018e82c17fddcde2dd75eb6cd33c778dd023bf0183ab4ff495f4c4d` |
| `template-worksheet.json` | 361 | `719d7bc72cd9111c1b004403ddfb921db6650a55acb78780d51b745547c0ba2f` |

## Exact artifacts

| Artifact | ID | ZIP bytes | SHA-256 |
|---|---:|---:|---|
| [SDK debug APK](https://github.com/villartadh/TeachMate-AI/actions/runs/46593883219/artifacts/15459943324) | 15459943324 | 81660 | `af5112edefce9415aa2f1b6edf91b8c9b8d2117fcbefe85421a9fa93250436b6` |
| [Emulator evidence](https://github.com/villartadh/TeachMate-AI/actions/runs/46593883219/artifacts/15461046303) | 15461046303 | 1193654 | `d54bb3768da5596a8a6f1476de410ffd703fe03be4a2f0edbc96dec0972ca76c` |
| [Instrumentation APK](https://github.com/villartadh/TeachMate-AI/actions/runs/46593883219/artifacts/15461045599) | 15461045599 | 35086 | GitHub-reported `2fcc74bfee40189be83d2ec3a2342d3322bdb892c22889277f4f41f7bb62d780` |

Inner APK 86443 bytes, SHA-256 `f4da31fa30382a74763861489b3203e8b4418183367ec68a240639ce48234226`, zero declared permissions, exact source provenance in ZIP. APK and evidence expire 2026-12-15 UTC, instrumentation 2026-12-08 UTC (not independently downloaded). SDK-only debug, ephemeral signing (not production or guaranteed in-place upgrade).

## Acceptance boundary

Engineering PASS, not physical acceptance or release promotion. A physical Android 8+ device, actual printer and Android system Save as PDF, Word-capable software review, classroom accuracy, TalkBack/large fonts/keyboard and physical landscape/rotation, Gradle lint and production signing remain NOT RUN. Direct PDF picker saving and Android print dialog launch/cancel are verified, not printer service destination selection. Main `8d07ba3703d4ef7dcb942f57d36e2cb189dec51d`, desktop handoff selector `candidate-68fb070` unchanged. No actual model or paid inference.

## Next engineering boundary: source-assisted drafts and device model feasibility

Alpha.10's proposals are deterministic templates, not a model. They intentionally leave assessment choices and keys, worksheet expected answers, reviewer explanations, rubric descriptors and lesson competencies/materials incomplete. The preview is an in-memory private projection; applying replaces only the open draft, invalidates review and does not change the library. No teacher record, student identity, network permission, temporary external file, inference dependency or credentials are needed.

Proposed next increment: a local teacher-supplied source/context workflow and a shared bounded proposal interface, preserving explicit preview/apply/review, no fabricated curriculum claims, and no automatically published classroom copies. Preserve schema-1 draft interchange and v4 library; never persist review or implicitly import source content. Add test fixtures for absent/contradictory sources, content limits, language selection, cancellation and review refusal.

Before selecting a real on-device inference runtime: identify target Android device(s), API/ABI, available RAM/storage, expected latency, thermal/battery behavior, model and tokenizer redistribution/license, signed/pinned artifacts, compatible build, bounded output/cancellation and no network permission. Evaluate only synthetic or teacher-approved sources, measure memory/latency and factual/curriculum accuracy in English and Filipino, require teacher review, reject malformed proposals, and preserve an entirely offline manual fallback. Do not claim model performance from an x86_64 hosted emulator, add paid providers, or bundle unvalidated weights. Native production signing, physical accessibility/TalkBack, keyboard/large fonts and printer/destination checks remain separate human acceptance gates.
