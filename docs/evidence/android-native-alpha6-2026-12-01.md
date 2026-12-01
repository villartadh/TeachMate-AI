# Android Alpha.6 verified engineering checkpoint — 2026-12-01

**PASS: native review-gated Word export, exact-source SDK-only build and offline Android emulator.** Not a production release.

## Provenance and artifacts
- Source commit `fc27b0229a0b758a4c49b12d97803952971993da`, tree `26645df5f742fe7b2f9ab0c46935afa0c461c06c`, branch `dev/android-offline`.
- [GitHub Actions run 46565985266](https://github.com/villartadh/TeachMate-AI/actions/runs/46565985266), first attempt succeeded 2026-12-01 03:09:13 UTC (11:09 Manila). Build job 142364920908, emulator job 142365130705.
- Version 0.1.0-alpha.6, code 6, min API 26, target API 35, SDK-only ephemeral debug signing (v2/v3 verified), zero permissions.
- [APK artifact 15448111133](https://github.com/villartadh/TeachMate-AI/actions/runs/46565985266/artifacts/15448111133), ZIP 49,500 bytes, SHA256 `42cac3640b072c75579e16de740ad6297dbaca4ba11d9debf52f6826e40e89e9`; APK 53,675 bytes, SHA256 `e2d5f318fd1b428756cb9ec4e4ca77d6cb4b2136661cdd0dd2ba9259fb937fb2`. Expiry Dec 15 03:06:14 UTC.
- [Emulator evidence artifact 15448301233](https://github.com/villartadh/TeachMate-AI/actions/runs/46565985266/artifacts/15448301233), ZIP 193,110 bytes, SHA256 `54ec28b082697bc874649922f529f121c32af5ef2a7fea347139420522433523`; 25 entries: 5 logs/screenshot and 20 actual data files. Expiry Dec 15 03:09:10 UTC. Instrumentation package artifact 15447504891 expires Dec 8.
- Independently downloaded, checked archive CRC, APK hash and exact provenance. Emulator Wi-Fi and mobile data disabled; initial and restart instrumentation success (-1), no unrelated ANRs.

## Acceptance
- 319 Java checks incl. 81 new DOCX assertions; existing desktop interoperability checks pass.
- Six actual system-picker Word files validated by independent Python ZIP/XML checker. Review before export, exact frozen reviewed snapshot, cancel preserves review and data, edits/reopen relock, student packages exclude private answer keys; teacher answers start separate pages. English/Filipino. No macros, external links, embedded private JSON, or identity metadata.
- All 14 earlier private/text/backup data files byte-identical to Alpha.5. v3 backup 2,012 bytes SHA256 `f9c44a7a452ce9747b3e26acb82a5af554a74b4c89a96f366c94911975884cdc`; actual private files after restart byte-identical. Canonical v1/v2 unchanged.
- Downloaded actual six Word documents rendered using LibreOffice; visually inspected all eight pages: one each student quiz, student worksheet, reviewer and rubric, two each teacher quiz and teacher worksheet. Correct content and layouts, key separation, fixed-width rubric tables, no observed clipping. Independently rendered eight local fixture pages (incl. special characters); stress-tested 50-question large draft under 128 MiB Java heap and rendered six pages of 8-criterion long-descriptor rubric, all text within page margins. Long descriptor rows may continue onto following pages with repeated headers.
- Letter portrait, 1-inch margins, Arial. XML-illegal controls produce Word-specific refusal, not silent mutation. No additional Android permissions, internet, model provider or runtime dependency.

### Actual DOCX SHA256
| Export | SHA256 |
|---|---|
| Reviewer | 37ffc1675f2964e546595431b157c95c17146b3b1a89ed5e2fd6db09344be983 |
| Rubric | 31cf7fe2d311ad1eedb8a024dda06cc10bb30314bc881ce4c1992ad0146cae2c |
| Student quiz | cf02ce73f310feccaed328f2e2050ad8bd4c114f119a451c7156ad36d8620266 |
| Student worksheet | 2f575592c8d97b66fb1dfceb1ac707789bcf063c47853af39cc2901a3a46dcfc |
| Teacher quiz | 452e8f06b13cc00084c26d408cdb81726f29aa8082084f0d84921d12af2b3751 |
| Teacher worksheet | 4739186f6d96a18680e1c2a0e605f6fe419c9125babe2004949b2eb1a26f1117 |

## Remaining gates
Physical-device acceptance, rotation/accessibility review, native Microsoft Word on Windows/Android (LibreOffice rendering is not Microsoft Word acceptance), Gradle lint, classroom acceptance and production signing remain outstanding. Existing debug installs may have a different ephemeral signing key; preserve private drafts and never uninstall without operator consent. Alpha.7 next: native lesson planner, with validated interchange, review and offline export. No main merge, desktop runtime change, deployment or paid-provider call.
