"""Guarded, manual-start physical ARM64 trial. No downloads or app changes."""
import argparse
import hashlib
import json
import pathlib
import re
import shlex
import subprocess
import uuid
from validate import parse, cancel

MODEL_BYTES = 639446688
MODEL_SHA = "9465e63a22add5354d9bb4b99e90117043c7124007664907259bd16d043bb031"
BINARY_SHA = "a8cc48cab501bf7653d33e62ca3c467cc4c44129cc9738b1a8ed92948934aa11"
MEM_MIN = 1572864
STORAGE_MIN = 800000

def pinned(path, sha, size=None):
    path = pathlib.Path(path)
    if path.is_symlink() or not path.is_file():
        raise ValueError("require a regular local file (not a symlink)")
    before = path.stat()
    if size is not None and before.st_size != size:
        raise ValueError("unexpected file size")
    h = hashlib.sha256()
    with path.open("rb") as f:
        for block in iter(lambda: f.read(1 << 20), b""):
            h.update(block)
    after = path.stat()
    if (before.st_size, before.st_mtime_ns, before.st_ino) != (after.st_size, after.st_mtime_ns, after.st_ino) or h.hexdigest() != sha:
        raise ValueError("file identity mismatch")
    return path.resolve()

def number(text, pattern, name):
    m = re.search(pattern, text, flags=re.M)
    if not m:
        raise ValueError("missing " + name)
    return int(m.group(1))

def safety(battery, thermal, memory, low_power, airplane, wifi, storage=None):
    level = number(battery, r"^\s*level:\s*(\d+)\s*$", "battery level")
    temp = number(battery, r"^\s*temperature:\s*(\d+)\s*$", "battery temperature")
    status = number(thermal, r"^\s*Thermal Status:\s*(\d+)\s*$", "thermal status")
    mem = number(memory, r"^MemAvailable:\s+(\d+)\s+kB\s*$", "available RAM")
    if not 50 <= level <= 100 or not 0 < temp < 380 or not 0 <= status < 3:
        raise ValueError("battery or thermal refusal")
    if mem < MEM_MIN or low_power.strip() != "0" or airplane.strip() != "1" or wifi.strip() != "0":
        raise ValueError("RAM, power saver or offline gate refusal")
    result = {"battery_percent":level, "battery_temperature_deci_c":temp, "thermal_status":status,
              "available_kib":mem, "low_power":False, "airplane_mode":True, "wifi_on":False}
    if storage is not None:
        lines = storage.strip().splitlines()
        if len(lines) < 2 or len(lines[1].split()) < 4:
            raise ValueError("storage unavailable")
        free = int(lines[1].split()[3])
        if free < STORAGE_MIN:
            raise ValueError("insufficient storage")
        result["storage_free_kib"] = free
    return result

class ADB:
    def __init__(self, program, serial):
        # A wired, explicitly identified device only. Never discover/select one implicitly.
        if not re.fullmatch(r"[A-Za-z0-9._-]{1,128}", serial) or serial.startswith("emulator-"):
            raise ValueError("require explicit wired USB physical-device serial")
        self.program, self.serial = program, serial
    def command(self, *parts, timeout=20, check=True):
        return subprocess.run([self.program, "-s", self.serial, *map(str, parts)], capture_output=True,
                              text=True, encoding="utf-8", errors="replace", timeout=timeout, check=check)
    def shell(self, command, timeout=20):
        return self.command("shell", command, timeout=timeout).stdout.strip()
    def identity(self):
        if self.command("get-state").stdout.strip() != "device":
            raise ValueError("device not authorized/online")
        for prop in ("ro.kernel.qemu", "ro.boot.qemu"):
            if self.shell("getprop " + prop) not in ("", "0"):
                raise ValueError("emulator refused")
        abi = self.shell("getprop ro.product.cpu.abi")
        api = int(self.shell("getprop ro.build.version.sdk"))
        if abi != "arm64-v8a" or api < 29:
            raise ValueError("require ARM64 physical Android API29+ for this thermal-evidence protocol")
        return {"abi":abi, "api":api, "emulator_flags_clear":True}
    def snapshot(self, storage=False):
        return safety(self.shell("dumpsys battery"), self.shell("dumpsys thermalservice"),
                      self.shell("cat /proc/meminfo"), self.shell("settings get global low_power"),
                      self.shell("settings get global airplane_mode_on"), self.shell("settings get global wifi_on"),
                      self.shell("df -k /data/local/tmp") if storage else None)

