# Portable local-first package

## Scope
Portable engineering candidate for Windows x64 and Linux x64, created by the
GitHub Actions workflow after exact-source production build. Node.js 22 LTS
must already be installed; no project npm install or source checkout is needed.
The packages are OS/architecture-specific, not native desktop installers.
No public deployment, API key, learner records or live provider calls are part
of the verification. Linux browser acceptance runs against the relocated
package; Windows runs real production HTTP, static asset and process lifecycle
checks. Physical Windows PC, native Word and live AI acceptance remain separate.

## Produce a candidate (developer/CI)
From a clean checkout with Node 22, run locked npm ci, then production build
with provider keys unset; run `python3 scripts/package_release.py create
--output <new-path>/TeachMate-AI-linux-x64.zip` (Windows: `python`).
Run `python3 scripts/package_release.py verify <archive>`, then
`python3 scripts/package_release.py extract <archive> <fresh-folder>`.
Run `python3 tests/package_smoke.py <fresh-folder>`. The packager refuses to
overwrite an existing archive or extraction folder, rejects private config and
machine-local links, and verifies ZIP and per-file SHA-256. CI additionally
requires a clean tracked tree and exact GITHUB_SHA. Local dirty-tree build
metadata is never evidence of an accepted exact-source candidate.

## Install and operate
Download the matching artifact from a fully successful CI run; verify its
sidecar SHA-256, then extract it into a new folder. Read START-HERE.txt. On
Windows double-click START-TEACHMATE.cmd; on Linux use
`sh start-teachmate.sh`. The server binds only to 127.0.0.1 and defaults to
port 3100; stop it with Ctrl+C. An optional private local .env.local file is
never bundled. Keep credentials private, and never expose local mode through
a proxy/tunnel. Network generation is not approved.

## Preserve and restore data
Before upgrading, export a lesson library backup and preserve the previous
package and private settings separately. Browser data is origin/profile
specific: use the same exact URL and browser profile. Stop the old package
before starting the new one. To roll back, stop the new instance and restart
the previous verified folder; restore a reviewed backup only when required.
Never overwrite a protected baseline or delete user data to install a package.
