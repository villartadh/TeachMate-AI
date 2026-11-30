# Network-generation admission engineering — 2026-11-30

Baseline: exact portable candidate 228f502641dbf2dd6f332ee4724a6251d72af9ec, hosted workflow 46394968434 PASS on Linux and Windows. Protected main unchanged at 8d07ba3703d4ef7dcb942f57d36e2cb189dec51d.

Scope: explicit opt-in signed gateway identity, origin/audience/method/path/body binding, 30-second lifetime, replay rejection, Redis atomic shared user/global request windows and active leases, output-token cap, fail-closed storage and config. All four production generation routes share one boundary; local provider settings unchanged. Only mock provider or missing key. New exact production dependency `@redis/client@6.4.0` and lock entries.

Supplemental local Node v24.22.3 evidence on working tree:
- `node --test tests/*.test.cjs ldc/*.test.cjs`: PASS 105/105 (9 new security/admission tests, including all four production routes with mock provider).
- `python3 -m unittest discover -s tests -p '*_test.py'`: PASS 12/12.
- `node ldc/gate.cjs targeted`: PASS, session 4003694c-f148-4694-903a-1b811441cb00, support ZIP PASS.
- `node ldc/gate.cjs full`: PASS API/LDC, typecheck, lint, production build; session c3395e3b-369c-4d14-b6e1-1d7a091803a2, support ZIP PASS.
- `scripts/package_release.py` create/extract and `tests/package_smoke.py`: PASS 1414 verified files in relocated Linux archive, HTTP routes/guards, 11 static assets, clean shutdown. Dirty-tree supplemental archive only, not promotion/distribution.
- Actual relocated standalone network HTTP with signed test identity but intentionally unreachable Redis: 401 unauthenticated, 403 wrong origin, 503 for valid signed request/store outage; PASS and no provider calls.
- Real Redis integration and authenticated HTTP with a reachable Redis store: NOT RUN locally (no Redis server or container runtime). CI Linux isolated Redis 7.4 service runs the real atomic concurrency, replay, recovery, shared allowance and outage checks; exact-source relocated HTTP acceptance covers all four routes with no provider key. Existing Linux browser and Windows packaging/HTTP gates remain required. Production dependency audit and Node 22 exact-source acceptance are hosted gates.
- Actual gateway authentication, production secret storage/TLS, billing controls, Redis durability/failover, deployment acceptance, native Word, physical operator and live paid provider: NOT RUN / external gates. No public deployment or promotion.

Hosted exact-source ad0f52c0b860da1403dcef5655b39d3b8aed4cdc, run 46397956694 PASS all Linux and Windows jobs. Node 22: 105/105 Node, 4/4 live isolated Redis integration, 12/12 Python, audit 0 vulnerabilities, typecheck/lint/build, relocated local and authenticated network HTTP, Linux browser and 1423 verified files, artifact 15369091440 (outer artifact sha256 6b5a1e934a3a82a016494bb7b49de462364901c5722a17ce5ab53bc63520a55c). Windows 1653 verified files, HTTP/assets and shutdown PASS, artifact 15368267411 (outer artifact sha256 15a70689c11f1780c9717d9d33c8308fcf6dc0f8abb1918250a9f77ddf2252ea). No provider calls, no promotion.
