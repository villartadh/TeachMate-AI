# Local deployment boundary and LDC coverage

Protected alpha.11: main at 8d07ba3703d4ef7dcb942f57d36e2cb189dec51d. Previous development head a1ff75210f4bbacb70e468806dcf1a0ca5dd6f46 passed hosted engineering run 46384288693 (locked install, audit, regressions, independent DOCX, typecheck, lint, build, production HTTP and browser acceptance). Local registry recovery also verified on this cycle.

This candidate validates loopback request authorities, rejects public and forwarded hostnames, and compares browser Origin with validated Host to avoid Next's internal localhost normalization rejecting genuine 127.0.0.1 requests. All four generation routes share the guard. The LDC now discovers every application/LDC CommonJS regression suite; monitor/evidence step names are unchanged. No paid calls or public deployment. Network generation remains fail-closed; real authenticated network deployment and distributed quotas require a separate verified boundary. Main unmodified. Candidate hosted CI pending.

First candidate run 46387939719 passed every substantive check including browser and production HTTP; lint failed on the new test's reserved variable name. Correction renamed it and passed local lint; awaiting corrected exact-source hosted gate.