def run_trial(adb, binary, model, out):
    # Require a fresh private evidence directory; do not overwrite existing evidence.
    out = pathlib.Path(out)
    out.mkdir(mode=0o700, parents=False, exist_ok=False)
    identity = adb.identity()
    samples = [{"phase":"before_staging", **adb.snapshot(storage=True)}]
    remote = "/data/local/tmp/tm-physical-" + uuid.uuid4().hex
    q = shlex.quote(remote)
    staged = False
    report = None
    try:
        adb.shell("mkdir -m 700 " + q)
        staged = True
        adb.command("push", binary, remote+"/lab", timeout=120)
        adb.command("push", model, remote+"/candidate.gguf", timeout=180)
        adb.shell(f"chmod 700 {q}/lab && chmod 400 {q}/candidate.gguf")
        if adb.shell(f"stat -c %s {q}/candidate.gguf") != str(MODEL_BYTES):
            raise ValueError("staged size mismatch")
        staged_sha = adb.shell(f"sha256sum {q}/lab").split()
        if not staged_sha or staged_sha[0] != BINARY_SHA:
            raise ValueError("staged binary digest mismatch")
        backend = adb.shell(f"{q}/lab --backend-check")
        if "PASS cpu_backend=true gpu_offload=false rpc=false model_loaded=false" not in backend.splitlines():
            raise ValueError("backend refusal")
        samples.append({"phase":"before_cancel", **adb.snapshot()})
        cmd = f'{q}/lab --synthetic-case english {q}/candidate.gguf & p=$!; sleep 1; kill -TERM "$p" || exit 71; wait "$p"; code=$?; echo "exit_code=$code"; test "$code" = 130'
        stopped = adb.command("shell", cmd, timeout=210, check=False)
        cancel_text = stopped.stdout + "\n" + stopped.stderr
        (out/"cancel.txt").write_text(cancel_text, encoding="utf-8")
        if stopped.returncode:
            raise ValueError("cancel command failed")
        cancel(cancel_text)
        cases = []
        for case in ("english", "filipino"):
            samples.append({"phase":"before_"+case, **adb.snapshot()})
            result = adb.command("shell", f"{q}/lab --synthetic-case {case} {q}/candidate.gguf", timeout=210, check=False)
            logfile = result.stdout + "\n" + result.stderr
            (out/(case+".txt")).write_text(logfile, encoding="utf-8")
            if result.returncode:
                raise ValueError("native fixture failed: "+case)
            cases.append(parse(logfile, case))
            samples.append({"phase":"after_"+case, **adb.snapshot()})
        report = {"scope":"operator-selected ARM64 device; emulator flags checked; physical identity requires operator confirmation",
                  "engineering":"PASS", "operator_acceptance":"PENDING", "teaching_quality":"NOT ACCEPTED",
                  "binary_sha256":BINARY_SHA, "model_sha256":MODEL_SHA, "identity":identity, "samples":samples,
                  "cancellation":"PASS", "cases":cases}
    finally:
        if staged:
            # Delete only exact, newly staged filenames and empty unique directory.
            adb.shell(f"rm -f {q}/lab {q}/candidate.gguf && rmdir {q}")
    # Never publish a PASS report when staging cleanup failed.
    if report is not None:
        report["staged_copies_removed"] = True
        (out/"report.json").write_text(json.dumps(report, ensure_ascii=False, indent=2)+"\n", encoding="utf-8")

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--adb", default="adb");p.add_argument("--serial", required=True)
    p.add_argument("--binary", required=True);p.add_argument("--model", required=True)
    p.add_argument("--output", required=True);p.add_argument("--confirm-physical-offline", action="store_true")
    a=p.parse_args()
    if not a.confirm_physical_offline:
        p.error("explicit physical/offline operator confirmation required")
    binary=pinned(a.binary,BINARY_SHA)
    model=pinned(a.model,MODEL_SHA,MODEL_BYTES)
    run_trial(ADB(a.adb,a.serial), binary, model, a.output)
    print("Engineering evidence saved; operator/physical identity and classroom acceptance remain pending")

if __name__ == "__main__":
    main()
