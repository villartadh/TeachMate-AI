# Handoff preparation — 2026-11-30

Pinned runtime candidate 4877a060982cca3d46ba0193c757ee91d57dacf1
(0.1.0-alpha.11), run 46401644349, both platform jobs PASS. No runtime
source or dependency changes in handoff preparation.

- Operator manual and engineering report: editable DOCX, each rendered and
  visually inspected at three Letter-size pages; final rendered PDFs retained.
  Native Microsoft Word acceptance remains NOT RUN.
- `python3 -m unittest discover -s tests -p 'handoff_package_test.py'`: PASS
  5/5 covering exact Git blobs despite worktree drift, support ZIP exclusion,
  deterministic split, refusal to overwrite, tamper plus rewritten sidecar,
  invalid sidecar, missing docs, mismatched Git tree and unsafe paths.
- Two distinct output folders independently built and verified, then compared
  byte for byte: PASS. Source 169 exact Git files, excluding 9 historical
  support ZIPs. Handoff 8 files (7 fixed documents/records and generated manifest).
- Local SHA-256 (same Python/zlib and committed files):
  source `0784611a7085a907b01956c7196af37e56049e017656a52886813268cfa9c4d5`;
  handoff `6609d7c50b220b645f84c13480706960e8876ef1bb3408c7137acf69d450e436`.
  Hosted archives have their own inner ZIP sidecars; compare those locally.
- CI handoff job re-runs tests, independently verifies both archive inventories
  and sidecars, compares repeat builds and uploads separately after new
  engineering and Windows jobs pass. Hosted handoff gate pending.
