# Alpha.22 hosted engineering verification — 2026-12-01

Source 68fb0703447803630d5ae919381469fb0da1c45e, tree 4be1634a204f5e7f8db4b228879ee1ccc14c770a; desktop dev/dependency-recovery. Run 46546607481 completed SUCCESS, Linux job 142298889047 and Windows job 142300076660 every listed step passed. 143/143 Node tests, production audit reported zero vulnerabilities, relocated browser acceptance included mobile touch navigation, viewport, manifest, decoded icons and absence of service worker. Both Linux/Windows packaging jobs passed. Published artifacts:
- Linux 15439485247, 24,693,376 bytes, SHA256 319d295e5d5398d04d35c2e9b0b0ca40a197a79bcdd818e18b74cb53542addb5.
- Windows 15439242231, 8,973,959 bytes, SHA256 32d05dd511bca0704373e2d6b958fa54a160087fbc25c5eb24db0f650262ada6.
- Both expire 2026-12-15 UTC. Digests are service metadata; independent download/inventory checks NOT RUN in this continuation.
- main remains 8d07ba3703d4ef7dcb942f57d36e2cb189dec51d; Alpha.20 last independently verified runtime/handoff. No public deployment, real provider or native Word/device/classroom acceptance.

Android branch starts from this exact source. The native editor is a separate 0.1.0-alpha.1 app, not an Alpha.23 desktop runtime. Local source-level Java compilation using available JDK 21 compiler targeting Java 17 bytecode (system release stubs unavailable) and 34 Java assertions passed; three exact desktop→Android→desktop round-trip fixtures and five shared rejection fixtures passed on Node 24 with the Alpha.22 TypeScript codec. Android runtime/APK and official JDK 17 tests await hosted CI. Local Android SDK, Gradle and emulator unavailable. No physical Android acceptance.

