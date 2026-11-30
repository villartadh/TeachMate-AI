# Portable local-first package

## Scope
Portable engineering candidate for Windows x64 and Linux x64, created by
GitHub Actions after exact-source production build. Node.js 22 LTS must already
be installed; no project npm install or source checkout is needed. These are
OS/architecture-specific ZIPs, not native desktop installers. No public
deployment, real API key, learner records or live provider calls are included.
Linux tests browser acceptance and recovery; Windows tests real production HTTP,
assets, process lifecycle, and extracted package integrity. Physical Windows
PC, native Word and live AI acceptance remain separate.

## Produce a candidate (developer/CI)
From a clean checkout with Node 22, run locked npm ci, then production build
with provider keys unset; run `python3 scripts/package_release.py create
--output <new-path>/TeachMate-AI-linux-x64.zip` (Windows: `python`).
Run `python3 scripts/package_release.py verify <archive>`, then
`python3 scripts/package_release.py extract <archive> <fresh-folder>`.
Run `python3 tests/package_smoke.py <fresh-folder>`. The packager refuses to
overwrite an existing archive or extraction folder, rejects private config,
unsafe portable names and machine-local links, and verifies ZIP and per-file
SHA-256. CI additionally requires a clean tracked tree and exact GITHUB_SHA.
Local dirty-tree build metadata is not an accepted exact-source candidate.

## Install and operate
Download the matching artifact from a fully successful CI run; verify its
sidecar SHA-256, then extract into a new folder. Read START-HERE.txt.

- Windows: double-click VERIFY-TEACHMATE.cmd for offline verification, then
  START-TEACHMATE.cmd.
- Linux: `sh start-teachmate.sh --verify` then `sh start-teachmate.sh`.
- Both: `node start.cjs --verify` verifies all inventoried files without
  starting a server or loading .env.local. Normal startup repeats this check
  before loading settings/starting Next. Failure blocks startup and gives safe
  recovery instructions. No private configuration is printed.

The server binds only to 127.0.0.1 and defaults to port 3100; stop it with Ctrl+C.
An optional private .env.local file is never bundled. Keep credentials private,
never expose local mode through a proxy/tunnel, and do not enable network mode
for production without separate deployment approval.

The checksums detect missing/modified inventoried files, not malicious content
that changes the verifier and manifest together. Verify the original ZIP
checksum from a trusted CI source before extracting; never run a modified or
unknown package. Runtime-generated cache files and operator-created private
settings are intentionally not inventoried. A checksum is not a signature.

## Backup and rollback rehearsal
1. In Lesson Library, load saved lessons and download a backup. Keep the JSON
   privately outside program folders. Browser data is localStorage, dependent
   on exact origin and browser profile. Assessment/worksheet/reviewer/rubric drafts
   are not part of this lesson backup.
2. Keep the previous verified package intact. Stop the previous server,
   extract the next package beside it, verify and start it on the same URL.
3. Open the same browser profile, load saved lessons and verify the library.
   If the new package fails, stop it, restart the previous verified folder,
   and check saved lessons again. Never clear browser data or overwrite files.
4. In a new profile, import a reviewed library backup. Import adds missing IDs
   and never overwrites existing lessons. Repeat imports are idempotent. Invalid
   imports do not change existing data. If existing browser data is unreadable,
   preserve it, use a separate profile and restore a reviewed backup there.
5. If the URL or port must change, export/import as above. Avoid keeping two
   different packages open at the same time. Copy a private .env.local only
   deliberately and separately, if appropriate; never include it in evidence.

CI rehearses two independently extracted folders of the same candidate using
a real isolated persistent Chromium profile. The separate alpha.11 → current candidate
gate additionally rebuilds the pinned verified alpha.11 source and compares
distinct exact-source packages: retained localStorage data, old backup
compatibility, read-only import preview/cancel, refusal of a newer schema,
corruption refusal, rollback with new-version edits preserved, restore in
both directions in fresh profiles, and re-upgrade.

Alpha.12 previews how many backup records will be added and how many have
already-saved IDs before confirming. Existing IDs are always preserved, even
if the backup contains a different revision. A newer backup schema is
rejected without modifying existing records. Schema 1 and the browser
storage key are deliberately unchanged; software-version compatibility is
not a schema conversion. Neither automated gate substitutes for physical
operator acceptance.

## Acceptance status and operating boundaries
- Engineering: exact-source dependency, audit, API, unit, LDC, portable
  integrity, browser and OS smoke checks must pass.
- Manual installation and GUI use on intended physical Windows PC:
  NOT RUN until operator acceptance evidence exists.
- Word opening/layout on native Microsoft Word: NOT RUN.
- Live provider with approved credentials/budget: NOT RUN.
- Public deployment, gateway authentication and operational security: NOT RUN.
- Do not promote protected main or an alpha release until the applicable
  acceptance gates are explicitly reconciled. Keep verified candidate
  artifacts, manifests and CI run links for rollback.

The alpha.13 candidate adds an offline blank rubric option and reviewed A4
Word scoring sheets. See the [alpha.13 operator manual and handoff](releases/candidate-741cb69/README.md)
for exact source, verified platform downloads, safe scoring and remaining gates.
