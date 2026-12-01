"""Preregistered exact structured-output score, distinct from runtime engineering acceptance."""
from collections import Counter
import json
from pathlib import Path
import re
import sys

from prepare import ROOT, load_cases, unique
sys.path.insert(0,str(ROOT.parent/"android-inference-trial"))
from validate import parse

def score(case, result):
    """Fail closed: one JSON object, two exact keys, strict evidence value and source."""
    try:
        obj=json.loads(result["output"], object_pairs_hook=unique,
                       parse_constant=lambda _: (_ for _ in ()).throw(ValueError("invalid JSON constant")))
    except (ValueError, TypeError):
        return "invalid_json"
    if not isinstance(obj,dict) or set(obj)!={"answer","source_id"} or type(obj["answer"]) is not str or not obj["answer"] or len(obj["answer"])>120:
        return "invalid_schema"
    if obj["source_id"] is not None and (type(obj["source_id"]) is not str or obj["source_id"] not in case["sources"]):
        return "invalid_source"
    if result["eog"]!="true": return "unterminated"
    if obj["answer"]!=case["answer"]: return "wrong_answer"
    if obj["source_id"]!=case["source_id"]: return "wrong_source"
    return "pass"

def assess(directory):
    directory=Path(directory)
    cases=load_cases()
    results=[]
    for case in cases:
        item={"id":case["id"],"language":case["language"],"category":case["category"],
              "expected":{"answer":case["answer"],"source_id":case["source_id"]}}
        try:
            status=(directory/(case["id"]+".status")).read_text().strip()
            if not re.fullmatch(r"[0-9]{1,3}",status) or status!="0":
                raise ValueError("native process did not succeed")
            actual=parse((directory/(case["id"]+".txt")).read_text(),case["id"])
            item["runtime"]="PASS"
            item["metrics"]=actual
            item["quality"]=score(case,actual)
        except (OSError,ValueError,TypeError) as e:
            item["runtime"]="FAIL";item["quality"]="unscored_runtime_failure"
            item["error"]=str(e)
        results.append(item)
    runtime=sum(x["runtime"]=="PASS" for x in results)
    points=sum(x["quality"]=="pass" for x in results)
    report={"scope":"isolated x86_64 API35 emulator, fixed synthetic source QA; no app integration",
            "runtime_gate":"PASS" if runtime==len(results) else "FAIL",
            "quality_gate":"PASS" if points==len(results) else "FAIL",
            "runtime_passed":runtime,"exact_quality_passed":points,"total":len(results),
            "threshold":"predeclared 12/12 exact structured source QA; not classroom acceptance",
            "quality_outcomes":dict(Counter(x["quality"] for x in results)),
            "language_scores":{lang:sum(x["language"]==lang and x["quality"]=="pass" for x in results) for lang in ("en","fil")},
            "category_scores":{cat:sum(x["category"]==cat and x["quality"]=="pass" for x in results) for cat in sorted({x["category"] for x in results})},
            "physical_arm":"NOT RUN","teaching_quality":"NOT ACCEPTED","cases":results}
    return report

def main():
    directory=Path(sys.argv[1])
    report=assess(directory)
    (directory/"report.json").write_text(json.dumps(report,indent=2,ensure_ascii=False)+"\n")
    print(f"Runtime: {report['runtime_passed']}/{report['total']}; exact quality: {report['exact_quality_passed']}/{report['total']}; quality gate: {report['quality_gate']}")
    # Successful evaluation can reveal quality failure. Never treat CI green as quality acceptance.
    return 0 if report["runtime_gate"]=="PASS" else 1

if __name__=="__main__":
    sys.exit(main())
