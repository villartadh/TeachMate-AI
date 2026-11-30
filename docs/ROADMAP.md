# TeachMate AI roadmap

- Foundation: Lesson Planner with ILAW/DLL generation and editor; locked builds and automated browser acceptance PASS on 4877a06.
- LDC: automatic gate, preflight, support ZIP and static monitor implemented; combined regression PASS. Operational telemetry remains separate.
- Lesson Library: local browser persistence, validation, search/filter, editor reopen/update, JSON backup/import, duplicate/conflict safety and same-candidate recovery tested. Alpha.12 read-only import preview and distinct-version compatibility/rollback gate implemented; hosted verification pending. Schema 1 intentionally retained.
- Exports: editable lesson DOCX and printable HTML (browser print/save as PDF); assessment, worksheet and reviewer DOCX. Independent package contracts PASS. Native Microsoft Word layout not run.
- Teacher toolkit: quiz, worksheet and reviewer generation, review gates and exports implemented. Rubric generation is not implemented.
- Portable release: Linux and Windows x64 hosted package verification and relocated HTTP PASS; Linux real Chromium workflow and recovery PASS. Operator manual/report and version-pinned source/handoff delivery with SHA-256 verification. Physical Windows operator acceptance remains open.
- Network security: local-first default, opt-in signed gateway and atomic shared Redis admission tested with isolated Redis and mock generation. Live gateway login, TLS, Redis operational resilience, monitoring, spending controls, live provider and deployment approval remain gated.
- Protected main remains unchanged; no paid calls, public deployment or promotion without authorization.
