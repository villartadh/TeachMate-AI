# Browser request protection
Run 46370717249 at ae3e905 passed committed lockfile and all gates. Added cross-origin generation rejection to shared request guard with unit and HTTP tests. CI pending. This is not authentication; non-browser callers can forge headers. Reverse-proxy origin configuration requires deployment testing. Main unchanged.
