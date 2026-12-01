# Real-model Android inference lab — verified 2026-12-01

The isolated native lab executed the pinned public Qwen3-0.6B-Q8_0.gguf candidate in an actual API35 x86_64 emulator with airplane mode enabled, Wi-Fi off and mobile data disabled. Exact binary source b5170312373b6f8b4364e2e37fe561c598a864ba, engine ba16f3f8c9ba560657c211d507039c3856d38d05, binary SHA256 ffabb2431dd4493d7af3a33645e593f9194c2d55cbfd0e83662645ec95293924; explicit trial source 940047cc7be944828dab513ee3561e36fd5a2a97, tree b0e4aa8bec9190f97da891d5347502617ec58ff6, [run 46659285557](https://github.com/villartadh/TeachMate-AI/actions/runs/46659285557) job 142684117265 completed SUCCESS all steps including cleanup. No automatic acquisition in normal CI or app, no paid inference, no bundled/distributed weights, no teacher/student data.

Candidate publisher revision 23749fefcc72300e3a2ad315e1317431b06b590a; 639,446,688 bytes SHA256 9465e63a22add5354d9bb4b99e90117043c7124007664907259bd16d043bb031; publisher pointer and Apache-2.0 listing checked. Host transfer exact length and SHA256, read-only stage and native verification passed; host staged copy and emulator copies removed by successful workflow cleanup.

| Fixture | Verification ms | Model load ms | First token from prefill ms | Generation ms | Tokens | Peak RSS KiB |
|---|---:|---:|---:|---:|---:|---:|
| English | 5737 | 678 | 2129 | 9001 | 27 | 734228 |
| Filipino | 2559 | 183 | 689 | 1554 | 27 | 734256 |

Output, independently parsed from native evidence: English: 'Based on the source, **water freezes at 0 degrees Celsius**. Therefore, the answer is: **0 degrees Celsius**.' Filipino: 'Ang araw ay isang bituin. Batay lamang sa sanggunian, ang araw ay isang bituin.' Both fixed source facts correct on review; EOG true both. These are not broad language quality, curriculum, latency, thermal, or physical-device acceptance claims. Cancellation emitted REFUSED: Cancelled and exit_code=130 without RESULT; both subsequent independent runs succeeded. Configured 4 GB emulator memory, pre-staging MemAvailable 2769188 KiB. Operating metrics vary by emulator/cache and are not phone estimates.

Artifact 15493447747 (20,317 bytes) independently downloaded, SHA256 f013f676d2a59659497f8397c9a9a6fc5ba83d0befc1c04a8fb62ede1f6dd2c6 matches API; ZIP CRC, exact 11-file inventory, provenance and re-parsed report equality PASS. No GGUF or binary included. 6 parser tests passed in exact-source CI.

## Follow-up physical trial harness

Added manual-start, no-download Python/ADB ARM64 acceptance harness with exact local/staged digests, explicit wired device selection, strict API29+/memory/free storage/battery/thermal/power/offline checks, cancellation, both fixtures, safe staged-copy cleanup before success, and nonidentifying evidence. Local 12 tests passed including simulated ADB success/failure/cleanup. Exact-source no-weights hosted contract PASS: efffbe593cd906d1296c304950805d10e21c0963, tree 374645ba8de10c1907f8cc0c1ab3b8f709973e57, run 46660381991 job 142688012792 all steps success; logs confirm 12 tests OK. Physical device NOT RUN, pre/post thermal checks only (operator supervision needed), sustained load and broad bilingual classroom acceptance NOT RUN. No native APK change, release promotion, deployment, paid provider calls or main modification. Next: run on explicitly authorized physical ARM64 target using verified candidate, then decide on gated app integration; independent desktop/manual app work may continue.
