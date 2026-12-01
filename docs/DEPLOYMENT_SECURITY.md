# Deployment security

## Scope and default local operation

TeachMate is a local-first development candidate. Public deployment and live paid AI calls are not authorized. The normal npm dev/start commands and portable launchers bind to 127.0.0.1. Local generation rejects non-loopback authorities, forwarded hosts and cross-origin browser requests; this is DNS-rebinding defense, not client authentication or proof of physical locality. Do not expose local mode through a proxy or tunnel. Explicit hostname overrides or direct Next CLI invocation can change exposure.

Setting `TEACHMATE_NETWORK_MODE=1` disables generation unless the complete, explicit authenticated admission configuration below is valid. This flag does not automatically detect exposure. The network path is an isolated engineering milestone, not a publicly deployed login system or security acceptance.

## Trusted gateway contract (development only)

A separately deployed, authenticated server-side gateway must enforce teacher authorization before forwarding. It must strip all incoming `X-TeachMate-Identity` and untrusted forwarding headers, set the configured public Host and HTTPS forwarding scheme, and sign the final exact request bytes. Never place the signing key in the browser, a NEXT_PUBLIC variable, client bundle, repository, support ZIP, or logs. The application must be unreachable to untrusted callers except via the gateway. Authenticate and authorize the gateway's users; client IP, browser-supplied IDs or forwarding metadata are not authentication. Enforce same-origin and CSRF protections and request size/rate limits at that gateway as well. The existing TeachMate UI does not itself implement login or sign requests.

Each signed request has header `X-TeachMate-Identity: v1.<encoded>.<mac>`:
- `encoded`: unpadded base64url representation of UTF-8 JSON with exactly `aud`, `sub`, `iat`, `exp`, `nonce`, `method`, `path`, `bodySha256`.
- `aud`: configured exact HTTPS origin (no path/trailing slash); `sub`: stable, opaque pseudonymous authorized user ID (1–128 ASCII letters, digits, underscores or hyphens, never a name or email).
- `iat` and `exp`: integer Unix seconds, expiry after issue and no more than 30 seconds later; allow at most five seconds of future issue-time skew. Synchronize gateway, application and store clocks.
- `nonce`: fresh cryptographic 16-byte random value encoded as 32 lowercase hex characters for every submission, including retries.
- `method`: POST; `path`: exact `/api/generate-lesson`, `/api/generate-assessment`, `/api/generate-reviewer`, `/api/generate-worksheet` or `/api/generate-rubric`, with no query.
- `bodySha256`: lowercase hex SHA-256 digest of exact forwarded body bytes.
- `mac`: lowercase hex HMAC-SHA256 over the ASCII string `v1.<encoded>`, with the decoded 32-byte deployment secret. Verify with constant-time digest comparison. A valid signature cannot be reused for another origin, endpoint, method or body.

Only after signature, origin, shared admission and bounded body verification does the provider run. Redis records a one-time nonce for 90 seconds. An attempt consumes its nonce even when quota denies it; admitted malformed requests consume allowance as well. Never reuse a signed token. The gateway should reject unauthenticated traffic and throttle invalid attempts independently; these downstream controls are not an internet-facing DDoS solution.

## Explicit configuration and limits

| Server environment variable | Value / default |
| --- | --- |
| TEACHMATE_NETWORK_MODE | 1 (otherwise local only) |
| TEACHMATE_NETWORK_ADMISSION | 1 (explicit separate activation) |
| TEACHMATE_NETWORK_ORIGIN | Exact HTTPS origin, e.g. https://teachmate.example |
| TEACHMATE_GATEWAY_HMAC_KEY | 64 hexadecimal characters representing 32 random bytes; unique deployment secret |
| TEACHMATE_NETWORK_REDIS_URL | Password-authenticated rediss:// endpoint; plaintext redis:// permitted only on loopback for controlled test/local infrastructure |
| TEACHMATE_NETWORK_NAMESPACE | Identical deployment ID on every application replica, 1–32 ASCII letters/digits/_/- |
| TEACHMATE_USER_REQUESTS_MINUTE | 3 |
| TEACHMATE_GLOBAL_REQUESTS_MINUTE | 15 |
| TEACHMATE_USER_REQUESTS_DAY | 20 |
| TEACHMATE_GLOBAL_REQUESTS_DAY | 100 |
| TEACHMATE_USER_CONCURRENT | 1 |
| TEACHMATE_GLOBAL_CONCURRENT | 2 |

Use identical namespace and limit values across replicas. Incorrect, missing or inconsistent configuration fails closed. Use a dedicated authenticated Redis primary with TLS, restricted access, persistence, no eviction and monitoring. Do not reset or flush quotas mid-window; data loss can reset allowance. Cluster/failover, durability, production credentials and operational acceptance require separate verification. Rotate signing secrets with coordinated gateway/application updates; never reuse keys or namespaces between environments.

One atomic Redis Lua operation enforces per-user and global fixed UTC minute/day request counts, checks one-time nonces, and reserves per-user/global concurrency leases across independent application connections. Fixed windows permit boundary bursts. Expired leases are recovered after 180 seconds; successful or failed requests release their slots, while an uncertain release safely expires. The provider timeout remains 90 seconds, retries are disabled, the body is bounded to 64 KiB, and network requests have an 8192 maximum output-token option. The existing process-local concurrency cap also remains in force. Local mode does not require Redis or change the existing routes’ provider settings. The rubric route caps output at 8192 tokens in both modes; the manual blank-rubric workflow uses no generation endpoint.

The application returns safe 401 for invalid/replayed identities or body mismatch, 403 for disallowed origins, 429 with Retry-After for exhausted shared allowance, and 503 for unavailable/misconfigured admission. Store errors never authorize provider work; secrets and endpoint diagnostics are not returned.

**Request-count limits and maximum output tokens are not a hard monetary budget.** A real deployment must also establish provider billing controls and spend alerts, secret management, TLS/gateway and session/CSRF acceptance, privacy policy, monitoring and incident response. Do not log prompts, learner personal data or credentials. Browser storage is not encrypted by TeachMate; avoid identifiable learner records. Security headers are defense in depth, not authentication. CSP and HSTS require deployment-specific testing. No paid provider calls or network deployment in CI.
