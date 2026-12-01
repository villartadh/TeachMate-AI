# Android native Alpha.9 — verified engineering checkpoint — 2026-12-01

## Source and hosted gate

- Branch: `dev/android-offline`. Exact implementation commit `824f10c949338a2bcec0f85c67969149eee7ef0f`, tree `e1e1155cd224b77630b4f903751d187f754fab92`; parent (Alpha.8 verification docs) `42b3d522e9863a3df484450a297501248afc462f`.
- [GitHub Actions run 46589094237](https://github.com/villartadh/TeachMate-AI/actions/runs/46589094237): SUCCESS, first attempt, exact implementation head. SDK-only build job 142442175485; API35 emulator job 142442420092; no failed steps.
- 461 Java checks (34 + 25 + 50 + 61 + 68 + 81 + 88 + 54; +18 vs Alpha.8), five desktop interoperability suites, Android emulator smoke and private-library restart PASS. No network permission; hosted smoke runs with Wi-Fi and mobile data disabled.
- SDK debug APK version `0.1.0-alpha.9`, versionCode 9, minSdk 26, targetSdk 35, zero declared permissions. Generated ephemeral debug signing key; NOT a release or update signing guarantee.

## Implemented

- All five manual offline authoring tools support reviewed native PDF preview. Single shared layout/drawing routine drives PDF export, preview bitmap and page-text alternative; preview is in memory (bounded bitmap long side at most 1441 px), no preview cache files or permission additions.
- Letter, A4 and Legal in portrait/landscape; previous/next and page count; accessible read-page-text alternative; review and student/private-teacher export gates preserved. Selected paper/orientation applies to explicit Save PDF through SAF, with alternate filename suffix. Quick exports still use original Letter portrait. New preview defaults to Letter portrait.
- Explicit selected-copy print confirmation initializes Android print with selected media; service may override paper/margins, and the teacher must choose destination. Direct print remains explicit. Tools shortcut, more accessibly labeled form controls, rotation retention, review relock on edits.
- English rubric PDF singular label corrected from “1 points” to “1 point”; no change to DOCX or text rubric.
- No model runtime, provider, paid inference, account, or new permission added. Desktop runtime and the existing desktop handoff selector remain unchanged; no main merge, deployment, release promotion or automation modification.

## Real hosted outputs and independent verification

- Emulator exercised rotation with reviewed content retained, student preview and text alternative, alternate A4 landscape student PDF via system SAF, private teacher Legal portrait two-page PDF via SAF, page navigation to teacher key, selected-preview print confirmation/cancel, direct Android print system dialog launch/cancel, seven existing quick classroom PDFs, private v4 library restoration/restart, and all prior Word/text exports.
- Six stress PDFs retain all 72 long wrapped body lines, canonical normalized body and page footer sequence. Media dimensions in PDF points: Letter portrait 612×792, landscape 792×612; A4 portrait 596×842, landscape 842×596 (Android mil/point rounding); Legal portrait 612×1008, landscape 1008×612. All text bounds within margins, exact page-range fixture preserved.
- Downloaded exact APK and evidence ZIP, verified CRC and SHA-256 against artifact metadata; independent PDF and DOCX verifiers PASS. Rendered 40 pages across classroom documents and stress fixtures with Poppler, inspected all 40 pages and six emulator screenshots. No clipped or overlapping document content was observed. Teacher key on separate pages; student copies exclude answers. Small phone previews scale to viewport and scroll vertically (read-page-text provides text alternative); print screenshot is unselected system spooler, not a successful physical print.
- 48 evidence outputs. 32 of the prior 36 evidence files are byte-identical; expected differences: updated lesson and print UI captures, desktop private-backup timestamps (stable ID and lesson data unchanged), rubric PDF singular label. v4 private library and restarted on-device private library remain 2913 bytes, SHA-256 `4fd81de3828b063272d538317cfb8d72c5e0c01af1c5c2e917119119eec17bf8`.
- Actual alternate-paper SHA-256: A4 landscape student quiz `337c54b8dd6ea9a0e80ef03c1ff7fb6feb0a38d1225db55e62d70875c671be85`; Legal portrait teacher quiz `d3dfdb663e9bc16821e141a179a6cc97b55dc18cbd4cc8d2788d71e5bf8e1c44`.
- Synthetic fixtures only; private teacher versions intentionally contain answers. Never distribute teacher copies as student documents.

| Artifact | ID | ZIP bytes | SHA-256 |
|---|---:|---:|---|
| [SDK debug APK](https://github.com/villartadh/TeachMate-AI/actions/runs/46589094237/artifacts/15458362549) | 15458362549 | 74680 | `3ca39f8607b835e97213e34653333164bcc5bd835d269530c722e0249e03f090` |
| [Emulator picker evidence](https://github.com/villartadh/TeachMate-AI/actions/runs/46589094237/artifacts/15459166017) | 15459166017 | 1056495 | `5a44e9d8144667d796f997591f20de8fa40fe98230ce49b900f0bde0ec10f6d6` |
| [Instrumentation reports](https://github.com/villartadh/TeachMate-AI/actions/runs/46589094237/artifacts/15457834120) | 15457834120 | not independently downloaded | GitHub-reported `fa9a2e7474a3987c2abbbd468e8b4400697ec81d8a81df7d54194144731e04b8` |

Inner APK 78251 bytes, SHA-256 `91fb5958a0e99ba81543d07114e651c96ad72ea89a25686deb9635fe000924c4`. APK and evidence expire 2026-12-15 UTC; instrumentation expires 2026-12-08 UTC. Exact artifacts are engineering/debug evidence, not production distribution.

## Acceptance boundary and next gate

Hosted engineering acceptance PASS. Actual physical Android API26+ device, screen reader/TalkBack, large-font and keyboard/landscape ergonomics, real printer and Android system Save as PDF destination, printer paper/margins/page ranges, real Word-capable software, classroom content review, full Gradle lint, production signing, and installation/upgrade acceptance remain NOT RUN. The direct PDF SAF path is verified separately from system print. Print services can have their own connectivity; only synthetic data for tests. No feature-parity or official ILAW/DLL template certification claimed.

## Offline assisted-authoring feasibility (Alpha.9 architecture decision)

The native APK remains a manual offline teaching toolkit. No AI model, downloaded weight, inference engine, model benchmark, model provider, network permission, or new dependency is present. The existing five schema-1 draft kinds and ReviewGate make a bounded, non-model scaffold phase feasible: create an independent proposal, round-trip it using TeachingDraft.decode/encode, validate the kind and field limits, present a preview/diff, and require explicit apply. Never change the open draft, library, review flag, or classroom export on generation failure/cancellation; applying a proposal invalidates review. Generate incomplete placeholders when source information is missing instead of fabricating lesson facts, selected answers, curriculum alignment or student records.

Next implementation: local rule-based scaffold suggestions (explicitly labeled templates, not AI inference) for a teacher-entered topic/context, English/Filipino, then compare with a separately optional on-device model behind a no-network adapter. The model route requires selected physical Android device RAM/storage/ABI, license/redistribution validation, native build compatibility, bounded timeout/cancellation and memory, no private student data, deterministic fixture regression, quality review for classroom accuracy, and measured latency/memory before packaging. Hosted emulator results cannot establish real-device model performance or quality. Do not introduce paid inference, install untrusted model weights, or change the permission boundary without a separate approved and evidenced decision.

