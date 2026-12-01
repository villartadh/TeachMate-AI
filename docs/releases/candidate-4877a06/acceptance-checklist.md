# Acceptance checklist — alpha.11 / 4877a06

Hosted engineering (run 46401644349): **PASS**, including Linux and Windows
relocation, archive integrity and smoke; Linux real Redis, Chromium workflow,
and same-candidate fresh-folder, rollback and JSON-restore rehearsal.

Record date, operator, device/runtime, exact commit, observed result and safe
evidence for each remaining gate. Do not mark PASS without actually executing
the gate. Use synthetic records only; never include keys, learner identifiers
or private backups in shared evidence.

| Gate | Status | Acceptance condition |
|---|---|---|
| Physical Windows operator | NOT RUN | Intended PC: verify inner ZIP, fresh extract, offline verification, start, use local workflows, export and stop; preserve previous folder. |
| Native Microsoft Word | NOT RUN | Open actual lesson, quiz, worksheet and reviewer DOCX on intended Word version; check layout, student/teacher separation and print preview. |
| Cross-version migration | NOT RUN | With actual distinct verified old/new versions, same URL and browser profile, verify existing records and backup/restore without data loss; rehearse fallback. Same-candidate relocation is not migration. |
| Live authorized provider | NOT RUN | Only after explicit approval of credentials and budget, test generation and error handling under bounded spending; redact credentials and sensitive content. |
| Public deployment | NOT RUN | Explicit approval; authenticated gateway, TLS, Redis availability/durability, monitoring, billing controls and operational security proved. |
| Promotion | NOT AUTHORIZED | Reconcile required acceptance evidence and obtain approval before changing protected main or releasing publicly. |

A failure blocks the applicable acceptance; preserve the earlier verified folder
and private backup. Do not disable verification or clear the browser profile to
solve a failure. No real-provider or deployment action is required to continue
isolated development and engineering verification.
