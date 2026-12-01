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

## Hosted publication confirmed

Handoff workflow commit a9a85e2afa8122b3dc0692f55d3ab13da4bc8f4e,
tree 83321cf79d159781d96e1afd3af15acbf0a567a5.
Run 46428568851, job 141881870604: all nine steps PASS, including ten contract
tests, exact prior runtime provenance, and repeatable source and handoff builds.
Only the standalone handoff workflow ran for this documentation/tooling change.

| Artifact | ID | GitHub outer ZIP SHA-256 |
|---|---:|---|
| Source | 15382976914 | c280fb636679511b138e0116565fcae1c639cbfda90c054257374f8342053ef5 |
| Handoff | 15382922120 | 475c07c146fb3c82a979fc9b058d744f4fcbf1baec3efe82386eddacaec41344 |

Both actual hosted artifact downloads independently validated: outer digests,
inner SHA-256 sidecars, exact Git inventory and all handoff hashes PASS.
Both inner archive bytes and sidecars match the independent local builds.
Artifacts available subject to repository access and retention until
2026-12-14. No change to canonical runtime 741cb69 or protected main.
