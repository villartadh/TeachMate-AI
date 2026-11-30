# Alpha.12 handoff preparation — 2026-11-30

Pinned runtime candidate 898e2f3668b9077afd484eeca37145e59fd5819e,
tree af720d18d3dbbff8dd9b789d752597f37e1a018a, run 46417660589
(all jobs PASS). No runtime source or dependency changes in this handoff.

- Operator manual and IMRAD report updated to alpha.12; each rendered to
  three Letter PDF pages and all six visually inspected. Native Word not run.
- Two independent builds of both archives and byte-for-byte comparison:
  PASS. Exact source 186 Git files, 11 separately kept historical support
  ZIPs excluded; handoff 8 files, including manifest. Local inner ZIP hashes:
  source `4f02f8cf0e422e678784c25da5642843b3a9f0cf8d81d785b1fdad9a4fff6047`,
  handoff `6f03787a511c92bea8e4602bc38d65b1cc455ac0ce77f05cb9d18aee706abd8d`.
  Both SHA-256 sidecars independently check.
- Handoff package 5/5 and new CI evidence provenance 5/5 contract tests PASS.
  Prior runtime run, both job conclusions and exact artifact metadata also
  verified by GitHub API. Standalone workflow uses read-only Actions token to
  verify exact candidate evidence, enforces source commit/tree, checks both
  archive inventories, repeat-build determinism, checksums and uploads.
- Documentation-only pushes will no longer repeat runtime builds. This one
  workflow-change commit also triggers the engineering gate; its build is
  distinct from the pinned 898e2f3 candidate and does not relabel it.
- Preserve immutable alpha.11 documents and package identity. No promotion,
  paid AI calls, public deployment, physical Windows or native Word acceptance.
