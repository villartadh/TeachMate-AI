# TeachMate Android native inference lab — verification checkpoint (2026-12-01)

## Verified isolated Android native inference lab — 2026-12-01

Exact source `b5170312373b6f8b4364e2e37fe561c598a864ba`, tree `90d4557c296e43da20ac2ffcb7ce20de1abaef70`, [run 46650808642](https://github.com/villartadh/TeachMate-AI/actions/runs/46650808642) SUCCESS: host contract 142654168106, x86_64 142654347256, arm64-v8a 142654347285, real API35 emulator 142655604616 all completed success. Initial run 46650478166 host PASS but failed both cross-builds before compilation because NDK preview license was not accepted; corrected to published runner preinstalled stable NDK 29.0.14206865 and SDK CMake 3.31.5 without accepting preview terms. Actual pinned llama.cpp engine ba16f3f8c9ba560657c211d507039c3856d38d05 CPU-only binaries cross-built and independently downloaded; no weights. Offline x86_64 emulator initialized the CPU backend, no GPU/RPC/model loaded, missing-model and arbitrary-fixture refusals PASS; separate downloaded evidence independently verified. Host SHA-256 standard vectors, full same-size counterfeit digest refusal, cancellation, writable/symlink refusal and 21 additional local independent hashlib comparisons PASS. Exact upstream header syntax check PASS. Artifacts: ARM64 15490068245 and x86_64 15489883463, emulator evidence 15490213407. All outer hashes, CRC, binary digests, ELF machine and interpreter, platform dependencies and provenance independently checked. No manual APK source/version change; Alpha.12 is still the verified installable debug APK. No actual model loaded, token generation, physical ARM run, quality, classroom acceptance or license clearance for release distribution. No main/runtime/selector merge, deployment, paid calls or auto-download. Next: controlled opt-in physical device/model trial with existing diagnostics and exact read-only publisher candidate, measure resource and bilingual source-grounding evidence; no model integration before acceptance. See [lab protocol](../../labs/android-inference/README.md).


## Independent archived evidence

| Artifact | ID | SHA-256 of downloaded ZIP | Binary SHA-256 / size |
|---|---:|---|---|
| ARM64 | 15490068245 | 71aa02b54169d3f839781ffd1abb713e26e62e65766352a5cf2466350d68d06f | a8cc48cab501bf7653d33e62ca3c467cc4c44129cc9738b1a8ed92948934aa11 / 6,084,208 B |
| x86_64 | 15489883463 | 617a197229af83449fe65be7498c30c006cb9f017d14969be3050ebfcda95c6b | ffabb2431dd4493d7af3a33645e593f9194c2d55cbfd0e83662645ec95293924 / 6,303,312 B |
| Emulator evidence | 15490213407 | ff3d8e2b276a511fee9999424f34c8295c84819ab1d4726952c96c194e92918b | not a binary |

Both binaries: ELF64 machine AArch64/x86-64 respectively, interpreter /system/bin/linker64, NEEDED only libm.so, libdl.so, libc.so; included upstream MIT/license notices, no model. Android API28 CLI baseline is separate from API26 APK. Artifact retention 7 days. Emulator evidence seven entries: SHA256SUMS, provenance, identity, backend, refusal, input-refusal, result. Binary hash matches x86_64. Exact text markers:
- `PASS cpu_backend=true gpu_offload=false rpc=false model_loaded=false`
- `REFUSED: Cannot open candidate regular file`
- `REFUSED: Unknown synthetic case`
- `PASS native process startup, CPU backend and closed input boundaries; no inference`

## Baseline audit

Independently re-downloaded Alpha.12 APK artifact 15468494913 outer SHA256 22dd0543e3371bc3671b1db3cff54205ffa1b3aa1011851a88f8c369e4a09fd2, inner APK c98c81c6b97c8450bf5cfdc19a65cbadbb17a623229dd176da37e9bdde7bce1f; exact source a5b356b37f2bda7df2e4444aad4ff92a59009e74. Emulator evidence 15469044231 outer SHA256 58b5ef0df572822237640ff5ae693bd48656dbef6bbcd69aa26168a439f74098, actual instrumentation and restart markers pass. Desktop handoff artifact 15442710916 ZIP digest e67d05aafc8dc55ddf50012ad6a02feafc36eb038dcd530c3921984c03ba5d3d, nested handoff digest and CRC PASS, exact Alpha.22 archive inventory. Desktop engineering 46546607481 and handoff 46553482134 successful. No new release claim. Main ref 8d07ba3703d4ef7dcb942f57d36e2cb189dec51d unchanged; branch listing reports protected=false and visible rulesets empty, branch-protection endpoint 403. Server protection not independently confirmed, no permission/ruleset changes. Keep main unchanged. Physical device/accessibility/printer/Word, classroom, actual provider and deployment, production signing remain operator/operational gates.

Final branch audit discovered the first documentation-only commit 41e0b916c064dab9083cc597f53f3521b981a5ea had omitted unchanged files due to a tree-base parameter error. A subsequent non-force restoration commit reconstructs the complete verified source tree with only these documentation updates. Neither accepted binary nor main was modified.
