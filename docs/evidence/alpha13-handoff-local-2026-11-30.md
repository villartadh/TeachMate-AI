# Alpha.13 handoff verification — 2026-11-30

Runtime candidate: 741cb69bd000e228465e02aaee6412ea63c11b00,
tree dfd0afeec8300864b8feed6cb048386db25082f2, version 0.1.0-alpha.13.
Protected main unchanged. Exact successful engineering run 46426438369;
Linux artifact 15381237420 and Windows artifact 15381836883 verified
independently in the previous runtime checkpoint.

- Candidate descriptor, README and acceptance matrix created in
  releases/candidate-741cb69; older candidate directories preserved.
- Editable operator manual (4 Letter pages) and IMRAD engineering report
  (3 Letter pages) rendered to matching PDFs. All seven page images
  visually reviewed for legibility, table layout, page boundaries and
  footer numbering. This is document render QA, not native Word application
  acceptance.
- Local handoff and provenance contracts: 10/10 PASS.
- Exact engineering run, Linux/Windows jobs, cross-version step and both
  artifact digests verified against actual GitHub Actions metadata.
- Two independent builds of separate archives byte-identical; each ZIP's
  sidecar, inventory, CRC, and content hashes PASS.

| ZIP | Inventory | SHA-256 |
|---|---|---|
| Source | 211 exact Git blobs; 14 historical support ZIPs excluded | 1dd3eee6dcb946bb0279d0a88268172dc9f4c2992a3cbd3718745c1d542bafb9 |
| Handoff | 8 files including inventory | 3672a19e84c51832d62cbff85e9358723dabb4b1c4c9d2673678db0e8e5e01d5 |

Hosted standalone handoff publication pending. No changes to runtime source,
paid calls, public deployment or promotion; manual acceptance gates remain
separate. Hourly development schedule unchanged.
