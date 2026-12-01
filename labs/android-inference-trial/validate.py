"""Strict evidence gate. Fixture quality review is distinct from runtime success."""
import json
import pathlib
import re
import sys

SHA = "9465e63a22add5354d9bb4b99e90117043c7124007664907259bd16d043bb031"
FIELDS = {
    "synthetic_only", "case", "model_sha256", "verify_ms", "load_ms",
    "first_token_ms", "generation_ms", "tokens", "eog",
    "mem_available_before_kib", "peak_rss_kib", "output_hex"
}

def parse(text, case):
    lines = [line for line in text.splitlines() if line.startswith("RESULT ")]
    if len(lines) != 1:
        raise ValueError("expected exactly one result")
    fields = {}
    for pair in lines[0][7:].split():
        key, sep, val = pair.partition("=")
        if not sep or key in fields:
            raise ValueError("malformed/duplicate key")
        fields[key] = val
    if fields.keys() != FIELDS or fields["synthetic_only"] != "true" or fields["case"] != case or fields["model_sha256"] != SHA:
        raise ValueError("unexpected identity/fields")
    if fields["eog"] not in {"true", "false"}:
        raise ValueError("invalid eog")
    for key in ["verify_ms", "load_ms", "first_token_ms", "generation_ms", "tokens", "mem_available_before_kib", "peak_rss_kib"]:
        val = fields[key]
        if not re.fullmatch(r"[0-9]{1,10}", val):
            raise ValueError("invalid numeric metric")
        fields[key] = int(val)
    if not 1 <= fields["tokens"] <= 48 or fields["first_token_ms"] > fields["generation_ms"] or fields["mem_available_before_kib"] < 1572864 or fields["peak_rss_kib"] <= 0:
        raise ValueError("runtime bound violated")
    if fields["verify_ms"] + fields["load_ms"] + fields["generation_ms"] > 180000:
        raise ValueError("reported runtime exceeds deadline")
    raw = fields.pop("output_hex")
    if not re.fullmatch(r"(?:[0-9a-f]{2}){1,8192}", raw):
        raise ValueError("invalid hex output")
    output = bytes.fromhex(raw).decode("utf-8", errors="strict")
    if not output.strip() or any(ord(c) < 32 and c not in "\n\t\r" for c in output):
        raise ValueError("non-text synthetic output")
    fields["output"] = output
    fields["quality_review"] = "manual review required; runtime success does not establish correctness"
    return fields

def cancel(text):
    if "RESULT " in text or not re.search(r"(?m)^exit_code=130\r?$", text):
        raise ValueError("cancellation did not refuse cleanly")
    if not re.search(r"(?m)^REFUSED:", text):
        raise ValueError("missing refusal marker")

def main(argv):
    root = pathlib.Path(argv[1])
    cancel((root / "cancel.txt").read_text())
    records = [parse((root / f"{case}.txt").read_text(), case) for case in ("english", "filipino")]
    report = {"scope": "actual offline x86_64 Android emulator only", "result": "PASS", "cancellation": "PASS", "cases": records,
              "physical_arm_acceptance": "NOT RUN", "teaching_quality": "NOT ACCEPTED"}
    (root / "report.json").write_text(json.dumps(report, indent=2, ensure_ascii=False) + "\n")
    print("PASS two bounded synthetic inference results and cancellation; teaching quality not accepted")

if __name__ == "__main__":
    main(sys.argv)
