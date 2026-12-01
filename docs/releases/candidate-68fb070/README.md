# TeachMate AI — Alpha.22 engineering candidate

Engineering PASS, not promoted. Exact runtime: `68fb0703447803630d5ae919381469fb0da1c45e` (tree `4be1634a204f5e7f8db4b228879ee1ccc14c770a`), verified in [run 46546607481](https://github.com/villartadh/TeachMate-AI/actions/runs/46546607481).

## Runtime downloads

- [Windows x64 artifact](https://github.com/villartadh/TeachMate-AI/actions/runs/46546607481/artifacts/15439242231) — 1,691 inventoried files.
- [Linux x64 artifact](https://github.com/villartadh/TeachMate-AI/actions/runs/46546607481/artifacts/15439485247) — 1,461 inventoried files.

Both outer and inner archives were independently checked; see [the exact-source evidence](../../evidence/alpha22-hosted-2026-12-01.md). Artifacts expire on 2026-12-15. Verify the inner ZIP with its sidecar, extract into a fresh directory, and retain the previous candidate and private browser backups. Node.js 22 LTS is required. Do not overwrite a verified installation.

## Source and document handoff

The document text and rendering script are version controlled. The dedicated handoff workflow will render Word/PDF copies from these sources into a temporary staging directory and verify the package from the exact pinned Git commit. It does not rebuild the runtime. The generated documents may differ byte-for-byte from earlier locally rendered copies; the existing package builder checks exact staged bytes and reproducibility of archives given those inputs. No claim of byte-identical rendering across different renderer versions or times is made.

To reproduce with python-docx, LibreOffice Writer, Liberation Sans and Poppler installed, from a full Git checkout:

```sh
python3 docs/releases/candidate-68fb070/render_documents.py docs/releases/candidate-68fb070 ./alpha22-staging
python3 scripts/package_handoff.py build --candidate ./alpha22-staging --output ./alpha22-handoff
python3 scripts/package_handoff.py verify --candidate ./alpha22-staging --output ./alpha22-handoff
```

Both output directories must be new. Source and handoff archives are separate. The source archive contains the exact candidate Git blobs except historical support ZIPs listed in its manifest. The handoff contains the rendered Word/PDF documents, README, checklist, descriptor and inventory. Native Word, physical-device and classroom acceptance remain separate. No paid calls or public deployment are required for local use. This package is not an Android APK or verified installed PWA. Do not advance the handoff selector until the rendered documents and both exact-source archives have been independently checked.
