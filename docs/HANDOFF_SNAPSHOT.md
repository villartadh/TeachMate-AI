# Request size hardening
Run 46356578179 at 737dacb passed. Added shared 64 KiB streaming request guard to all four generation routes; checks declared and actual bytes, returns 413, preserves normal parsing. Eight HTTP cases cover fixed-length and chunked oversized bodies. CI pending. Main unchanged. Deployment access and rate limits remain open.
