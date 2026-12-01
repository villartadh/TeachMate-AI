# Mobile and Android development boundary

Alpha.22 mobile browser foundation: static same-origin manifest with stable ID, standalone display metadata, 192/512 PNG app icons, mobile viewport-fit and safe-area CSS, coarse-pointer minimum control height and font size, explicit mobile-server limitations and draft recovery guidance. Added relocated asset checks on both platforms and Chromium touch-emulation navigation and decoded-icon checks; no service worker, caching of teacher data, public listener, dependency or storage schema change. This is PWA metadata preparation, not an installed PWA or Android APK. Browser installation and physical-device acceptance NOT RUN. Full local runtime gate unavailable, exact-source hosted gate pending. Native Android path: separately design a genuinely local manual-authoring client with shared validated interchange formats and explicit secure AI transport; do not wrap an unreachable desktop loopback address or ship secrets in APK.

## Acceptance roadmap

1. Verify mobile browser layout, touch navigation, manifest and packaged assets on exact runtime CI. Verify secure origin installation on authorized device separately; no automatic install claim.
2. Define Android app identity, native local storage and draft interchange contract, document export and offline manual workflow; keep AI optional and credentials outside APK. Evaluate native tooling and runner availability before adding dependencies.
3. Implement and test Android manual authoring, library, backup and export against shared contract fixtures. Build a debug APK with pinned build inputs and emulator tests, then complete physical-device acceptance. No Play Store publication, paid cloud services or signing-key creation by default.
4. Only after explicit operational approval, integrate authenticated HTTPS AI gateway. Never expose desktop loopback or disable existing origin, rate or authentication protections to reach a phone.

Manifest guidance: https://developer.mozilla.org/en-US/docs/Web/Progressive_web_apps/Guides/Making_PWAs_installable
