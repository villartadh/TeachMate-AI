# Android Alpha.2 verified hosted engineering checkpoint — 2026-12-01

Android 0.1.0-alpha.2 verified exact source 48fd751d7e3fa7ec1a048b96baa2a88d55a6a990, tree 197fa33e0304389c7d33f3903f37210b6eb24cb6, run 46556512502 SUCCESS: build job 142332838339 and API 35 emulator job 142333078140 all steps PASS. 34 draft and 25 review/export Java contracts; 3 desktop draft round trips, 5 draft rejection fixtures, 2 desktop-exact student/teacher output pairs and 5 shared review refusals. Native SDK-only debug build, v2/v3 signing and zero permissions PASS. Actual DocumentsUI local Downloads draft write/open, cancelled replacement, confirmed replacement/review invalidation, invalid text import retention, picker cancellation, distinct student and teacher exports PASS (INSTRUMENTATION_CODE -1; zero unrelated launcher ANRs dismissed on successful run). Host adb-pulled three files and independently verified exact schema-1 JSON, exact student text and teacher answer key; separate downloaded evidence rechecked against expected bytes. APK artifact 15442799333, outer SHA256 696ffde1aab0a7798b121937a31436bbc372b73d0d0b26287d32967b88c98d90, inner SHA256 d0897b501c7ea7ef955b18b39f5b710698525b4b1864a94c3249e5b34c45ae71. Evidence artifact 15442594684 outer SHA256 5235064ada0505b63f6002608f3d529359eb4e8ed692c84407b8a68f091c9a14; CRC, inventory, log marker, synthetic JSON/text and screenshot inspection PASS. Android API26 minimum/API35 target, debug key ephemeral; artifacts expire Dec 15 UTC. Earlier failed emulator attempts documented separately; no waived checks. Physical device/rotation/accessibility, Gradle lint, native DOCX, classroom acceptance, toolkit/library/backups and stable signing remain separate gates. Preserve desktop Alpha.22 pinned handoff, main and existing automation; no merge, deployment or paid provider calls. Next engineering: in-app local private draft library/backup with explicit recovery and review reset, followed by additional teaching toolkit modules.

## Evidence links
- Exact source: https://github.com/villartadh/TeachMate-AI/commit/48fd751d7e3fa7ec1a048b96baa2a88d55a6a990
- CI: https://github.com/villartadh/TeachMate-AI/actions/runs/46556512502
- APK: https://github.com/villartadh/TeachMate-AI/actions/runs/46556512502/artifacts/15442799333
- Emulator: https://github.com/villartadh/TeachMate-AI/actions/runs/46556512502/artifacts/15442594684

Downloaded APK: 29,099 bytes; version name 0.1.0-alpha.2/2, package org.teachmate.offline, debug signing; no declared permissions. Outer ZIP size 24,283 bytes, five entries; evidence ZIP 136,506 bytes, seven entries. Independent synthetic file checks:

| File | Bytes | SHA-256 |
| --- | ---: | --- |
| teachmate-quiz-draft.json | 325 | 4b8a51f8d41868fbb330b1912477ce9e962fb9cf8766fce77350b4d2b860e4f7 |
| teachmate-student-quiz.txt | 271 | be16e4f568d4a41a74c6518f5b9b91967e040616fba12488257da0aea5a45498 |
| teachmate-teacher-quiz.txt | 292 | 5aca1d9a88f17b10786315952db1766d7fc4550e4a6e3a6dc57b8f77fbd9a8f5 |

The screenshot was inspected and displays the native editor with synthetic title and second question. This is not comprehensive visual/accessibility acceptance. The initial failure record preserves the wrong toolbar selector, unrelated Pixel Launcher ANR and toolbar-readiness race; the successful run used the fixed harness and did not dismiss any ANR. Physical-device acceptance checklist remains NOT RUN.