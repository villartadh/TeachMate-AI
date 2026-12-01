# TeachMate AI — verified alpha.14 candidate handoff

**Engineering PASS; not promoted.** The source and runtime archives are pinned
to commit `91457ed76360d99aa33bb8f8bb2eeae6376fada9`, tree
`1cac0c1d9184a79cb83e87b328b3411eb3857712`, version `0.1.0-alpha.14`.
Protected main remains `8d07ba3703d4ef7dcb942f57d36e2cb189dec51d`.
The handoff tooling and documents were added afterward; they do not change the
identified candidate or promote it.

## Changes and recovery

Alpha.14 extends the key-free toolkit with blank quiz, worksheet and reviewer
drafts. Select a grade, subject, topic, competency, language and count (1–50).
Teachers fill every required item, explicitly choose each quiz answer, save
edits and review before export. Invalid blanks and duplicate quiz choices are
refused. Student copies omit answer keys; teacher copies include them. Rubric
creation with four levels and 2–8 equal-weight criteria remains available.
Toolkit drafts are temporary: export before leaving or replacing a draft.

Actual hosted Chromium loaded each page before disabling networking and
verified offline authoring, editing, review reset and localized downloads
without generation requests or storage writes. Existing AI mock workflows and
rubric regression passed. This is loaded-page offline authoring, not a PWA
installation or offline navigation guarantee. Lesson Library storage and backup
schema 1 are unchanged. Exact alpha.11 (4877a06) to alpha.14 (91457ed)
persistent-profile upgrade, rollback, fresh-profile restores both ways and
re-upgrade passed. Physical-device and classroom acceptance remain separate.

## Downloads and verification

- [Exact-source successful engineering run 46431555566](https://github.com/villartadh/TeachMate-AI/actions/runs/46431555566)
- [Linux x64 runtime artifact 15383119905](https://github.com/villartadh/TeachMate-AI/actions/runs/46431555566/artifacts/15383119905)
- [Windows x64 runtime artifact 15385850351](https://github.com/villartadh/TeachMate-AI/actions/runs/46431555566/artifacts/15385850351)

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

- Editable and PDF Operator Manual — installation, generation, blank and AI quiz, worksheet, reviewer and rubric workflows, review, exports,
  browser-data backup, fresh-folder replacement, rollback and troubleshooting.
- Editable and PDF Engineering Report — IMRAD, exact evidence, limitations.
- `candidate.json` — machine-readable candidate identity and test evidence.
- `acceptance-checklist.md` — remaining acceptance, without invented results.
- `handoff-manifest.json` — generated source and handoff inventory.

From a full repository checkout containing the handoff tools, reproduce and
verify both archives (no npm install, provider key or network needed):

```sh
python3 scripts/package_handoff.py build --candidate docs/releases/candidate-91457ed --output ./handoff-output
python3 scripts/package_handoff.py verify --candidate docs/releases/candidate-91457ed --output ./handoff-output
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
