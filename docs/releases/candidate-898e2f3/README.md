# TeachMate AI — verified alpha.12 candidate handoff

**Engineering PASS; not promoted.** The source and runtime archives are pinned
to commit `898e2f3668b9077afd484eeca37145e59fd5819e`, tree
`af720d18d3dbbff8dd9b789d752597f37e1a018a`, version `0.1.0-alpha.12`.
Protected main remains `8d07ba3703d4ef7dcb942f57d36e2cb189dec51d`.
The handoff tooling and documents were added afterward; they do not change the
identified candidate or promote it.

## Changes and recovery
Alpha.12 previews the count of new and existing-ID lessons before
confirmation; cancel preserves existing browser data. Backups using a newer
unsupported schema are refused. The storage key and backup schema 1 remain
compatible with verified alpha.11 (4877a06). Hosted Chromium passed actual
distinct-version upgrade, confirmation/cancellation, rollback preserving new
records, fresh-profile restores in both directions and re-upgrade. This is
software-version compatibility, not a schema conversion or physical-device
acceptance.

## Downloads and verification

- [Exact-source successful engineering run 46417660589](https://github.com/villartadh/TeachMate-AI/actions/runs/46417660589)
- [Linux x64 runtime artifact 15376933251](https://github.com/villartadh/TeachMate-AI/actions/runs/46417660589/artifacts/15376933251)
- [Windows x64 runtime artifact 15376538810](https://github.com/villartadh/TeachMate-AI/actions/runs/46417660589/artifacts/15376538810)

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
Runtime archives, support ZIPs, installed dependencies, private settings
and working files are not bundled in the handoff archive. The source and
handoff ZIPs each have their own SHA-256 sidecar.

Windows: `Get-FileHash -Algorithm SHA256 path-to-archive.zip` in PowerShell.
Linux: `sha256sum -c path-to-archive.zip.sha256` from the sidecar directory.
Compare with the trusted matching sidecar before extraction.

## Contents

- Editable and PDF Operator Manual — installation, generation, review, exports,
  browser-data backup, fresh-folder replacement, rollback and troubleshooting.
- Editable and PDF Engineering Report — IMRAD, exact evidence, limitations.
- `candidate.json` — machine-readable candidate identity and test evidence.
- `acceptance-checklist.md` — remaining acceptance, without invented results.
- `handoff-manifest.json` — generated source and handoff inventory.

From a full repository checkout containing the handoff tools, reproduce and
verify both archives (no npm install, provider key or network needed):

```sh
python3 scripts/package_handoff.py build --candidate docs/releases/candidate-898e2f3 --output ./handoff-output
python3 scripts/package_handoff.py verify --candidate docs/releases/candidate-898e2f3 --output ./handoff-output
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
