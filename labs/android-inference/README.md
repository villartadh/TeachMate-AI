# Experimental Android CPU inference lab — separate from TeachMate APK

This lab is an engineering feasibility gate, **not an app release, model download, or AI feature accepted for teaching**. The manual app and its API 26 baseline are unchanged. No weights or engine source are committed; no automatic model acquisition, paid calls, arbitrary prompts, teaching records, persistent history, server, or new app permissions. No Android UI integration.

## Reproducible inputs

- Engine: ggml-org/llama.cpp commit `ba16f3f8c9ba560657c211d507039c3856d38d05` (MIT; exact clean checkout, retain upstream notices). [Pinned Android build guidance](https://github.com/ggml-org/llama.cpp/blob/ba16f3f8c9ba560657c211d507039c3856d38d05/docs/android.md).
- Android NDK `29.0.14206865`, SDK CMake `3.31.5`, API 28 baseline for separate CLI, arm64-v8a and x86_64. Static engine/libc++, CPU only, no RPC/GPU backends, no server/tools/common, no OpenSSL, no KleidiAI or OpenMP downloads. No dependency or app manifest change.
- Candidate **only**: Qwen3-0.6B-Q8_0.gguf, Apache 2.0 per publisher, publisher revision `23749fefcc72300e3a2ad315e1317431b06b590a`, exact length 639,446,688 bytes, SHA-256 `9465e63a22add5354d9bb4b99e90117043c7124007664907259bd16d043bb031`. [Pinned pointer](https://huggingface.co/Qwen/Qwen3-0.6B-GGUF/raw/23749fefcc72300e3a2ad315e1317431b06b590a/Qwen3-0.6B-Q8_0.gguf). Not downloaded/bundled by this lab; verify terms and free storage before obtaining a separate local copy. Do not distribute weights.

## Compile and inspect

Stable r29 and SDK CMake are pinned to the [actual hosted runner inventory](https://github.com/actions/runner-images/blob/ubuntu24/20261122.23/images/ubuntu/Ubuntu2404-Readme.md). Initial run 46650478166 reached the host contract but stopped on an unaccepted preview NDK license before compilation; this correction uses the existing stable toolchain without accepting preview terms. The new CI workflow compiles both ABIs using the explicit engine checkout and pinned toolchain. The host test checks SHA-256 known vectors, fixed source cases, correct-size bogus file rejection, cancellation, mutation flags and symlink refusal. CI inspects ELF machine/interpreter and dynamic library allowlist, verifies artifact hash, and boots an actual offline API35 x86_64 emulator to initialize the CPU backend and test missing-file and non-fixture refusal. It never loads a model or produces tokens. Build artifacts are separate engineering artifacts, not APKs, and retain upstream license notices; any wider redistribution still requires license review.

```bash
# On an engineering workstation with the pinned SDK tooling and separately obtained clean engine checkout:
bash labs/android-inference/build.sh /path/to/pinned/llama.cpp arm64-v8a /new/lab-output
(cd /new/lab-output && sha256sum -c SHA256SUMS)
```

## Opt-in physical trial (not performed by CI)

First run the Android Alpha.12 device check and capture its non-identifying diagnostic report. Confirm API >=28, supported 64-bit ABI, at least 1.5 GiB available memory after verifying the model, ample free space, charged battery, no thermal warning, and a controlled offline test device. The 1.5 GiB floor is an experimental refusal threshold, **not** a proven safe minimum. Keep the manual app data untouched. Do not disable device protections. No root required; an engineering workstation with adb and an explicitly authorized test device are required.

Use a new shell-private directory on the device, with no other writer; keep the staged candidate read-only. Do not run against removable/shared storage or files another process could modify. The program checks regular-file type, no final symlink, exact length, GGUF v3 header, SHA-256 and unchanged file metadata before passing the same open file to the engine; this is not a sandbox against a malicious privileged concurrent writer.

```bash
# Before copying, check the exact artifact and model digest locally.
adb shell getprop ro.product.cpu.abi
adb shell getprop ro.build.version.sdk
adb shell mkdir -m 700 /data/local/tmp/teachmate-inference-lab
adb push /new/lab-output/teachmate-inference-lab /data/local/tmp/teachmate-inference-lab/lab
adb push /path/to/Qwen3-0.6B-Q8_0.gguf /data/local/tmp/teachmate-inference-lab/candidate.gguf
adb shell chmod 700 /data/local/tmp/teachmate-inference-lab/lab
adb shell chmod 400 /data/local/tmp/teachmate-inference-lab/candidate.gguf
adb shell /data/local/tmp/teachmate-inference-lab/lab --identity
adb shell /data/local/tmp/teachmate-inference-lab/lab --backend-check
# With networking off and comfortable battery/thermal state, run one fixture at a time.
adb shell /data/local/tmp/teachmate-inference-lab/lab --synthetic-case english /data/local/tmp/teachmate-inference-lab/candidate.gguf
adb shell /data/local/tmp/teachmate-inference-lab/lab --synthetic-case filipino /data/local/tmp/teachmate-inference-lab/candidate.gguf
```

Explicit trial bounds: 512-token context, two CPU threads, 48 generated tokens, 8 KiB maximum output, 180-second hard process deadline including digest/load, no arbitrary input. SIGINT/SIGTERM ask cancellation during hash, load and CPU decode; hard timeout kills only the isolated lab process. Test interruption and rerun after cancellation, record status and no success marker. A cancelled/failed run must not be accepted. Native runtime may still fail or be killed by the OS; separate process is intentional. Run only when foreground and monitored. Stop if battery/thermal conditions worsen. No automatic retries.

The result line records exact digest, case ID, hash verification time, model load time, prefill-to-first-token time (excludes model/context creation), total generation time, tokens, EOG, available RAM before load and peak RSS from Linux getrusage; output is hex-encoded fixed synthetic text to avoid emitting malformed UTF-8 or terminal control characters. Decode/inspect privately. English expected source fact: 0 degrees Celsius. Filipino expected fact: the sun is a star (`bituin`). A nonempty token stream only proves functionality, not correctness. For classroom suitability assess bilingual quality and source grounding under a wider predefined test suite; measure thermal, battery, repetition, latency, peak RAM and cancellation across real target devices. No performance claim from emulator or CPU microbenchmark. Clean up **only the staged lab copies** once reviewed. Preserve the separately obtained model only at the operator's discretion.

## Acceptance status

Local host digest/refusal tests and syntax-only check against exact upstream header PASS. Exact source b5170312373b6f8b4364e2e37fe561c598a864ba hosted run 46650808642 SUCCESS: both native ABIs and real offline API35 x86_64 CPU backend initialization; missing candidate and arbitrary fixture refused before model load. All three downloaded artifacts verified independently. See [full checkpoint](../../docs/evidence/android-inference-lab-2026-12-01.md). Real inference, physical performance, model quality, license redistribution clearance, production signing, accessibility and classroom acceptance remain unverified. Even a passing lab does not enable inference in TeachMate. Any future app integration must maintain private proposal preview/apply, strict schema validation and explicit teacher review, preserve the offline manual fallback, and use an independently accepted device profile and resource budget.


## Subsequent real-model proof

The isolated explicit hosted trial (source 940047cc7be944828dab513ee3561e36fd5a2a97, run 46659285557) has now verified two actual synthetic source-grounded English/Filipino responses, cancellation/recovery and temporary model cleanup on x86_64 emulator only. Separate guarded physical ARM64 harness contracts pass (12 tests, run 46660381991). See [full evidence](../../docs/evidence/android-real-model-trial-2026-12-01.md) and [physical protocol](../android-inference-trial/README.md). Physical device and teaching acceptance remain NOT RUN. No APK integration or routine download.
