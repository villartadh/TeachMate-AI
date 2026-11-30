# Alpha.16 version-matched handoff — local verification

- Pinned runtime 96585322f8cf6f3b9b77ebd7e4bbb57a51ed20c8, tree
  0b0dd6383ac5d1ae0a055286ab9f1efc5a3f3b05, version 0.1.0-alpha.16.
  Hosted engineering 46444362175 PASS, independently checked.
- Updated editable operator manual (5 pages) and IMRAD report (3 pages)
  and corresponding PDFs. Rendered with LibreOffice, visually inspected
  all eight rendered pages for fit, legibility and layout. Native
  Microsoft Word acceptance NOT RUN.
- Ten handoff/provenance contract tests PASS. Built both archives twice;
  byte-for-byte comparison, exact Git inventory, per-file hashes and
  sidecar verification PASS. Source contains 260 exact tracked files,
  excludes 19 historical support ZIPs; handoff contains 8 entries.
- Source SHA-256:
  dda7f30560330d715933d0120c84f2456d56a4b86791abc637761fc6d2b25315
- Handoff SHA-256:
  a3319e07b72e7c728fa65bf289fe22f3c104d0f8b7827358ed2111df7b6c2fb0
- Local PASS; standalone hosted publication pending. Runtime source
  unchanged; no promotion, main change, paid calls or deployment.

## Hosted publication

Handoff commit c06c0bc5a32285f88de3c7c425ef627bc651a201 (tree
6a5ac4d74e4e6b3a6a1446b391790d41159597e9), standalone
[run 46446018542](https://github.com/villartadh/TeachMate-AI/actions/runs/46446018542),
job 141943533920: all nine steps PASS, including exact prior-runtime
provenance, deterministic archive build/verify and both uploads.
Both unexpired artifacts independently downloaded and outer ZIP verified:
- Source 15392410462, SHA-256
  ae70f96c7ac726e51292ce6915093352171c7ca7ad927c9d9c872911b2490900.
- Handoff 15392470371, SHA-256
  b0b090a7af9dc35cf297dfb204c006f10dc243c49fad22a1af10771b2d7a5caa.

Both inner archives, checksums and exact inventories independently
verified against the pinned Git source and documents; all four files
matched both local deterministic builds byte-for-byte. Retention ends
2026-12-14. No redundant runtime builds or promotion.
