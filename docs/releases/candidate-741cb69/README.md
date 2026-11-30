# TeachMate AI — verified alpha.13 candidate handoff

**Engineering PASS; not promoted.** The source and runtime archives are pinned
to commit `741cb69bd000e228465e02aaee6412ea63c11b00`, tree
`dfd0afeec8300864b8feed6cb048386db25082f2`, version `0.1.0-alpha.13`.
Protected main remains `8d07ba3703d4ef7dcb942f57d36e2cb189dec51d`.
The handoff tooling and documents were added afterward; they do not change the
identified candidate or promote it.

## Changes and recovery

Alpha.13 introduces Rubric Creator for Grade 4–6 classroom performance tasks.
Teachers may create a blank rubric without a provider or generate an English
or Filipino structured draft with authorized credentials and budget. Set 2–8
criteria, complete four distinct performance levels (4, 3, 2, 1 points),
edit names and descriptors, and review before downloading editable A4 Word
scoring sheets. Criterion maximum is four points, with equal weighting;
total maximum is 8–32 points. Every edit resets the review confirmation.
Rubric drafts do not persist in Lesson Library; export before leaving.

Exact-source Chromium passed manual creation, mock AI generation, revision,
review gating, localized Word download, and responsive mobile checks. The
inherited backup preview and unsupported-schema refusal retain storage and
backup schema 1. Actual compatibility rehearsal used the verified alpha.11
(4877a06) baseline and alpha.13 (741cb69), not alpha.12. Hosted persistent-profile
upgrade, rollback preserving new records, fresh-profile restores both ways and
re-upgrade passed. This is not physical-device or classroom acceptance.

## Downloads and verification

- [Exact-source successful engineering run 46426438369](https://github.com/villartadh/TeachMate-AI/actions/runs/46426438369)
- [Linux x64 runtime artifact 15381237420](https://github.com/villartadh/TeachMate-AI/actions/runs/46426438369/artifacts/15381237420)
- [Windows x64 runtime artifact 15381836883](https://github.com/villartadh/TeachMate-AI/actions/runs/46426438369/artifacts/15381836883)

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

- Editable and PDF Operator Manual — installation, generation, blank and AI rubric workflows, review, exports,
  browser-data backup, fresh-folder replacement, rollback and troubleshooting.
- Editable and PDF Engineering Report — IMRAD, exact evidence, limitations.
- `candidate.json` — machine-readable candidate identity and test evidence.
- `acceptance-checklist.md` — remaining acceptance, without invented results.
- `handoff-manifest.json` — generated source and handoff inventory.

From a full repository checkout containing the handoff tools, reproduce and
verify both archives (no npm install, provider key or network needed):

```sh
python3 scripts/package_handoff.py build --candidate docs/releases/candidate-741cb69 --output ./handoff-output
python3 scripts/package_handoff.py verify --candidate docs/releases/candidate-741cb69 --output ./handoff-output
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
