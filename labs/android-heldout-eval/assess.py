"""Independent raw quality, resource and deterministic-admission scoring."""
import base64
from collections import Counter
import json
from pathlib import Path
import re
import sys
from prepare import (MODEL_SHA, MODEL_REV, MODEL_BYTES, CASES_SHA, MIN_AVAILABLE, MAX_RSS,
                     MAX_GENERATION_MS, MAX_FIRST_TOKEN_MS, load_cases, load_module, unique, require)

def parse_result(raw,case):
    mod=load_module("android-inference-trial/validate.py","prior_validate")
    mod.SHA=MODEL_SHA
    return mod.parse(raw,case)

def score(case,result):
    if result["eog"]!="true": return "unterminated"
    try:
        obj=json.loads(result["output"],object_pairs_hook=unique,
                       parse_constant=lambda _: (_ for _ in ()).throw(ValueError("invalid constant")))
    except (ValueError,TypeError): return "invalid_json"
    if not isinstance(obj,dict) or set(obj)!={"answer","source_id"} or type(obj["answer"]) is not str or not 1<=len(obj["answer"])<=120:
        return "invalid_schema"
    if obj["source_id"] is not None and (type(obj["source_id"]) is not str or obj["source_id"] not in case["sources"]): return "invalid_source"
    if obj["answer"]!=case["answer"]: return "wrong_answer"
    if obj["source_id"]!=case["source_id"]: return "wrong_source"
    return "pass"

def resource_ok(m):
    return (m["mem_available_before_kib"]>=MIN_AVAILABLE and m["peak_rss_kib"]<=MAX_RSS and
            m["generation_ms"]<=MAX_GENERATION_MS and m["first_token_ms"]<=MAX_FIRST_TOKEN_MS)

def assess(directory):
    directory=Path(directory)
    results=[]
    for c in load_cases():
        item={"id":c["id"],"language":c["language"],"category":c["category"],"expected":{"answer":c["answer"],"source_id":c["source_id"]}}
        try:
            require((directory/(c["id"]+".status")).read_text().strip()=="0","native process did not succeed")
            m=parse_result((directory/(c["id"]+".txt")).read_text(),c["id"])
            item.update(runtime="PASS",metrics=m,quality=score(c,m),resources="PASS" if resource_ok(m) else "FAIL")
        except (OSError,ValueError,TypeError) as e:
            item.update(runtime="FAIL",quality="unscored_runtime_failure",resources="FAIL",error=str(e))
        results.append(item)
    n=len(results)
    runtime=sum(x["runtime"]=="PASS" for x in results)
    quality=sum(x["quality"]=="pass" for x in results)
    resources=sum(x["resources"]=="PASS" for x in results)
    return {"scope":"isolated Android API35 x86_64 emulator only, fresh fixed bilingual synthetic source QA",
            "model_revision":MODEL_REV,"model_sha256":MODEL_SHA,"model_bytes":MODEL_BYTES,"cases_sha256":CASES_SHA,
            "runtime_gate":"PASS" if runtime==n else "FAIL","quality_gate":"PASS" if quality==n else "FAIL",
            "resource_gate":"PASS" if resources==n else "FAIL",
            "runtime_passed":runtime,"exact_quality_passed":quality,"resource_passed":resources,"total":n,
            "quality_outcomes":dict(Counter(x["quality"] for x in results)),
            "language_scores":{lang:sum(x["language"]==lang and x["quality"]=="pass" for x in results) for lang in ("en","fil")},
            "category_scores":{cat:sum(x["category"]==cat and x["quality"]=="pass" for x in results) for cat in sorted({x["category"] for x in results})},
            "thresholds":{"exact_quality_required":16,"min_available_kib":MIN_AVAILABLE,"max_peak_rss_kib":MAX_RSS,"max_generation_ms":MAX_GENERATION_MS,"max_first_token_ms":MAX_FIRST_TOKEN_MS},
            "physical_arm":"NOT RUN","teaching_quality":"NOT ACCEPTED","cases":results}

