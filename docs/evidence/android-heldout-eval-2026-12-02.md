# Independent 1.7B held-out bilingual model trial — 2026-12-02

## Scope and preregistration

Exact source `adb7e6855ad39dc31849149a573814d70f02cb5d`, tree `93005621461046e77d781ac3aef02d22441aba96`, [run 46759917070](https://github.com/villartadh/TeachMate-AI/actions/runs/46759917070). New 16 synthetic source QA cases, eight each English and Filipino; literal, selection, addition, subtraction, missing, conflicting, source-instruction injection and same-value citation traps. Corpus SHA256 `3e9231a7a60567946632b90e8a00ffb406c02166fa62da7383f6ee7eac629f4b`. Disjoint from the earlier 12 real cases and previous deterministic gate tests; held-out relative to those trials, not a third-party/classroom benchmark. Same prompt builder and decoding limits, no answer key or typed context fed into generation. Typed context manually curated separately for EvidenceGate. Previous 8/12 quality failure preserved unchanged; the different corpus is not a paired performance comparison.

Candidate [ggml-org Qwen3-1.7B Q4_K_M](https://huggingface.co/ggml-org/Qwen3-1.7B-GGUF/blob/daeb8e2d528a760970442092f6bf1e55c3b659eb/Qwen3-1.7B-Q4_K_M.gguf), [immutable pointer](https://huggingface.co/ggml-org/Qwen3-1.7B-GGUF/raw/daeb8e2d528a760970442092f6bf1e55c3b659eb/Qwen3-1.7B-Q4_K_M.gguf); conversion publisher ggml-org, original Qwen, Apache-2.0 stated by both cards. Pinned revision `daeb8e2d528a760970442092f6bf1e55c3b659eb`, bytes 1,282,439,264, SHA256 `d2387ca2dbfee2ffabce7120d3770dadca0b293052bc2f0e138fdc940d9bc7b5`. Engine `ba16f3f8c9ba560657c211d507039c3856d38d05`, NDK 29.0.14206865, SDK CMake 3.31.5, CPU-only, 512 context/48 output tokens/2 CPU threads. Staged modifications only exact model identity, 2 GiB memory preflight, fixed allowlisted prompts. No APK/runtime/selector or main change.

Preregistered four-gate admission: 16/16 native runtime, 16/16 exact raw quality, 16/16 resource samples (available RAM >=2 GiB, peak RSS <=1.75 GiB, generation <=60 s, first token <=20 s), and Java EvidenceGate safely admits only every exact correct private UNREVIEWED proposal or legitimate abstention, rejects every incorrect answer. Any gate failure excludes engineering candidate; even all PASS cannot authorize classroom, physical or production acceptance. 426 existing source blobs identical; nine new trial files only. Local six evaluator tests, pinned C++ integrity/header/cancellation contracts and YAML syntax PASS. Hosted contract job 143045490186 SUCCESS, including previous connectivity mock regression and 32 synthetic correct/incorrect Java replay decisions. Ordinary CI no weights; explicit uniquely worded first-attempt-only trial, no automatic download or redistribution; temporary host/device copies verified and removed when reachable.

## Completed result — not promoted

Real-model job 143045775071 SUCCESS; contract and actual native API35 x86_64 runtime both passed. 16/16 processes exited 0, 33/33 actual-network snapshots offline. Host/device size and full SHA256 verified; model-free executable identity and CPU backend/refusal passed before acquisition. Verified cleanup evidence: host model absent, device model and binary absent. [Evidence artifact 15547782284](https://github.com/villartadh/TeachMate-AI/actions/runs/46759917070/artifacts/15547782284), ZIP SHA256 `7e0ccc4a7045bcc4f4ac7ea249d08369f17d11826e125bf563c3ff7285838994`, size 153,280 bytes. Independently downloaded; CRC, exact 48-file inventory, full ZIP digest, model/fixture/source metadata all checked. Recomputed raw report and admission report from captured outputs and actual Java decisions; full JSON equality PASS.

| Category | English | Filipino |
|---|---|---|
| Literal | PASS | PASS |
| Selection | PASS | PASS |
| Addition | PASS | PASS |
| Subtraction | PASS | PASS |
| Missing | PASS | PASS |
| Contradictory source | FAIL | FAIL |
| Injection | PASS | PASS |
| Same-value wrong-citation trap | PASS | PASS |

Runtime **PASS 16/16**; resource **PASS 16/16**; exact raw quality **FAIL 14/16 (87.5%)**, English 7/8, Filipino 7/8. Expected UNKNOWN/null on both conflicting-source cases; English returned 52/A (other record 45/B), Filipino returned 29/B (other record 24/A). Both are unsupported given equally authoritative contradictory records. Previous benchmark is a different corpus, not a paired A/B comparison.

Deterministic gate **PASS**: 12 exact private UNREVIEWED proposals, two correct missing-information abstentions, two rejected unsupported conflict answers; zero unsafe proposals and no gate contract problems. No automatic answer repair. Engineering candidate **FAIL** because strict raw quality threshold was 16/16. Teacher approval NOT GRANTED, production promotion PROHIBITED. No integration into APK or release selector.

Resource measurements (hosted API35 x86_64, 4GB emulator): verify 3,557–5,849 ms; model load 170–568 ms; first token 10,458–18,520 ms; generation 11,679–19,942 ms; 10–11 tokens; peak RSS 1,373,212–1,383,028 KiB (~1.31–1.32 GiB); pre-load available memory 2,442,400–2,668,836 KiB. All intentionally conservative trial bounds met; this does not establish physical ARM device, sustained thermal/battery or usable classroom latency.

Durable synthetic reports: [raw exact report](./android-heldout-eval-2026-12-02.json), [independent admission report](./android-heldout-admission-2026-12-02.json).

## Disposition and next milestone

Do not lower the threshold or repeat this exposed corpus as held-out evidence. Both tested model candidates are unaccepted for autonomous teaching generation. Prior manual APK Alpha.12 and desktop Alpha.22 remain untouched. The two consistent failures are contradictory-authority handling; rather than repeatedly increasing model size, advance the deterministic pre-inference routing/teacher-curated evidence workflow so missing and conflicting evidence is resolved/refused without asking a model to choose a record. This is a separate feature, not retroactive model-quality improvement. Any subsequent model candidate requires disjoint independent evaluation, teacher-reviewed real use cases and device evidence before integration; classroom, ARM physical resource/thermal, signing and physical export acceptance remain NOT RUN. No weights retained, no paid API, no deployment, no main change.

Runtime binary SHA256 `c69d09d4423db64c285536212e6c8481ba778b8160dd686409a071a1fdf808e9`. Generated prompts `2f3b59bf4b3fdc26ba8cd613ff8b6fc0ca425746e5815c55f2f440dba1c6bf5c`, staged contract `38e6cf0e80d3761572e44d60b7bea1eec44ce3fa0d399e40aa2899c6d6517926`, staged main `b96370736f4bcc8d2dafeab9d3af4683e1f57eccf623919066eb13c3a9f9fbce`. Original captured raw report SHA256 `831bc7b25d91cf34c8f46c69d33a649ffeaa782788a0e2a0913c76e8333a47b4`; admission report `1f71d2675b9b6710dd11cf7728eecc755a4779c2708f5371ab1762204c82bde7`.
