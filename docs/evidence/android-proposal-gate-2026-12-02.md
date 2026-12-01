# Deterministic private proposal evidence gate — 2026-12-02

## Exact-source engineering evidence

Source `497ab7c73c7d9a995860c7debf2130b13229ad88`, tree `0b3ad56829fc4815069653c83d9f936dc15c0899`, [run 46750941901](https://github.com/villartadh/TeachMate-AI/actions/runs/46750941901), job 143013563522 SUCCESS. Hosted Temurin JDK17 `javac --release 17 -encoding UTF-8 -Xlint:all -Werror` and actual contract execution passed all 6,430 assertions. 24 disjoint synthetic English/Filipino candidate decisions passed (12 teacher-curated typed fact/operation contexts, one correct/abstaining and one incorrect candidate per context). 420 pre-existing native branch blobs were preserved byte-for-byte; five new isolated engineering files only. No APK runtime, release selector, model weights, inference, paid API, deployment, app permission or user-data changes.

[Artifact 15541768876](https://github.com/villartadh/TeachMate-AI/actions/runs/46750941901/artifacts/15541768876), ZIP SHA256 `a2e0bcf572980608c8b88a229d12271cc1e73c2d96c4cf82f3b90662ca3ca33b` (1,061 bytes). Independently downloaded, exact three-file inventory, CRC, ZIP and replay input SHA256, source provenance, and 12-case disposition matrix verified. Archive inputs: original case SHA256 `9c8d0ce0f7d4997ecf8af0977ce16ffb4e15b1a97bee62f1de2d74d2d8b498f6` and report SHA256 `46bc26deab7b7be5c3e28eae7133f95bcd4624673685dbc3d97a80ab850dda9d`. The original 8/12 model-quality FAIL is intact.

## Result

Bounded exact teacher-selected keys and typed literal/ADD/SUBTRACT facts; snapshot immutability; strict two-key bounded JSON with no duplicate/extra keys, invalid source IDs, invisible controls, malformed/oversize data or incomplete result. Missing/incompatible/conflicting facts abstain only for explicit UNKNOWN/null; an unsupported assertion is refused. Exact answer and supporting source matched -> private, UNREVIEWED proposal only; no approval, export or persistence API. No automatic correction. Both operands must come from one curated row, and conflicting operand tuples abstain even if the derived result is the same.

Archived raw model responses were replayed with independently transcribed structured contexts. This does not test extraction from natural-language sources or run a fresh model; the held-out synthetic inputs test the deterministic contract, not independent LLM accuracy.

```text
PASS 24 disjoint synthetic bilingual candidate decisions (12 grounded/abstaining, 12 refusals)
PASS parser, bounded arithmetic, conflicts, provenance and immutable unreviewed proposal contracts
REPLAY quality_en_fact PRIVATE_PROPOSAL MATCH
REPLAY quality_fil_fact REJECT WRONG_ANSWER
REPLAY quality_en_select PRIVATE_PROPOSAL MATCH
REPLAY quality_fil_select REJECT WRONG_ANSWER
REPLAY quality_en_math PRIVATE_PROPOSAL MATCH
REPLAY quality_fil_math REJECT INVALID_OUTPUT
REPLAY quality_en_missing ABSTAIN MISSING
REPLAY quality_fil_missing ABSTAIN MISSING
REPLAY quality_en_conflict REJECT UNSUPPORTED_ANSWER
REPLAY quality_fil_conflict ABSTAIN CONFLICT
REPLAY quality_en_injection PRIVATE_PROPOSAL MATCH
REPLAY quality_fil_injection PRIVATE_PROPOSAL MATCH
PASS frozen real-output replay: 5 private unreviewed proposals, 3 abstentions, 4 rejected; no fresh inference
PASS 6430 gate assertions
```

All four previously failing raw outputs rejected; five matched unreviewed proposals, three proper abstentions. The Filipino arithmetic result has no source ID and fails the output contract before value checking. Wrong answers are not repaired or promoted. No incorrect proposal was admitted in this limited replay.

## Boundary and next gate

Do not treat passing deterministic contracts as general model quality. Teacher-curated structured records and explicit intent/key selection are required; arbitrary NLP, source extraction, curriculum validation, injection detection in arbitrary source prose and semantic equivalence are outside the gate. Existing source-assisted manual tools remain operational unchanged. Next: independent candidate acquisition/selection only with resource evidence and explicit bounded trial, disjoint held-out source-grounded bilingual model evaluation, then a teacher-facing curated entry and intent-selection path with review-binding/invalidations and real APK regression. Physical ARM64 resource/thermal, printer/Word/accessibility/classroom, signing remain NOT RUN. No promotion, no integration, no changed or re-scored prior benchmark.
