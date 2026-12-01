# Android Alpha.3 verified engineering checkpoint — 2026-12-01

Android 0.1.0-alpha.3 exact tested source 8d6c564f481dceeffa6beca566ad957bee3d33e9, tree 29952492a78bef03e7a9492ba7df1fd87206232c, run 46559473089 SUCCESS: build job 142342919917 and API 35 emulator 142343137295 all steps passed on first hosted attempt. 34 draft, 25 review and 50 private library Java assertions; 3 desktop draft round trips / 5 draft rejection fixtures; 2 desktop-exact text pairs / 5 review refusals PASS. SDK-native APK compile, D8, debug alignment, v2/v3 signature and zero declared permissions PASS. Real offline activity and DocumentsUI native JSON/text regression, explicit complete/incomplete library save, browse and confirmed reopen, cancellation, deletion cancellation/confirmation, actual SAF backup export, invalid backup refusal, restore cancellation/confirmation and review boundary PASS. Independent second instrumentation after actual force-stop passed persistent library recovery and review reset (both instrumentation result codes -1). Host adb verified exact user-selected Downloads JSON/text and backup; private no_backup file byte-identical after process restart, both 698 bytes, SHA256 a839bc2c9631934444601d3ad0c4cee43f758da2ae60a36a2bed74279dcbc180. Downloaded APK artifact 15444472699, outer SHA256 2136920072cf4efbd0743f7cf71173f8d3c65c1ed685dd72604c00d9347f9ebb, inner APK SHA256 d91a45983b08201a4be0e2c9c8221f2784f2ecae90ef3247828daa21bcf0526b, APK 37,291 bytes. Evidence artifact 15445576470, outer SHA256 6dcbcbc20c38994b011184d1d6049153ad63b0ff9f211762a8a19cb228e4b7f8; independent CRC, hash, exact inventory, both test markers, decoded complete/incomplete drafts and original classroom text verification PASS; final synthetic editor screenshot inspected. Android minimum API26/target35, debug signing ephemeral; APK/evidence expire December 15 UTC. Bounded corruption handling, atomic write and revision checks; backup SHA-256 digest is not a signature or encryption. Physical device, Gradle lint, rotation/accessibility, native DOCX, classroom acceptance, production signing remain separate NOT RUN gates. Next: native additional teaching toolkit modules using shared interchange/review boundaries, starting with worksheet authoring. Preserve desktop Alpha.22 pinned handoff, main and existing automation; no merge, release deployment or paid provider calls.

## Exact evidence

- Source: https://github.com/villartadh/TeachMate-AI/commit/8d6c564f481dceeffa6beca566ad957bee3d33e9
- Hosted run: https://github.com/villartadh/TeachMate-AI/actions/runs/46559473089
- Debug APK: https://github.com/villartadh/TeachMate-AI/actions/runs/46559473089/artifacts/15444472699
- Emulator evidence: https://github.com/villartadh/TeachMate-AI/actions/runs/46559473089/artifacts/15445576470

Downloaded archive verification (all synthetic data):
```
apk.zip 33918 5 2136920072cf4efbd0743f7cf71173f8d3c65c1ed685dd72604c00d9347f9ebb
evidence.zip 130175 10 6dcbcbc20c38994b011184d1d6049153ad63b0ff9f211762a8a19cb228e4b7f8
APK 37291 d91a45983b08201a4be0e2c9c8221f2784f2ecae90ef3247828daa21bcf0526b
teachmate-quiz-draft.json 325 4b8a51f8d41868fbb330b1912477ce9e962fb9cf8766fce77350b4d2b860e4f7
teachmate-student-quiz.txt 271 be16e4f568d4a41a74c6518f5b9b91967e040616fba12488257da0aea5a45498
teachmate-teacher-quiz.txt 292 5aca1d9a88f17b10786315952db1766d7fc4550e4a6e3a6dc57b8f77fbd9a8f5
teachmate-private-library.tmlib 698 a839bc2c9631934444601d3ad0c4cee43f758da2ae60a36a2bed74279dcbc180
private-library-after-restart.tmlib 698 a839bc2c9631934444601d3ad0c4cee43f758da2ae60a36a2bed74279dcbc180
PASS exact library backup, private storage after process restart, and classroom files
```

Library format and physical-device checklist: android/LIBRARY_FORMAT.md and android/ACCEPTANCE.md. Restore replaces the saved library only, not the editor. Current review remains only when the current editor is unchanged; reopened snapshot requires a new review. Explicit local backups are plaintext and must be kept private. The engineering checkpoint does not imply classroom or physical-device acceptance.