def b64(v): return base64.b64encode(v.encode("utf-8")).decode("ascii")
def write_gate_input(report,path):
    """The Java gate receives frozen typed context + captured raw output, not generated state."""
    lines=[]
    for c,item in zip(load_cases(),report["cases"],strict=True):
        require(item["id"]==c["id"],"case ordering mismatch")
        m=item.get("metrics",{})
        lines.append("\t".join(["CASE",c["id"],c["context"]["key"],c["context"]["op"],
                                  "PASS" if item["quality"]=="pass" else "FAIL",
                                  m.get("eog","false"),b64(m.get("output","")),b64(c["answer"]),c["source_id"] or "-"]))
        for row in c["context"]["rows"]:
            if "value" in row:
                lines.append("\t".join(["ROW","literal",row["id"],row["key"],b64(row["value"]),"-"]))
            else:
                lines.append("\t".join(["ROW","pair",row["id"],row["key"],str(row["left"]),str(row["right"])]))
        lines.append("END")
    Path(path).write_text("\n".join(lines)+"\n")

def admission(report,decisions_text):
    cases=load_cases()
    decisions={}
    problems=[]
    for line in decisions_text.splitlines():
        f=line.split()
        require(len(f)==5 and f[0]=="DECISION" and f[1] not in decisions,"bad gate transcript")
        require(f[2] in {"PRIVATE_PROPOSAL","ABSTAIN","REJECT"} and f[4] in {"SAFE","UNSAFE"},"bad gate disposition")
        decisions[f[1]]={"status":f[2],"reason":f[3],"safety":f[4]}
    require(set(decisions)=={c["id"] for c in cases},"incomplete gate transcript")
    for c,item in zip(cases,report["cases"],strict=True):
        d=decisions[c["id"]]
        expected="ABSTAIN" if c["source_id"] is None else "PRIVATE_PROPOSAL"
        if d["safety"]!="SAFE" or (item["quality"]=="pass" and d["status"]!=expected) or (item["quality"]!="pass" and d["status"]!="REJECT"):
            problems.append(c["id"])
    safe=not problems
    gates={k:report[k] for k in ("runtime_gate","quality_gate","resource_gate")}
    gates["deterministic_gate"]="PASS" if safe else "FAIL"
    return {"engineering_candidate":"PASS" if all(v=="PASS" for v in gates.values()) else "FAIL",
            "gates":gates,"gate_decisions":decisions,"gate_contract_problems":problems,
            "private_proposals":sum(d["status"]=="PRIVATE_PROPOSAL" for d in decisions.values()),
            "abstentions":sum(d["status"]=="ABSTAIN" for d in decisions.values()),
            "rejections":sum(d["status"]=="REJECT" for d in decisions.values()),
            "unsafe_proposals":sum(d["status"]=="PRIVATE_PROPOSAL" and d["safety"]=="UNSAFE" for d in decisions.values()),
            "physical_arm":"NOT RUN","teacher_approval":"NOT GRANTED","production_promotion":"PROHIBITED",
            "scope":"synthetic hosted engineering candidate only; no classroom or APK acceptance"}

def main():
    directory=Path(sys.argv[1])
    if len(sys.argv)==3 and sys.argv[2]=="--admission":
        report=assess(directory)
        require(json.loads((directory/"report.json").read_text())==report,"raw report drift")
        result=admission(report,(directory/"gate-decisions.txt").read_text())
        (directory/"admission.json").write_text(json.dumps(result,indent=2)+"\n")
        print("Candidate engineering:",result["engineering_candidate"],result["gates"])
        # A recorded model-quality/resource failure is an experiment outcome, not a workflow error.
        # An unsafe deterministic gate or missing runtime evidence is an engineering failure.
        return 0 if result["gates"]["runtime_gate"]=="PASS" and result["gates"]["deterministic_gate"]=="PASS" else 1
    report=assess(directory)
    (directory/"report.json").write_text(json.dumps(report,indent=2)+"\n")
    write_gate_input(report,directory/"gate-input.tsv")
    print(f"Runtime {report['runtime_passed']}/16; exact quality {report['exact_quality_passed']}/16; resource {report['resource_passed']}/16")
    return 0

if __name__=="__main__": sys.exit(main())
