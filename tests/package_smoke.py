"""Exercise the installed ZIP from a temporary cwd, with no source dependencies."""
import html
import os
from pathlib import Path
import re
import socket
import subprocess
import sys
import tempfile
import time
import urllib.request

ROOT = Path(__file__).resolve().parents[1]
BASE = "http://127.0.0.1:3100"


def verify_extracted(package, cwd, env, expected=True, offline=True):
    result = subprocess.run(["node", str(package / "start.cjs"), *(["--verify"] if offline else [])],
                            cwd=cwd, env=env, capture_output=True, timeout=20)
    output = result.stdout + result.stderr
    if expected:
        if result.returncode != 0 or b"Integrity check PASS" not in output or b"Open http" in output:
            raise RuntimeError("Offline extracted package verification failed")
    elif result.returncode == 0 or b"Package integrity check failed" not in output or b"Open http" in output:
        raise RuntimeError("Modified package did not fail closed")
    return result.returncode


def smoke(directory):
    package = directory.resolve()
    if (package / ".env.local").exists():
        raise ValueError("Smoke test requires a clean extracted package")
    env = dict(os.environ, OPENAI_API_KEY="", OPENAI_ADMIN_KEY="", NEXT_TELEMETRY_DISABLED="1",
               TEACHMATE_NETWORK_MODE="0", HOSTNAME="0.0.0.0", TEACHMATE_PORT="3100", NODE_PATH="")
    # Never accidentally pass by contacting an unrelated pre-existing server.
    with socket.socket() as reservation:
        if reservation.connect_ex(("127.0.0.1", 3100)) == 0:
            raise RuntimeError("Port 3100 is already occupied")
    with tempfile.TemporaryDirectory() as other_cwd:
        verify_extracted(package, other_cwd, env)
        # Corrupt only the generated test extraction, never the immutable ZIP.
        asset = package / "public" / "globe.svg"
        original = asset.read_bytes()
        if not original:
            raise RuntimeError("Missing integrity test asset")
        try:
            asset.write_bytes(bytes([original[0] ^ 1]) + original[1:])
            verify_extracted(package, other_cwd, env, expected=False)
            verify_extracted(package, other_cwd, env, expected=False, offline=False)
        finally:
            asset.write_bytes(original)
        verify_extracted(package, other_cwd, env)
        print("PASS offline verification and tamper-blocked startup; test extraction restored")
        log = Path(other_cwd) / "startup.log"
        with log.open("w+", encoding="utf-8", errors="replace") as stream:
            # Exercise the actual user-facing launcher, even when the path contains spaces.
            if os.name == "nt":
                launcher = 'cmd.exe /d /s /c ""' + str(package / "START-TEACHMATE.cmd") + '""'
            else:
                launcher = ["sh", str(package / "start-teachmate.sh")]
            server = subprocess.Popen(launcher, cwd=other_cwd, env=env,
                                      stdout=stream, stderr=subprocess.STDOUT)
            try:
                subprocess.run([sys.executable, str(ROOT / "tests/http_acceptance.py")],
                               check=True, cwd=other_cwd, env=env, timeout=150)
                if server.poll() is not None:
                    raise RuntimeError("Portable server exited during HTTP acceptance")
                with urllib.request.urlopen(BASE, timeout=10) as response:
                    page = response.read().decode()
                assets = set(html.unescape(x) for x in re.findall(r'(?:src|href)="(/_next/static/[^"]+)"', page))
                if not assets:
                    raise RuntimeError("No generated static asset references found")
                for asset in assets | {"/globe.svg", "/manifest.webmanifest", "/icons/teachmate-192.png", "/icons/teachmate-512.png"}:
                    with urllib.request.urlopen(BASE + asset, timeout=10) as response:
                        if response.status != 200 or not response.read():
                            raise RuntimeError("Portable asset missing")
                print(f"PASS relocated package and {len(assets)} generated assets; no source npm install needed")
            finally:
                if server.poll() is None:
                    if os.name == "nt":
                        subprocess.run(["taskkill", "/PID", str(server.pid), "/T", "/F"],
                                       stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=15, check=True)
                    else:
                        server.terminate()
                try:
                    server.wait(timeout=15)
                except subprocess.TimeoutExpired:
                    server.kill()
                    server.wait(timeout=10)
                stream.seek(0)
                # Hosted Windows can use cp1252 stdout even when Next emits
                # UTF-8 symbols. Diagnostic rendering must not invalidate a
                # passing smoke check or interrupt the listener-closure check.
                print(stream.read()[:2000].encode("ascii", "backslashreplace").decode("ascii"))
        # The launcher owns the server process; termination must close its listener.
        for _ in range(20):
            with socket.socket() as probe:
                probe.settimeout(0.5)
                if probe.connect_ex(("127.0.0.1", 3100)) != 0:
                    print("PASS local server stopped")
                    break
            time.sleep(0.25)
        else:
            raise RuntimeError("Portable server still listening after stop")
        verify_extracted(package, other_cwd, env)
        print("PASS package integrity after real server use")


if __name__ == "__main__":
    smoke(Path(sys.argv[1]))
