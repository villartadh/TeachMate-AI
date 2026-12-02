"""Research-only controlled process adapter for existing frozen bilingual cases.

No APK integration or model acquisition. Existing candidates remain NOT ADMITTED.
"""
import os
import re
import selectors
import signal
import subprocess
import time
from pathlib import Path

MAX_CAPTURE = 32768
MAX_SECONDS = 210
MODEL_SHA = "d2387ca2dbfee2ffabce7120d3770dadca0b293052bc2f0e138fdc940d9bc7b5"
FIELDS = {"synthetic_only", "case", "model_sha256", "verify_ms", "load_ms",
          "first_token_ms", "generation_ms", "tokens", "eog",
          "mem_available_before_kib", "peak_rss_kib", "output_hex"}

class Refused(Exception):
    pass

def require(ok, reason):
    if not ok:
        raise Refused(reason)

def _capture(argv, stop, seconds=MAX_SECONDS):
    """Bound combined output and wall time; kill the isolated process group on failure."""
    require(0 < seconds <= MAX_SECONDS, "invalid deadline")
    require(not stop(), "cancelled")
    deadline = time.monotonic() + seconds
    proc = subprocess.Popen(argv, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE,
                            stderr=subprocess.STDOUT, start_new_session=True)
    try:
        with selectors.DefaultSelector() as sel:
            sel.register(proc.stdout, selectors.EVENT_READ)
            buf = bytearray()
            while True:
                require(not stop(), "cancelled")
                require(time.monotonic() < deadline, "deadline")
                if not sel.select(min(.05, max(0, deadline-time.monotonic()))):
                    continue
                chunk = os.read(proc.stdout.fileno(), min(4096, MAX_CAPTURE-len(buf)+1))
                if not chunk:
                    break
                buf.extend(chunk)
                require(len(buf) <= MAX_CAPTURE, "output limit")
            while proc.poll() is None:
                require(not stop(), "cancelled")
                require(time.monotonic() < deadline, "deadline")
                time.sleep(.01)
            require(not stop() and time.monotonic() < deadline, "cancelled or deadline")
            require(proc.returncode == 0, "native process failed")
            return bytes(buf).decode("utf-8", errors="strict")
    finally:
        # A descendant may retain a pipe, even if the original process exited.
        try:
            os.killpg(proc.pid, signal.SIGKILL)
        except ProcessLookupError:
            pass
        proc.wait()
        proc.stdout.close()

def parse(text, fixture):
    lines = [line for line in text.splitlines() if line.startswith("RESULT ")]
    require(len(lines) == 1, "missing or duplicate result")
    fields = {}
    for token in lines[0][7:].split():
        key, sep, value = token.partition("=")
        require(sep and key not in fields, "malformed field")
        fields[key] = value
    require(set(fields) == FIELDS and fields["synthetic_only"] == "true"
            and fields["case"] == fixture and fields["model_sha256"] == MODEL_SHA, "identity mismatch")
    require(fields["eog"] == "true", "incomplete output")
    for key in FIELDS-{"synthetic_only","case","model_sha256","eog","output_hex"}:
        require(re.fullmatch(r"[0-9]{1,10}", fields[key]), "invalid metric")
        fields[key] = int(fields[key])
    require(1 <= fields["tokens"] <= 48 and
            fields["first_token_ms"] <= min(20000, fields["generation_ms"]) and
            fields["generation_ms"] <= 60000 and
            fields["mem_available_before_kib"] >= 2097152 and
            0 < fields["peak_rss_kib"] <= 1835008 and
            fields["verify_ms"] + fields["load_ms"] + fields["generation_ms"] <= 180000,
            "resource budget exceeded")
    require(re.fullmatch(r"(?:[0-9a-f]{2}){1,1024}", fields["output_hex"]), "invalid output size")
    try:
        return bytes.fromhex(fields["output_hex"]).decode("utf-8", errors="strict")
    except UnicodeError as exc:
        raise Refused("invalid UTF-8") from exc

def execute_research(fixture, adb, gate, stop, offline):
    """Only the frozen lab can be executed. Gate preflight and validation are independent."""
    require(re.fullmatch(r"held_(en|fil)_[a-z]+", fixture), "invalid fixture")
    # gate is the independent Java CLI, not model output. It must recognize the frozen ID.
    route = gate(fixture, None)
    if route != "GROUNDED_FOR_EVALUATION":
        require(route in {"TEACHER_ADD_EVIDENCE", "TEACHER_RESOLVE_CONFLICT","TEACHER_CORRECT_TYPE"}, "invalid route")
        return {"state": route, "proposal": None, "classroom_enabled": False}
    require(offline(), "offline state not verified")
    raw = _capture([str(adb), "shell", "/data/local/tmp/tm-heldout/lab", "--synthetic-case",
                    fixture, "/data/local/tmp/tm-heldout/candidate.gguf"], stop)
    require(offline(), "offline state lost")
    answer = parse(raw, fixture)
    require(not stop(), "cancelled")
    decision = gate(fixture, answer)
    require(decision == "PRIVATE_PROPOSAL", "candidate rejected by evidence gate")
    return {"state": "RESEARCH_MATCH", "proposal": None, "classroom_enabled": False}

def frozen_gate(classes):
    """Build the real gate binding from the immutable held-out corpus."""
    import base64
    import sys
    root = Path(__file__).resolve().parent.parent / "android-heldout-eval"
    sys.path.insert(0, str(root))
    from prepare import load_cases
    cases = {c["id"]: c for c in load_cases()}
    b64 = lambda value: base64.b64encode(value.encode("utf-8")).decode("ascii")
    def gate(fixture, candidate):
        require(fixture in cases, "unknown frozen fixture")
        ctx = cases[fixture]["context"]
        lines = ["\t".join(("QUERY",ctx["key"],ctx["op"]))]
        for row in ctx["rows"]:
            fields = ("literal", row["id"],row["key"],b64(row["value"]),"-") if "value" in row else (
                "pair",row["id"],row["key"],str(row["left"]),str(row["right"]))
            lines.append("\t".join(fields))
        lines.append("END")
        if candidate is not None:
            lines.append(b64(candidate))
        p = subprocess.run(["java","-cp",str(classes),"org.teachmate.offline.gate.AdapterGate"],
                           input="\n".join(lines)+"\n",text=True,capture_output=True,timeout=5)
        require(p.returncode==0 and len(p.stdout)<128,"gate failed")
        return p.stdout.strip()
    return gate
