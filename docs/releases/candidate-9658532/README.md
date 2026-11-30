# TeachMate AI — verified alpha.16 candidate handoff

**Engineering PASS; not promoted.** The source and runtime archives are pinned
to commit `96585322f8cf6f3b9b77ebd7e4bbb57a51ed20c8`, tree
`0b0dd6383ac5d1ae0a055286ab9f1efc5a3f3b05`, version `0.1.0-alpha.16`.
Protected main remains `8d07ba3703d4ef7dcb942f57d36e2cb189dec51d`.
The handoff tooling and documents were added afterward; they do not change the
identified candidate or promote it.

## Changes and recovery

Alpha.15 adds key-free ILAW and DLL lesson planning. Select the grade,
subject, topic, competency and format; choose Create blank lesson. Complete
all structured sections, including 1–20 objectives and materials each. State
why a section is inapplicable if needed. Save Changes commits the edits;
Save to Lesson Library persists the lesson explicitly. Reopen and Update
saved lesson preserves its ID and creation date. Download Word (A4 DOCX)
or Download printable HTML directly from the committed planner. Cancel
preserves existing content; replacing unsaved work requires confirmation.
The structured format is not an official curriculum document template.

Hosted Chromium verified the loaded planner after networking was disabled:
manual ILAW/DLL creation, validation, list editing, cancellation, no generation
requests, no storage before explicit save, direct exports, stable saved
identity and responsive layout. Prior manual and mock AI quiz, worksheet,
reviewer and rubric flows, answer-key isolation and library recovery also
passed. Loaded-page offline use is not an offline installation/navigation
guarantee. Storage and backup schema 1 remain unchanged. Exact alpha.11
(4877a06) to alpha.16 (9658532) upgrade, rollback, both-way backup restore
and re-upgrade passed. Physical-device and classroom acceptance remain separate.

From a source checkout with dependencies installed, run the existing targeted
or full LDC gate and open the printed progress.html path. Actual gate transitions
are written atomically and the browser refreshes every second until final
reporting. The view is provisional, not a heartbeat or a verified manifest.
Actual Chromium verified refresh without manual reload and final refresh stop.
No network listener, raw logs or provider calls are added.

## Downloads and verification

- [Exact-source successful engineering run 46444362175](https://github.com/villartadh/TeachMate-AI/actions/runs/46444362175)
- [Linux x64 runtime artifact 15389559328](https://github.com/villartadh/TeachMate-AI/actions/runs/46444362175/artifacts/15389559328)
- [Windows x64 runtime artifact 15390193876](https://github.com/villartadh/TeachMate-AI/actions/runs/46444362175/artifacts/15390193876)

The artifact archive digests in `candidate.json` refer to GitHub's **outer**
download archives, not to the individual portable ZIPs. Inside each runtime
artifact, verify the portable ZIP against its own SHA-256 sidecar before
extracting. Then run the extracted offline verifier. Downloads require repository
access and are subject to Actions artifact retention; retain verified copies
privately. Checksums detect changes but do not provide a digital signature.

The separately produced source ZIP contains exact Git blobs from the pinned
candidate, excluding only historical `docs/evidence/*/support.zip` files
(which remain in Git history). Its inventory, blob IDs, sizes, SHA-256 hashes
and exclusions appear in `handoff-manifest.json` in the handoff ZIP.
The two current runtime archives, support ZIPs, installed dependencies,
private settings and working files are not bundled in the handoff archive. The source and
handoff ZIPs each have their own SHA-256 sidecar.

Windows: `Get-FileHash -Algorithm SHA256 path-to-archive.zip` in PowerShell.
Linux: `sha256sum -c path-to-archive.zip.sha256` from the sidecar directory.
Compare with the trusted matching sidecar before extraction.

## Contents

- Editable and PDF Operator Manual — installation, manual and AI lesson planning, blank and AI quiz, worksheet, reviewer and rubric workflows, review, exports,
  browser-data backup, fresh-folder replacement, rollback and troubleshooting.
- Editable and PDF Engineering Report — IMRAD, exact evidence, limitations.
- `candidate.json` — machine-readable candidate identity and test evidence.
- `acceptance-checklist.md` — remaining acceptance, without invented results.
- `handoff-manifest.json` — generated source and handoff inventory.

From a full repository checkout containing the handoff tools, reproduce and
verify both archives (no npm install, provider key or network needed):

```sh
python3 scripts/package_handoff.py build --candidate docs/releases/candidate-9658532 --output ./handoff-output
python3 scripts/package_handoff.py verify --candidate docs/releases/candidate-9658532 --output ./handoff-output
```

The destination must not already exist. ZIP entries use fixed timestamps,
ordering and regular-file modes; archive bytes are reproducible with the same
Python/zlib implementation and the same committed document files. The verifier
re-reads the Git blobs, checks every entry, and checks both sidecars.

## Continuation

Keep the original verified runtime in a separate folder. Preserve synthetic
test data and private user backups separately. Do not overwrite existing data,
deploy publicly, incur live-provider charges, or promote main based on these
engineering results alone. The hourly development workflow need not change.
