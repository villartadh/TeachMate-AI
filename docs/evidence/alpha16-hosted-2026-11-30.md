# Alpha.16 exact-source hosted engineering evidence — 2026-11-30

- Runtime version 0.1.0-alpha.16; commit
  96585322f8cf6f3b9b77ebd7e4bbb57a51ed20c8; tree
  0b0dd6383ac5d1ae0a055286ab9f1efc5a3f3b05.
- [Run 46444362175](https://github.com/villartadh/TeachMate-AI/actions/runs/46444362175):
  Linux engineering 141937647159 and Windows package 141939195849 PASS.
  Actual job steps and logs checked. Node regressions 134/134, isolated
  real Redis integrations 4/4, runtime Python contracts 14/14, zero
  reported production vulnerabilities, typecheck, lint, production build,
  relocated HTTP/assets, signed mock network boundary, browser workflow
  acceptance and cross-version profile/backup rollback PASS.
- Local full LDC gate session 1d0e8618-ae71-4659-88ff-5ad001330177:
  actual intermediate typecheck 2/5 and build 4/5, final 5/5 PASS,
  support ZIP creation and final refresh stop independently observed.
  Progress report excluded from support archive, no new listener or raw
  output. Five new diagnostic tests passed. Hosted actual Chromium
  local-file refresh and final stop passed without manual reload.
- 24 local Python contracts (14 runtime, 10 handoff/provenance) passed.
  A fresh checkout initially lacked TypeScript dependencies for two DOCX
  contracts; both passed on rerun in the exact-source checkout with
  locked dependencies. Not a candidate runtime failure.
- Existing manual ILAW/DLL and blank toolkit disconnected-browser
  regression, direct exports, library and recovery passed. Schema 1
  unchanged, exact alpha.11 4877a06 cross-version rollback PASS.

## Independently downloaded, verified hosted runtime archives

| Platform | Artifact ID | Inventory | Outer ZIP SHA-256 |
|---|---:|---:|---|
| Linux x64 | 15389559328 | 1457 | 5b4c230d4969f3c085fd92aee409a48ccefce43eccf0eacc4d59f6ec7c11c0cb |
| Windows x64 | 15390193876 | 1687 | 949736954a641d91d0d1711ecbb76af3dced405d962de8df57d1d94767fbde11 |

Both actual outer archives, inner ZIP sidecars, exact clean-source/version
identities, and every inventoried file SHA-256 independently matched.
Retention expires 2026-12-14. Engineering PASS, not promoted.
Main remains 8d07ba3703d4ef7dcb942f57d36e2cb189dec51d, protected by
project policy; GitHub branch metadata reports protected:false. No changes
to branch settings. No live provider, paid calls, public deployment,
promotion or automation changes. Physical Windows, native Word, classroom
suitability and operational deployment acceptance remain NOT RUN.
