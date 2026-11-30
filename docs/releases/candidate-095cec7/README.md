# TeachMate AI — Alpha.20 engineering candidate

Engineering PASS, not promoted. Exact runtime: `095cec76ee84986935ce974fff861de19e0cc682` (tree `e7ae6e35b677d44f49914ce3575a4ac5ebe2b73e`), verified in [run 46524887095](https://github.com/villartadh/TeachMate-AI/actions/runs/46524887095).

## Runtime downloads

- [Windows x64 artifact](https://github.com/villartadh/TeachMate-AI/actions/runs/46524887095/artifacts/15429706023) — 1,688 inventoried files.
- [Linux x64 artifact](https://github.com/villartadh/TeachMate-AI/actions/runs/46524887095/artifacts/15429915677) — 1,458 inventoried files.

Both outer and inner archives were independently checked; see [the exact-source evidence](../../evidence/alpha20-hosted-2026-12-01.md). Artifacts expire on 2026-12-14. Verify the inner ZIP with its sidecar, extract into a fresh directory, and retain the previous candidate and private browser backups. Node.js 22 LTS is required. Do not overwrite a verified installation.

## Source and document handoff

The document text and rendering script are version controlled. A local preview was rendered and checked; the dedicated handoff workflow will render new Word/PDF copies from these sources into a temporary staging directory and verify the package from the exact pinned Git commit. It does not rebuild the runtime. The generated documents may differ byte-for-byte from earlier locally rendered copies; the existing package builder checks exact staged bytes and reproducibility of archives given those inputs. No claim of byte-identical rendering across different renderer versions or times is made.

To reproduce with python-docx, LibreOffice Writer, Liberation Sans and Poppler installed, from a full Git checkout:

```sh
python3 docs/releases/candidate-095cec7/render_documents.py docs/releases/candidate-095cec7 ./alpha20-staging
python3 scripts/package_handoff.py build --candidate ./alpha20-staging --output ./alpha20-handoff
python3 scripts/package_handoff.py verify --candidate ./alpha20-staging --output ./alpha20-handoff
```

Both output directories must be new. Source and handoff archives are separate. The source archive contains the exact candidate Git blobs except historical support ZIPs listed in its manifest. The handoff contains the rendered Word/PDF documents, README, checklist, descriptor and inventory. Native Word, physical-device and classroom acceptance remain separate. No paid calls or public deployment are required for local use.
