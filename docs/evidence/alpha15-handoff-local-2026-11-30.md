# Alpha.15 version-matched handoff — local verification

- Exact development parent c72cf64f43b7d8cc00045376ee4a97e1159df0c9;
  pinned runtime c522e501f832ab7f0aaeb2515861b24294ab48c2, tree
  a8ad293f43f4c651bf5622beb3d533cfbc786991; version 0.1.0-alpha.15.
- Independently rechecked live engineering run 46437010413: Linux
  141911578979 and Windows 141913166347 both PASS. Runtime artifacts
  15387348458 and 15387961234 match the exact source and recorded digests,
  unexpired. No duplicate runtime CI.
- Updated editable operator manual (5 Letter pages) and IMRAD report
  (3 Letter pages) from the existing generator, including key-free ILAW/DLL,
  explicit save/update and direct exports. Rendered to matching PDFs with
  LibreOffice and checked every page image visually for fit and legibility.
  Native Microsoft Word acceptance remains NOT RUN.
- Handoff package contracts 5/5 and CI provenance contracts 5/5 PASS.
- Built pinned source and document handoff ZIPs twice, compared outputs
  byte-for-byte, and independently verified archive inventory, exact Git
  blobs, per-file hashes and SHA-256 sidecars. Source: 245 tracked files,
  18 historical support ZIPs excluded; handoff: 8 entries including manifest.
- Source SHA-256:
  3bff71305f9c7219be2c9d5058ce4fd077c34da29536948785613c0e6f64bcf5
- Handoff SHA-256:
  dd6e992b3213d0fc25e3ae3b3e1cccfdc1f5524be6f2a8c18d420231a3bf10e0
- Local PASS; standalone hosted handoff publication pending. Runtime source
  untouched; no paid calls, deployment, main change or promotion.
