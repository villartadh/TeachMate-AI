# Alpha.12 compatibility candidate — 2026-11-30

Parent bbab26f5d4b29d59b50721e18a13e4efba2ca5fa (handoff CI
46415648091, all three jobs PASS). Verified old runtime commit
4877a060982cca3d46ba0193c757ee91d57dacf1, tree
f51232c653c9dbbccf26afde2784e83a51668a76, version 0.1.0-alpha.11.
Protected main remains 8d07ba3703d4ef7dcb942f57d36e2cb189dec51d.

Alpha.12 adds read-only preview of backup additions and existing IDs;
confirmation recalculates missing IDs from current storage. Canceled,
future-schema, invalid and duplicate-ID imports do not modify existing data.
Storage key and JSON schema 1 are retained. No dependency change.

Supplemental local Node v24.22.3:
- Combined Node tests: PASS 113/113 (13 lesson-library tests, 3 new).
- Python discovery: PASS 18/18.
- Targeted LDC: PASS session 2a014e91-963c-435a-8335-a5743f23e0c4,
  support ZIP PASS.
- Full LDC: API, LDC, typecheck, lint, build PASS, session
  f18e9988-c864-4068-903a-eb10ca8a4551, support ZIP PASS.
- Final browser-recovery harness: syntax and focused ESLint PASS.
- Live Chromium compatibility gate is hosted; not claimed locally.
  The hosted workflow pins and independently rebuilds old verified source
  without depending on expiring artifacts; both exact-source portable
  manifests must show distinct commits and distinct versions. It exercises
  same-origin persistent browser data, import preview and cancellation,
  unsupported future format refusal, confirmed import, deliberate corruption,
  alpha.11 fallback, newer backup recovery in alpha.11, old backup recovery
  in a fresh alpha.12 profile, and re-upgrade. Both packages verified afterward.

No destructive schema migration, paid call, deployment, or promotion.
Physical Windows, native Word, authorized live provider and deployment
acceptance remain NOT RUN.

## First hosted attempt and correction

Run 46417153563, exact 29ae492d7c7bcbbe46ed13476bd763dd083cd6e4:
dependency/audit, Node/Python/Redis, typecheck/lint/build, exact Linux
ZIP/extraction (1426 files), HTTP and packaged signed network, normal
Chromium acceptance PASS. Recovery harness FAIL: global ARIA alert
detachment waited on the permanently mounted Next.js route announcer
(`__next-route-announcer__`). Cross-version, Windows and handoff gates
skipped; no new candidate artifact published. Corrected the harness to
scope alert detection to the application main element. No production
code change in this correction. Exact-source retry required.

## Corrected exact-source hosted acceptance

Corrected commit 898e2f3668b9077afd484eeca37145e59fd5819e, tree
af720d18d3dbbff8dd9b789d752597f37e1a018a, run 46417660589: all
three jobs PASS. Linux job 141844372052, Windows job 141845655485,
prior alpha.11 handoff job 141846527823. Linux hosted 113/113 Node,
13/13 runtime Python, 4/4 isolated Redis and audit zero reported production
vulnerabilities. Handoff Python 5/5; Windows portable contracts, real
HTTP/assets and clean stop passed. Linux artifact 15376933251
(1426 verified files), Windows artifact 15376538810 (1656 verified files).
The descriptor in docs/releases/candidate-898e2f3 records their exact
outer artifact digests.

The distinct-version gate rebuilt clean alpha.11 4877a06 (1425 verified
files) alongside clean alpha.12. Real Chromium verified unchanged initial
storage, old backup preview/cancel, future-schema refusal, duplicate-ID
preservation and confirmed import, corrupted package refusal, alpha.11
rollback preserving newer records, backup restoration in both directions,
re-upgrade and both offline integrity checks. Schema 1 retained; no
destructive conversion. Physical Windows, native Microsoft Word, live
provider and deployment acceptance remain NOT RUN.
