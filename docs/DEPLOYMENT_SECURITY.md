# Deployment security
Local-first development only; do not expose generation routes publicly with a funded provider key. Before network deployment require authenticated access, per-user and global rate limits, concurrency and spending caps, TLS, secret storage, and monitoring. Never log prompts containing learner personal data or credentials. Browser storage is not encrypted by TeachMate; avoid identifiable learner records. Security headers are defense in depth, not authentication. CSP and HSTS require deployment-specific testing; do not claim full security acceptance. No live paid provider calls in CI.

Set TEACHMATE_NETWORK_MODE=1 for network deployment preparation: generation fails closed until a real authenticated deployment boundary is implemented. This opt-in flag is not automatic network exposure detection. Local operation must bind to loopback; do not expose the local-mode server to untrusted networks.

Default npm dev/start commands bind to 127.0.0.1. Explicit hostname overrides, direct Next CLI invocations and proxies can change exposure. Network mode remains disabled for generation; public deployment is not approved.
