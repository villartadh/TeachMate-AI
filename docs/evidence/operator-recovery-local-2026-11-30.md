# Operator integrity / recovery candidate — 2026-11-30

Parent exact network-admission candidate ad0f52c0b860da1403dcef5655b39d3b8aed4cdc; run 46397956694 Linux/Windows PASS. Main preserved at 8d07ba3703d4ef7dcb942f57d36e2cb189dec51d.

Scope: offline extracted-file SHA-256 verification, automatic verification before starting the loopback server, safe recovery guidance, portable path restrictions, Windows verification launcher and operational backup/rollback instructions. No dependencies changed. Checks detect inventoried-file damage; do not establish authenticity or scan extra runtime/cache/private files. Operator recovery rehearsal uses two separately extracted folders of the same source version, not cross-version migration.

Supplemental local Node 24.22.3:
- Combined Node application and LDC regressions: PASS 110/110 (8 launcher contracts including modified/missing file, unsafe inventory, links and offline verify).
- Python discovery: PASS 13/13.
- Targeted LDC: PASS session ed0f4382-1452-4a66-833d-cda882b15fef, support ZIP PASS.
- Full LDC: PASS session a11fa8ee-e729-45b8-b63f-fb7e0c89d44d, API/LDC, typecheck, lint and production build; support ZIP PASS.
- Local ZIP create/extract: PASS 1416 verified files. Two fresh independent extraction folders. Real portable HTTP and assets, offline verify, same-length corruption refusal by verification and normal launch, restoration of test asset, clean stop, integrity after use PASS. Local dirty-source build only, not an exact-source distributable candidate.
- Persistent browser recovery scenario: BLOCKED locally by missing Chromium installation; official Playwright Chromium downloaded but sandbox disallowed Chromium's required socket/ptrace operations. No local browser PASS claimed. Hosted CI uses an isolated real Chromium profile and independently extracted copies. Exact-source Linux and Windows smoke and Chromium recovery must PASS before preserving artifacts.
- Native Microsoft Word, physical Windows operator, live provider with funded key, public deployment and cross-version migration: NOT RUN. No paid calls, no promotion.
