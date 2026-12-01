# Acceptance checklist — alpha.12 / 898e2f3

Hosted engineering (run 46417660589): **PASS**, including Linux and Windows
relocation, archive integrity and smoke; Linux real Redis, Chromium workflow,
same-candidate recovery and distinct alpha.11 → alpha.12 upgrade/rollback,
preview/cancel, unsupported schema refusal and restores in both versions.

Record date, operator, device/runtime, exact commit, observed result and safe
evidence for each remaining gate. Do not mark PASS without actually executing
the gate. Use synthetic records only; never include keys, learner identifiers
or private backups in shared evidence.

| Gate | Status | Acceptance condition |
|---|---|---|
| Physical Windows operator | NOT RUN | Intended PC: verify inner ZIP, fresh extract, offline verification, start, use local workflows, export and stop; preserve previous folder. |
| Native Microsoft Word | NOT RUN | Open actual lesson, quiz, worksheet and reviewer DOCX on intended Word version; check layout, student/teacher separation and print preview. |
| Cross-version compatibility | PASS (hosted) | Exact alpha.11 4877a06 and alpha.12 898e2f3 with a real shared persistent profile; reverse backup restore and fallback verified. Schema 1 retained. Physical-device data acceptance remains separate. |
| Live authorized provider | NOT RUN | Only after explicit approval of credentials and budget, test generation and error handling under bounded spending; redact credentials and sensitive content. |
| Public deployment | NOT RUN | Explicit approval; authenticated gateway, TLS, Redis availability/durability, monitoring, billing controls and operational security proved. |
| Promotion | NOT AUTHORIZED | Reconcile required acceptance evidence and obtain approval before changing protected main or releasing publicly. |

A failure blocks the applicable acceptance; preserve the earlier verified folder
and private backup. Do not disable verification or clear the browser profile to
solve a failure. No real-provider or deployment action is required to continue
isolated development and engineering verification.
