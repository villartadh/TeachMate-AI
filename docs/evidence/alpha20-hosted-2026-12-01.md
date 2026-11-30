# Alpha.20 exact-source hosted and independent runtime archive verification

Date: 2026-12-01 PHT. Status: ENGINEERING PASS / NOT PROMOTED.

- Runtime source: 095cec76ee84986935ce974fff861de19e0cc682
- Runtime tree: e7ae6e35b677d44f49914ce3575a4ac5ebe2b73e
- GitHub run [46524887095](https://github.com/villartadh/TeachMate-AI/actions/runs/46524887095): completed success.
- Linux job 142223152855 and Windows job 142224647223: all required steps success.
- 139 Node regression tests, 4 real Redis integrations, 14 runtime Python contracts PASS. Production audit reported zero vulnerabilities. Typecheck, lint, build, HTTP, real Chromium beforeunload/reload cancellation and cleanup, offline authoring, same-candidate recovery and exact alpha.11 cross-version rollback PASS.
- Independent local verification of downloaded outer ZIPs: SHA-256 matches provider metadata, CRC checks, exact inner ZIP sidecar SHA-256, clean source identity/version/platform, unique exact inventory, every inventoried file size and SHA-256 verified. No archive execution during independent integrity check.

| Platform | Artifact ID | Files | Outer SHA-256 | Inner SHA-256 |
|---|---|---:|---|---|
| Linux x64 | 15429915677 | 1458 | c8e6c9d252801d54f3cc7d42f833443b6a198e4346dcd95a31a9a7403da4fe8a | 18021c46353d2ba42dcda59f822764073cd36a51fb008abf29aad8e0bc7fd04f |
| Windows x64 | 15429706023 | 1688 | fc50e9a48abc7f77d60f0e0a3b356fa3b6b9cc404afab6beb84c472f3821184e | fbc0fd98c9f2d0b26b0441fd3c5d32f27b2cd1d761a8ac67304edbb0ea89bf65 |

Artifacts expire 2026-12-14; retain privately. Local version-matched operator manual (3 pages) and engineering IMRAD report (2 pages) rendered via LibreOffice and visually checked on all five pages. The four binary files were created in the conversation's working environment, not committed; source/handoff publication remains pending. Hashes of the exact local files:

- TeachMate-AI-Operator-Manual.docx e73f47563539d928740f134cdbe38bff743c12b530823638cf800d1de6b90a16
- TeachMate-AI-Operator-Manual.pdf 56c2a5afece84a190782bf43c3f4f6dc5e9d5c4af3dcc8d7dae33f3148fde76e
- TeachMate-AI-Engineering-Report.docx b392cdc11ee6e971b6a8fc67c713cb720713ed12a5267467e8c7e59759b4a731
- TeachMate-AI-Engineering-Report.pdf bf951e24863481f127d3f2fe2d27a18210adaf5d19cf930aadabb168ab25278b

Local shell GitHub DNS resolution unavailable; connector supports UTF-8 tree entries and base64 blobs but has no direct local file-reference upload action. Do not repeat DNS retries. Keep HANDOFF_CANDIDATE pointing at the last fully published alpha.16 handoff until alpha.20 binary documents can be committed and provenance gate passed. Next: use an authorized binary-capable route or a separately tested reproducible handoff document-generation workflow; no runtime rebuild needed. Do not claim native Word, physical Windows, classroom, live provider, production deployment or release acceptance.
