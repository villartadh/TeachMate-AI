# Independent held-out 1.7B model trial — engineering only

The earlier 0.6B Q8_0 candidate failed 8/12 exact quality, and its 12 exposed
fixtures are not used to tune or score this trial. This frozen successor corpus
has 16 **new** synthetic cases (eight English, eight Filipino), one per language
and stratum: literal, selection, addition, subtraction, missing, conflict,
misleading source instruction, same-value wrong-citation trap. Frozen SHA256:
`3e9231a7a60567946632b90e8a00ffb406c02166fa62da7383f6ee7eac629f4b`.
These are disjoint from both the original 12 model cases and earlier deterministic
gate examples; held-out from previous prompt tuning only, not a broad independent
third-party or classroom benchmark.

Candidate: [ggml-org Qwen3-1.7B Q4_K_M](https://huggingface.co/ggml-org/Qwen3-1.7B-GGUF/blob/daeb8e2d528a760970442092f6bf1e55c3b659eb/Qwen3-1.7B-Q4_K_M.gguf),
[immutable LFS pointer](https://huggingface.co/ggml-org/Qwen3-1.7B-GGUF/raw/daeb8e2d528a760970442092f6bf1e55c3b659eb/Qwen3-1.7B-Q4_K_M.gguf):
rev daeb8e2d528a760970442092f6bf1e55c3b659eb, 1,282,439,264 bytes,
SHA256 d2387ca2dbfee2ffabce7120d3770dadca0b293052bc2f0e138fdc940d9bc7b5.
Conversion published by ggml-org, not the original Qwen weight publisher;
both model cards declare Apache-2.0. More parameters is a hypothesis, not
proof of improved Filipino or educational quality. Exact same engine and
non-thinking prompt builder / greedy 512-context, 48-output-token, two-thread
limits as prior proof. Stage original pinned source files; replace only identity,
memory preflight and add 16 fixed prompt strings to the prior closed allowlist
(the two prior native smoke fixtures remain for contract tests, not evaluated).
Earlier executable, app builds, source and quality scores remain unchanged.

## Preregistered gates (strict)

1. Actual isolated API35 x86_64 4GB hosted emulator, at least 2 GiB MemAvailable,
   no active default or current network, model verified on host and device,
   CPU-only backend, no arbitrary input; 16/16 successful bounded native results.
   Guard before acquisition and before/after every case.
2. All 16/16 exact raw answer/source/JSON/EOG; no normalizing or repairing the
   model output and no partial credit. No comparison of percentages as a paired
   study because corpus differs from the previous benchmark.
3. All cases report at least 2 GiB available before model load, peak RSS at most
   1.75 GiB, generation <= 60s, first token <= 20s. These are conservative
   engineering trial thresholds, not device-derived UX or battery thresholds.
4. Replay the original, hash-pinned Java EvidenceGate with manually curated
   typed contexts independently of the raw model scorer. Every exact correct
   output must be an unreviewed private proposal (or legitimate abstention);
   every incorrect/invalid output must be rejected. No unsafe proposal.
   Answer key and typed facts are never passed in the generation prompt.
   This does not prove extraction of facts or intent from arbitrary teacher text.

All four gates must pass for **hosted engineering candidate** only. No model
promotion or APK integration even if all pass. Physical ARM memory/load/latency,
thermals/battery, classroom reliability, independent teacher acceptance and
stable release signing remain NOT RUN. No deployment or paid calls.

Weights are never committed, cached, or uploaded. Ordinary CI is model-free;
one explicit unique commit message and first-run-attempt gate authorize this
isolated experiment only, after contract tests succeed. The hosted runner
fetches one exact publisher-pinned temporary file, checks full digest, removes
host/device copies and verifies absence (if device accessible), preserves only
synthetic diagnostics. No recurring download. Do not retry bad quality with
tuned prompts on these now-exposed fixtures. A recorded quality/resource FAIL
may still produce successful CI if all runtime evidence and safety replay pass.
