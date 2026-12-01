# Mobile and Android development boundary

Alpha.22 mobile browser foundation: static same-origin manifest with stable ID, standalone display metadata, 192/512 PNG app icons, mobile viewport-fit and safe-area CSS, coarse-pointer minimum control height and font size, explicit mobile-server limitations and draft recovery guidance. Added relocated asset checks on both platforms and Chromium touch-emulation navigation and decoded-icon checks; no service worker, caching of teacher data, public listener, dependency or storage schema change. This is PWA metadata preparation, not an installed PWA or Android APK. Browser installation and physical-device acceptance NOT RUN. Exact-source hosted engineering and independent portable Linux/Windows archives PASS; see evidence/alpha22-hosted-2026-12-01.md. Native Android path: separately design a genuinely local manual-authoring client with shared validated interchange formats and explicit secure AI transport; do not wrap an unreachable desktop loopback address or ship secrets in APK.

## Acceptance roadmap

1. Verify mobile browser layout, touch navigation, manifest and packaged assets on exact runtime CI. Verify secure origin installation on authorized device separately; no automatic install claim.
2. Define Android app identity, native local storage and draft interchange contract, document export and offline manual workflow; keep AI optional and credentials outside APK. Evaluate native tooling and runner availability before adding dependencies.
3. Implement and test Android manual authoring, library, backup and export against shared contract fixtures. Build a debug APK with pinned build inputs and emulator tests, then complete physical-device acceptance. No Play Store publication, paid cloud services or signing-key creation by default.
4. Only after explicit operational approval, integrate authenticated HTTPS AI gateway. Never expose desktop loopback or disable existing origin, rate or authentication protections to reach a phone.

Manifest guidance: https://developer.mozilla.org/en-US/docs/Web/Progressive_web_apps/Guides/Making_PWAs_installable

## Native development branch

Native Android candidate 0.1.0-alpha.1 on separate branch `dev/android-offline` (exact source 05693702d46aa65b5f782a1b42a5c6b140d0551b, based on Alpha.22). Native manual offline multiple-choice editing, explicit private schema-1 draft open/save, 1–50 questions, strict bounded codec, no network or storage permission, no WebView and no paid provider. Local 34 Java contract assertions, three cross-platform round trips and five shared rejection fixtures PASS; hosted JDK 17/Node contract step PASS in run 46552271099. APK build and emulator smoke not yet verified; reconcile the exact run before claiming APK. Actual Android picker round trip, physical acceptance, expanded toolkit, library, review-gated export remain separate. Do not merge, deploy or promote. Hourly automation may continue authorized work by checking both development branches.
