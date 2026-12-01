# Android Alpha.4 verified engineering checkpoint — 2026-12-01

Android 0.1.0-alpha.4 exact tested source 1dd008e6c0aa9c403a974975342d274f4f3ea1da, tree 60e26fadfeae8f5f0c69103b8826bcefad94bd7a, run 46561342213 SUCCESS: build job 142349307058 and API 35 emulator job 142349621418 completed all steps on first hosted attempt. 34 quiz-draft, 25 review, 50 private library and 61 worksheet/mixed-library assertions (170 total) PASS; 3 quiz desktop draft round trips/5 rejects, 2 quiz text pairs/5 shared review refusals, 7 worksheet desktop draft round trips, 2 worksheet classroom text projections/5 matching desktop review refusals PASS. SDK-only APK compile, D8, debug signing v2/v3, alignment and zero declared permissions PASS. Real offline quiz and library regression, native worksheet switch cancellation/confirmation, activity navigation/add/delete/cancel, review refusals for incomplete and duplicate activities, approval cancellation/edit invalidation, actual SAF worksheet JSON and separate Filipino student/teacher file exports, wrong-kind refusal and draft cancellation/reopening, v1 quiz-only and v2 mixed backup restore, cross-tool recovery and review reset PASS. Separate actual process restart reopened complete/incomplete quiz and worksheet snapshots (both instrumentation result codes -1). Independent adb file verification and downloaded evidence confirmed legacy v1 backup unchanged from Alpha.3 (698 bytes, SHA256 a839bc2c9631934444601d3ad0c4cee43f758da2ae60a36a2bed74279dcbc180); mixed v2 export and restarted private file identical (1,282 bytes, SHA256 f21bdbfe23a49b7849f51b9c75547751b704ef445e3127d3822810e38e4083c1). APK artifact 15445993283 outer SHA256 0c99515f76459512a33cb8b323f25d3d637e6b513b9e8db22525bc958cfd1d1a; inner APK SHA256 d5c23d6373507cd550864475d815b0ca65ac10411c96c4897201de1dc3700bef, 41,387 bytes. Evidence artifact 15445254676 outer SHA256 00741925620bb3e4fcaf9c5a1bc301b3b5caf9cc94dce769f7d0beeb58a7ccc2; ZIP CRC, exact source/version, archive inventory, both smoke markers, all nine files and screenshot inspection PASS. Android API26 minimum/35 target, ephemeral debug signing, artifact expiry Dec 15 UTC. Native text only, not DOCX; v2 mixed backups are not readable by Alpha.3 and plaintext. Physical device/rotation/accessibility, Gradle lint, classroom acceptance, production signing and deployment remain separate gates. Next: extend the native shared toolkit to reviewer and rubric authoring, then native document exports and lesson planning. Desktop Alpha.22 pinned handoff, main and existing automation preserved; no merge/deployment or paid provider calls.

## Exact evidence
- Source: https://github.com/villartadh/TeachMate-AI/commit/1dd008e6c0aa9c403a974975342d274f4f3ea1da
- Hosted run: https://github.com/villartadh/TeachMate-AI/actions/runs/46561342213
- Debug APK: https://github.com/villartadh/TeachMate-AI/actions/runs/46561342213/artifacts/15445993283
- Emulator evidence: https://github.com/villartadh/TeachMate-AI/actions/runs/46561342213/artifacts/15445254676

Independent downloaded verification:
```
apk.zip 37830 5 0c99515f76459512a33cb8b323f25d3d637e6b513b9e8db22525bc958cfd1d1a
evidence.zip 115953 14 00741925620bb3e4fcaf9c5a1bc301b3b5caf9cc94dce769f7d0beeb58a7ccc2
APK 41387 d5c23d6373507cd550864475d815b0ca65ac10411c96c4897201de1dc3700bef
teachmate-quiz-draft.json 325 4b8a51f8d41868fbb330b1912477ce9e962fb9cf8766fce77350b4d2b860e4f7
teachmate-student-quiz.txt 271 be16e4f568d4a41a74c6518f5b9b91967e040616fba12488257da0aea5a45498
teachmate-teacher-quiz.txt 292 5aca1d9a88f17b10786315952db1766d7fc4550e4a6e3a6dc57b8f77fbd9a8f5
teachmate-private-library.tmlib 698 a839bc2c9631934444601d3ad0c4cee43f758da2ae60a36a2bed74279dcbc180
teachmate-worksheet-draft.json 314 528a1bb5196a3a8c4c049294f87bddfd4dc7257d93418147d079d8c923952007
teachmate-student-worksheet.txt 235 a31f9c1eab42ca65bd773a304dec4878205fba6f0a27d58000e7a4a23ec4e66c
teachmate-teacher-worksheet.txt 318 5239727f1f59e89fe0f83f49d32fb9bae35334ae83a07b1204452b8e017efe79
teachmate-private-library-v2.tmlib 1282 f21bdbfe23a49b7849f51b9c75547751b704ef445e3127d3822810e38e4083c1
private-library-after-restart.tmlib 1282 f21bdbfe23a49b7849f51b9c75547751b704ef445e3127d3822810e38e4083c1
PASS exact pre-Alpha.4 v1 bytes, mixed v2 private state after restart, both quiz and worksheet drafts and separate teacher/student file contents
```

Synthetic worksheet screenshot inspected: app shows worksheet heading, tool switch, draft title, Filipino language, instructions and Activity 2 of 2. This is not comprehensive accessibility, physical-device or classroom acceptance. The shared review contract and existing quiz-only backup remain protected. Worksheet text is a native text projection of the desktop Word paragraph content, not a DOCX equivalence claim. Mixed backup version 2 is deliberate; pre-Alpha.4 apps cannot read it. Keep separately saved v1 backup if needed.
