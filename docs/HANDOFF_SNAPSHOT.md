# TeachMate AI — Development handoff

## Current continuation checkpoint (USDM v1.2)

Updated 2026-11-30 by the development assistant after alpha.16 exact-source hosted engineering and standalone handoff verification.

- **Repository:** `villartadh/TeachMate-AI`; public visibility and GitHub read/write confirmed. Do not include private/student data or credentials.
- **Protected source baseline:** v0.1.0-alpha.11, `main` at `8d07ba3703d4ef7dcb942f57d36e2cb189dec51d`, unchanged; protected by project policy (GitHub branch metadata reports protected:false). Engineering acceptance does not imply release or human acceptance.
- **Development ref:** `dev/dependency-recovery`, pinned runtime `96585322f8cf6f3b9b77ebd7e4bbb57a51ed20c8`, tree `0b0dd6383ac5d1ae0a055286ab9f1efc5a3f3b05`. Handoff commit `c06c0bc5a32285f88de3c7c425ef627bc651a201` is distinct from runtime source.
- **Last fully verified runtime:** v0.1.0-alpha.16, [engineering run 46444362175](https://github.com/villartadh/TeachMate-AI/actions/runs/46444362175), Linux 141937647159 and Windows 141939195849 PASS. 134 Node regressions, 4 real Redis integrations, 14 runtime Python contracts, 10 local handoff contracts, reported production audit 0 vulnerabilities, actual Chromium diagnostic refresh and final stop, cross-version rollback and existing offline authoring PASS. Linux artifact 15389559328 and Windows 15390193876 independently downloaded and verified (all 1457/1687 inventoried files and outer/inner digests); retain until 2026-12-14. See [alpha.16 evidence](evidence/alpha16-hosted-2026-11-30.md).
- **Current capability:** key-free loaded-page offline ILAW/DLL, quiz, worksheet, reviewer, rubric, library and exports; schema-1 backup/rollback; LDC incremental provisional diagnostic progress and final support archive outcome. No new network listener.
- **Release handoff:** Alpha.15 [standalone run 46443232818](https://github.com/villartadh/TeachMate-AI/actions/runs/46443232818) PASS; source 15389518025 and handoff 15389847419 independently matched outer/inner checksums, inventories and local bytes. Alpha.16 [version-matched handoff](releases/candidate-9658532/README.md) [standalone run 46446018542](https://github.com/villartadh/TeachMate-AI/actions/runs/46446018542) PASS, job 141943533920. Source 15392410462 and handoff 15392470371 independently downloaded and verified against exact local archives and contents. See [handoff evidence](evidence/alpha16-handoff-local-2026-11-30.md).
- **Continuation automation:** hourly schedule (minute 17) unchanged. Repo/CI evidence supersedes automated summaries. Do not repeat verified implementation or runtime packaging.
- **Next executable task:** Continue teacher-facing usability work after the source-only offline operator observation recorder gate; independently verify visual checklist file opening when available. Its isolated local Node 22 tests passed 5/5; no full local gate was run because the shell cannot reach GitHub or install project dependencies. Runtime version remains alpha.16 and previously verified artifacts remain authoritative. See [operator checklist](OPERATOR_OBSERVATIONS.md) and [development queue](DEVELOPMENT_QUEUE.md). Do not infer manual acceptance. Hosted engineering run 46513840056 for exact source 69fb27dd3b0ceff4b7a311c90734f42c61866871 completed SUCCESS; Linux job 142183988703 and Windows job 142185636793 all steps success, including browser, rollback and packaging. New runtime artifacts 15424560938 (Linux) and 15423664271 (Windows) published, not independently downloaded or validated in this continuation. Prior verified runtime and handoff remain authoritative. The visual checklist is docs-only, separately locally tested, and was not part of this run. A separate offline visual checklist and reproducible Chromium test are in docs/operator/; see OPERATOR_OBSERVATIONS.md for test boundaries.
- **New development candidate (2026-12-01):** Alpha.17 candidate: teacher workspace redesign with six balanced cards, manual/AI guidance, accurate save/export boundaries, larger touch targets and dashboard navigation on Lesson Planner and Lesson Library. Existing lesson unsaved-change guard retained on dashboard navigation. No new provider calls, storage schema changes or dependencies. Isolated TSX transpilation and stubbed component structural checks PASS (six cards, seven links, six routes); full production and new Chromium regression checks pending exact-source CI. Local Next.js dependency docs and full runtime unavailable because network access is blocked; changes use existing Link/JSX conventions. Do not claim physical usability or promote. Preserve alpha.16.
- **Alpha.17 correction:** Alpha.17 initial run 46515568200 on e626d9d failed lint only: two dashboard anchors violate @next/next/no-html-link-for-pages. Typecheck, regressions, production build, relocated browser (new dashboard workflow and unsaved navigation guard) and same-candidate recovery passed. Cross-version and Windows skipped. Correct both dashboard links using existing next/link convention with prefetch disabled; retain onClick preventDefault guard. Exact corrected CI pending; do not promote or claim corrected acceptance before completion.
- **Latest hosted engineering PASS:** Alpha.17 corrected exact runtime 23c710ade7607e0e5647e2de8369950124afcc51, run 46517016222 SUCCESS: Linux 142195243659 and Windows 142196660716 all steps passed. 139 Node tests, four Redis and 14 runtime Python tests, zero reported production audit vulnerabilities; new workspace browser acceptance, cross-version rollback and Windows packaging PASS. Hosted artifacts 15426252248 Linux and 15425793150 Windows are published; not independently downloaded or verified. Alpha.16 pinned handoff remains last independently verified release handoff. Do not promote.
- **New runtime candidate:** Alpha.18 candidate: common manual-first authoring action component for quiz, worksheet, reviewer and rubric, clear cost guidance, 44px minimum touch controls, shared class-detail form refinements and conservative confirmation before dashboard navigation with a draft or in-progress request. Existing export/review/validation and storage contracts unchanged; browser back, tab close and draft replacement are not covered by this guard. New browser acceptance verifies mobile layout, authoring descriptions, dismissal preserving draft and confirmed navigation on each tool. Local full dependency gate NOT RUN (no installed project dependencies); exact-source hosted engineering pending. Next reconcile CI, resolve failures and select verified runtime for complete version-matched release handoff before promotion.
- **Alpha.18 hosted verification:** Alpha.18 exact runtime 07b1cde7f2a46e3fcdecec04f33c55d60a44c043, engineering run 46518377933 SUCCESS; Linux 142200090370 and Windows 142201378658 all steps passed, including toolkit browser/draft navigation guards and cross-version rollback. Published Linux artifact 15426775074 and Windows 15425879099; independent download/inventory verification NOT RUN.
- **Alpha.19 development candidate:** Alpha.19 candidate: explicit replacement confirmation across quiz, worksheet, reviewer and rubric blank/AI actions; cancellation avoids mutation and requests, failed generation retains existing draft and review state, successful replacement resets review. Regression additions cover actual browser cancellation, mock failed generation, retained reviewed quiz export and confirmed replacement. No new storage or provider dependencies. Local full gate NOT RUN; hosted exact-source CI pending. Browser back, reload, close and draft auto-persistence remain separate; next reconcile CI and prepare complete version-matched handoff for the selected verified candidate.
- **Alpha.19 hosted verification:** Alpha.19 exact runtime 65267aa4a60e12d141ce8f5231804c6447cbbde8 run 46522702056 SUCCESS; Linux 142215436974 and Windows 142217133090 all steps passed. 139 Node, four real Redis, 14 runtime Python tests, zero reported production audit vulnerabilities; failed-generation recovery, review and replacement guards, cross-version rollback PASS. Hosted artifact IDs 15427838597 Linux and 15428033300 Windows; independent download/inventory verification NOT RUN.
- **Alpha.20 development candidate:** Alpha.20 candidate: shared conditional browser beforeunload listener for all five authoring tools, removal when lesson saved or route unmounted, planner navigation guards include in-flight generation, existing planner library link migrated to Next Link to avoid double navigation prompts. Automated browser regressions check clean/dirty listener state, actual native reload dialog cancellation in Chromium, retained draft and cleanup on dashboard or library save. Existing synthetic navigation explicitly accepts beforeunload. Best-effort browser warning only, not autosave; browser may suppress warnings, especially mobile process termination; same-document browser back and initial form fields before draft creation not covered. No new storage, dependencies, provider calls or privacy exposure. Local full gate NOT RUN. Hosted exact-source CI pending; reconcile failures, then prioritize selected verified runtime independent archive verification and version-matched handoff rather than successive cosmetic changes.
- **Latest verified runtime and next handoff:** Alpha.20 exact runtime 095cec76ee84986935ce974fff861de19e0cc682 run 46524887095 engineering SUCCESS (Linux 142223152855, Windows 142224647223), 139 Node, 4 Redis, 14 runtime Python, reported production audit 0 vulnerabilities. Actual Chromium reload cancellation and cleanup PASS. Independently downloaded Linux 15429915677 and Windows 15429706023: outer and inner hashes, all 1458/1688 files, version/source and exact inventory PASS. Local version-matched editable manual and IMRAD report plus PDFs rendered and visually checked; binary publication blocked by local DNS and lack of file-reference upload route. See docs/evidence/alpha20-hosted-2026-12-01.md and staged descriptor docs/evidence/alpha20-candidate.json. Last complete standalone handoff alpha.16 remains pinned. Next finish alpha.20 handoff via authorized binary-capable route or tested reproducible document-generation workflow; preserve verified packages, avoid runtime rebuild. Do not claim manual acceptance.
- **Alpha.20 handoff publication route:** Alpha.20 handoff publication route: stage reviewed version-controlled document text, descriptor and renderer in docs/releases/candidate-095cec7/. Local python-docx/LibreOffice rendering passed (manual three pages, report two; identity and text validation, five-page visual overview). Dedicated release-handoff workflow generates Word/PDF into a new temporary directory after provenance verification, then builds and verifies both archives twice using the exact same rendered inputs. No binary upload or runtime rebuild required. Generated document bytes need not match previous local renders or other rendering environments. HANDOFF_PENDING selects alpha.20; historical HANDOFF_CANDIDATE stays alpha.16 until hosted gate and independent archives are reconciled. Local full Git package build NOT RUN (no checkout/network); hosted handoff pending. After successful run independently inspect source and handoff artifacts; then continue draft recovery/Android engineering. Do not infer manual acceptance.
- **Latest completed handoff:** Alpha.20 standalone handoff run 46532080352 / job 142248338240 SUCCESS, 10/10 steps, 10 handoff/provenance tests, generated manual 3 pages and report 2 pages, exact runtime provenance PASS. Independently downloaded source artifact 15432636808 and handoff artifact 15432407313; outer/inner SHA-256, CRC, manifest exact inventory and file hashes PASS (276 source files, 19 excluded historical support ZIPs, 8 handoff files); source blob IDs/modes verified against the manifest; remote tree counts also match. Source inner SHA-256 40fc6a8baad9508d2b5dc76888e791fa01ac6aa2f75fa42a38552bf02113f7f6; handoff inner 78d7237cbc13287eb937f796e32e263df33eadd4c16efd356fb521d016dc24a6. Outer hashes 2d7f9c3753c2b1ae822fe7afc63ff5b821d0d4c3f524a6af546d38e40e45dc36 and 3b5552b23d27a32f684e10b468d465e2fb0f8654e0f58638ea3533b3fb3eaa4d respectively. Both archives expire 2026-12-14. Promote only the handoff selector, not runtime/main; remove pending selector; skip redundant CI on this documentation-only reconciliation. Next implement privacy-preserving draft recovery. No physical/native Word/classroom acceptance claimed.
- **Separate pending acceptance:** human classroom/curriculum suitability, native Microsoft Word layout and physical Windows operator checks; live provider, gateway authentication, TLS, Redis operations/durability, billing controls and deployment approval. No promotion, paid provider calls, public deployment or main changes.

## Historical engineering and recovery record

### Portable local-first candidate

Protected alpha.11 remains main at 8d07ba3703d4ef7dcb942f57d36e2cb189dec51d. The previous security/LDC candidate d51c9984f33de6186920e9cd394a6317be5c7d7b completed all hosted checks successfully (46388207171). No promotion or paid calls.

Next.js standalone runtime packaging, OS/architecture-specific ZIPs, loopback-only launchers, archive and per-file SHA-256 verification, rollover instructions, and fresh-folder HTTP/assets/process lifecycle verification are implemented. Local Node 24 supplemental verification passed 96 Node and 12 Python tests, targeted/full LDC gates, Linux build/ZIP/extraction and relocated smoke. Exact-source Node 22 Linux/browser and Windows package hosted jobs are pending. Candidate artifacts are preserved only after their platform acceptance; Node 22 LTS is a prerequisite. No native installer or physical Windows/Word/live provider acceptance is claimed.

First portable candidate f67f2408f4e9832eb28ff0cd2095a8474dba5b89, run 46393724172: Linux hosted package/browser PASS and artifact 15363968329 retained. Windows install PASS, archive contracts FAIL on Python 3.12 Windows ZIP in-memory slash mismatch; no Windows artifact. Corrective writer explicitly constructs canonical POSIX archive names and reopens the ZIP prior to digesting data. Local archive contract and relocated smoke PASS after correction; exact corrected hosted run pending.

Corrected run 46394351850 (90d6809025cd48191c842721792d1863ff2005b1): Linux engineering/browser/upload PASS (artifact 15365608665). Windows archive and launcher contracts PASS, Windows production build PASS, exact-source ZIP/extraction PASS (1649 files); real relocated HTTP and 11 static assets PASS. Smoke failed after server termination when cp1252 stdout could not encode Next's Unicode startup glyph, before the listener-closure assertion. No Windows artifact upload. Correction renders diagnostic output as escaped ASCII and uses bounded TCP listener-closure verification. Local smoke with PYTHONIOENCODING=cp1252 PASS; hosted retry pending.

## Verified portable milestone and network admission continuation

Exact corrected portable candidate 228f502641dbf2dd6f332ee4724a6251d72af9ec (tree cb3056750e1cda573c50f24ad9e310acdbdd4b4e), hosted run 46394968434: Linux engineering/browser/relocated package PASS, artifact 15364954328; Windows package/relocated launch and clean shutdown PASS, artifact 15365514778. Protected main remains unchanged, no promotion.

Next candidate implements an opt-in, signed authenticated-gateway contract and atomic Redis-backed replay, per-user/global request-window and concurrency admission on all four AI generation routes. The local-first default and loopback binding remain unchanged. Network mode without complete valid admission configuration fails closed; gateway login/authentication, real deployment, billing controls, Redis operational durability/failover and external acceptance remain gated. No real AI provider calls. See deployment security contract and current evidence. Exact-source hosted Redis and package acceptance required before claiming engineering verification.

## Network admission exact-source gate
Candidate ad0f52c0b860da1403dcef5655b39d3b8aed4cdc (tree 111863ed42fe1fef1d93485b483096ee993119e8), hosted run 46397956694: Linux engineering PASS (105 Node + 4 isolated real Redis tests; 12 Python; production audit 0 vulnerabilities, build, relocated local/network HTTP, browser and upload); Windows build, relocated package HTTP/assets/shutdown and upload PASS. Linux artifact 15369091440; Windows artifact 15368267411. No deployment or promotion. Main remains protected.

Current continuation: operator offline and startup integrity verification plus isolated browser profile-preservation/recovery rehearsal. Candidate uses existing immutable ZIP checksum and manifest; verifies extracted inventoried files without reading private settings and refuses startup on corruption. Relocation, rollback and restore tests use synthetic records and separately extracted copies of the same candidate; cross-version migration and manual physical/native Word/live provider acceptance are not claimed. Exact-source hosted acceptance pending.

## Verified operator recovery and pinned candidate handoff

Exact source 4877a060982cca3d46ba0193c757ee91d57dacf1 (tree f51232c653c9dbbccf26afde2784e83a51668a76), run 46401644349: Linux engineering PASS (110 Node, 13 Python, 4 real isolated Redis tests, reported production audit 0 vulnerabilities, build, signed mock package network, Chromium browser acceptance and same-candidate recovery); Windows portable integrity, HTTP/assets and shutdown PASS. Linux artifact 15370560723 (1425 verified files), Windows artifact 15371415358 (1655 verified files). See [candidate handoff](releases/candidate-4877a06/README.md) for exact artifact digests, editable and visually verified PDF operator manual/IMRAD report, and separate source/handoff archives. The documentation and packaging workflow commit is distinct from the pinned verified runtime candidate. No main change, paid calls or public deployment.

The pinned-source packager verifies Git identity and blobs, excludes nine historical support ZIPs, creates separately checksummed source and document handoff ZIPs, and refuses unsafe paths, missing files, tampering and existing output folders. Local deterministic packaging and five contract tests PASS; new handoff workflow upload gate pending exact hosted verification.

## Handoff exact-source reconciliation and next candidate

Handoff/workflow commit bbab26f5d4b29d59b50721e18a13e4efba2ca5fa
(tree e968041d4c4bcd21514a15cdaf51a12df327fac6), run 46415648091:
Linux job 141837523824 PASS, Windows job 141838358911 PASS,
release-handoff job 141839092115 PASS. Pinned 4877a06 source artifact
15376816069 and handoff artifact 15377020891 were independently downloaded;
outer artifact digests, inner ZIP checksums and every manifest file hash
matched. Inner ZIP hashes matched both local and hosted builds:
source 0784611a7085a907b01956c7196af37e56049e017656a52886813268cfa9c4d5,
handoff 6609d7c50b220b645f84c13480706960e8876ef1bb3408c7137acf69d450e436.
Runtime artifacts of the pinned 4877a06 candidate remain separate.

Alpha.12 candidate adds read-only backup preview and explicit rejection of a
newer backup schema. It deliberately retains the alpha.11 localStorage key and
schema-1 backup wire format. The new CI gate rebuilds the exact previously
verified alpha.11 commit in a detached worktree and tests it against the
distinct clean alpha.12 runtime with a real persistent Chromium profile,
cancellation, future-schema refusal, rollback, bidirectional backup restore
and re-upgrade. This is software-version compatibility, not a schema rewrite.
Hosted results pending; protected main and manual acceptance gates unchanged.

## Verified alpha.12 handoff

Exact candidate 898e2f3668b9077afd484eeca37145e59fd5819e (tree
af720d18d3dbbff8dd9b789d752597f37e1a018a), run 46417660589: Linux
141844372052 and Windows 141845655485 PASS; the historical alpha.11
handoff regression also passed. Runtime artifacts 15376933251 (Linux
1426 inventoried files) and 15376538810 (Windows 1656 inventoried files).
The first harness-only failure on 29ae492 was corrected by scoping the
application alert; exact corrected hosted Chromium proved distinct-version
compatibility, rollback and bidirectional restore using 4877a06 and
898e2f3, schema 1. Protected main unchanged.

The [alpha.12 candidate handoff](releases/candidate-898e2f3/README.md)
contains dated editable manual and IMRAD report (three visibly checked
Letter pages each), matching PDFs, candidate identity and acceptance
matrix. Source ZIP is pinned to the exact runtime commit, not subsequent
documentation. The new independent handoff workflow verifies the prior
exact successful GitHub run, jobs, cross-version step and both available
runtime artifact digests before producing reproducible separate ZIPs.
Documentation-only development pushes no longer invoke runtime builds;
runtime/workflow changes and pull requests retain the engineering gate.
Hosted handoff publication pending. The prior alpha.11 records remain intact.

Standalone handoff publication completed: workflow commit bc9b1e1, run
46422922083, job 141862426222 all steps PASS. Source artifact 15379717872,
handoff artifact 15379722784. Downloaded outer checksums, inner sidecars,
all inventory hashes and byte-for-byte equality with independently built
local ZIPs PASS. Candidate identity remains 898e2f3. See
[evidence](evidence/alpha12-handoff-local-2026-11-30.md).

One-time engineering workflow modification revalidation on bc9b1e1
(run 46422921858): Linux 141862425833 PASS, Windows 141863474129 PASS.
Alpha.13 now implements the planned rubric creator, with bounded inputs,
reviewed editable criteria/levels, key-free blank creation and structurally
validated Word scoring-sheet export. Hosted engineering PASS on
741cb69bd000e228465e02aaee6412ea63c11b00, run 46426438369; Linux
141874504079 and Windows 141875595903 both success. Independently
downloaded artifacts 15381237420 (1456 files) and 15381836883 (1686 files)
match published outer digests, inner ZIP hashes and all inventory hashes.
Real Chromium rubric and alpha.11 -> alpha.13 recovery passed. See
[exact-source evidence](evidence/alpha13-hosted-2026-11-30.md). The [alpha.13 handoff](releases/candidate-741cb69/README.md) now has
editable manual and report, matching visually checked PDFs, candidate
identity and acceptance matrix; local source and handoff archive contracts
PASS. Standalone hosted publication PASS (run 46428568851, job 141881870604); source artifact 15382976914, handoff artifact 15382922120, independently downloaded and matched published outer/inner SHA-256, inventory and local bytes. See [handoff evidence](evidence/alpha13-handoff-local-2026-11-30.md). Alpha.14 implements blank quiz, worksheet and reviewer authoring without a provider; exact-source hosted engineering PASS on 91457ed76360d99aa33bb8f8bb2eeae6376fada9 (run 46431555566). Linux 141892386227 and Windows 141893914190 both passed. Actual browser-offline manual authoring, validation, review, localized exports, answer-key isolation, no generation or storage writes, mobile draft, distinct-version alpha.11 to alpha.14 recovery PASS; both runtime artifacts 15383119905 (1457 files), 15385850351 (1687 files) downloaded and verified. See [alpha.14 hosted evidence](evidence/alpha14-hosted-2026-11-30.md). Version-matched alpha.14 [handoff](releases/candidate-91457ed/README.md) documents and reproducible pinned archives locally verified; [handoff evidence](evidence/alpha14-handoff-local-2026-11-30.md). Standalone hosted publication PASS (run 46434004551, job 141900998497); source 15386142144 and handoff 15386496988 independently verified against outer and inner checksums, inventory and exact local bytes. Next milestone: key-free blank ILAW/DLL Lesson Planner with safe existing library save/open/update and exports, unchanged schema 1. Manual/operational gates remain separate.

Alpha.15 manual Lesson Planner implemented: blank ILAW/DLL with teacher-owned sections, objective/material list editing, validation before saving edits, direct DOCX/HTML downloads, preservation of saved ID and schema 1, and confirmation before replacing unsaved edits. Local combined Node 129/129, Python 24/24, targeted/full LDC and build PASS; see [local evidence](evidence/alpha15-local-2026-11-30.md). Hosted engineering pending.

Alpha.15 exact-source engineering PASS first attempt: c522e501f832ab7f0aaeb2515861b24294ab48c2, run 46437010413, Linux 141911578979 and Windows 141913166347. Actual offline manual ILAW/DLL, required sections, list edit, direct DOCX/HTML, stable library identity and alpha.11 to alpha.15 rollback/recovery PASS. Both runtime artifacts 15387348458 (1457 files) and 15387961234 (1687 files) independently downloaded, hashes and inventory verified. See [hosted evidence](evidence/alpha15-hosted-2026-11-30.md). Next: version-matched alpha.15 handoff.

Alpha.15 standalone handoff PASS: exact handoff commit c17487c, run 46443232818, job 141933610237. Both published artifacts (source 15389518025; handoff 15389847419) independently downloaded and verified against local bytes and inventories. No runtime change, main change or promotion.

Alpha.16 local incremental LDC progress candidate: see [local evidence](evidence/alpha16-local-2026-11-30.md); exact-source hosted engineering and browser acceptance pending.
