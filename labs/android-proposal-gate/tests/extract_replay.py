"""Only the exact archived synthetic benchmark may feed the replay test."""
import base64
import hashlib
import json
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[3]
CASES = ROOT / "labs/android-inference-eval/cases.json"
REPORT = ROOT / "docs/evidence/android-structured-model-eval-2026-12-01.json"
def verified(path, digest):
    raw = path.read_bytes()
    if hashlib.sha256(raw).hexdigest() != digest:
        raise ValueError(f"frozen fixture drift: {path.name}")
    return json.loads(raw)

def main():
    cases = verified(CASES, "9c8d0ce0f7d4997ecf8af0977ce16ffb4e15b1a97bee62f1de2d74d2d8b498f6")
    report = verified(REPORT, "46bc26deab7b7be5c3e28eae7133f95bcd4624673685dbc3d97a80ab850dda9d")
    assert report["runtime_gate"] == "PASS" and report["quality_gate"] == "FAIL"
    assert report["runtime_passed"] == 12 and report["exact_quality_passed"] == 8
    assert [x["id"] for x in cases] == [x["id"] for x in report["cases"]]
    for rec in report["cases"]:
        metrics = rec["metrics"]
        assert rec["runtime"] == "PASS" and metrics["synthetic_only"] == "true"
        assert metrics["case"] == rec["id"] and metrics["eog"] == "true"
        assert metrics["model_sha256"] == "9465e63a22add5354d9bb4b99e90117043c7124007664907259bd16d043bb031"
        print(rec["id"], metrics["eog"], base64.b64encode(metrics["output"].encode()).decode(), sep="\t")

if __name__ == "__main__":
    main()
