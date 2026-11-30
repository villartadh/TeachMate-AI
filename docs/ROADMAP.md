# TeachMate AI roadmap

- Foundation: Lesson Planner with ILAW/DLL generation and editor; locked builds and automated browser acceptance PASS on 4877a06.
- LDC: automatic gate, preflight, support ZIP and static monitor implemented; combined regression PASS. Operational telemetry remains separate.
- Lesson Library: local browser persistence, validation, search/filter, editor reopen/update, JSON backup/import, duplicate/conflict safety and same-candidate recovery tested. Alpha.12 read-only import preview and distinct-version compatibility/rollback PASS (898e2f3, run 46417660589). Schema 1 intentionally retained.
- Exports: editable lesson DOCX and printable HTML (browser print/save as PDF); assessment, worksheet and reviewer DOCX. Independent package contracts PASS. Native Microsoft Word layout not run.
- Teacher toolkit: quiz, worksheet and reviewer generation, review gates and exports implemented. Alpha.13 candidate adds AI and blank rubric creation, editable four-level criteria, equal-weight scoring, review and Word export; exact-source hosted engineering PASS (741cb69, run 46426438369).
- Portable release: Linux and Windows x64 hosted package verification and relocated HTTP PASS; Linux real Chromium workflow and recovery PASS. Version-matched alpha.12 operator manual/report and pinned source/handoff archives, independent handoff CI with prior run provenance checks. Alpha.13 runtime Linux and Windows package artifacts independently verified; version-matched handoff is next. Physical Windows operator acceptance remains open.
- Network security: local-first default, opt-in signed gateway and atomic shared Redis admission tested with isolated Redis and mock generation. Live gateway login, TLS, Redis operational resilience, monitoring, spending controls, live provider and deployment approval remain gated.
- Protected main remains unchanged; no paid calls, public deployment or promotion without authorization.
