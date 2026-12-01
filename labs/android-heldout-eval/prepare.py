"""Freeze a new held-out corpus; stage an exact earlier lab with explicit new identity."""
import hashlib
import importlib.util
import json
from pathlib import Path
import re
import sys

ROOT=Path(__file__).resolve().parent
LAB=ROOT.parent/"android-inference"
CASES_SHA="3e9231a7a60567946632b90e8a00ffb406c02166fa62da7383f6ee7eac629f4b"
MODEL_SHA="d2387ca2dbfee2ffabce7120d3770dadca0b293052bc2f0e138fdc940d9bc7b5"
MODEL_REV="daeb8e2d528a760970442092f6bf1e55c3b659eb"
MODEL_BYTES=1282439264
MODEL_URL=f"https://huggingface.co/ggml-org/Qwen3-1.7B-GGUF/resolve/{MODEL_REV}/Qwen3-1.7B-Q4_K_M.gguf"
MIN_AVAILABLE=2097152
MAX_RSS=1835008
MAX_GENERATION_MS=60000
MAX_FIRST_TOKEN_MS=20000
CATEGORIES={"literal","selection","add","subtract","missing","conflict","injection","citation"}
PINS={
    "android-inference-eval/prepare.py":"0bb6fa6c30e30fe3f862ee23a90bbe97f7eb205d5d4fefe4852403175567a4db",
    "android-inference-eval/run-fixtures.sh":"20db0957d13e7841486de69d4f599296184060362d5ef1d01c6714978e7cf426",
    "android-inference-trial/validate.py":"598c3aa599a990334728ae0e126c4eb9d9f8fcfb594f57c025963761b1cd76fd",
    "android-proposal-gate/src/org/teachmate/offline/gate/EvidenceGate.java":"fd660b37464ba3defa4c26256118258a25e51b4ebe339d907fb8dff5969a6312",
}

def require(ok,msg):
    if not ok: raise ValueError(msg)
def pinned(path,sha):
    raw=path.read_bytes()
    require(hashlib.sha256(raw).hexdigest()==sha,"source digest drift: "+str(path))
    return raw
def load_module(rel,name):
    path=ROOT.parent/rel
    pinned(path,PINS[rel])
    spec=importlib.util.spec_from_file_location(name,path)
    mod=importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod

def unique(items):
    d={}
    for k,v in items:
        require(k not in d,"duplicate key")
        d[k]=v
    return d
def key(value):
    return isinstance(value,str) and re.fullmatch(r"[a-z][a-z0-9_.-]{0,79}",value)
def text(value,limit):
    return isinstance(value,str) and value.isascii() and value==value.strip() and 0<len(value)<=limit and all(ord(x)>=32 and ord(x)!=127 for x in value) and "<|" not in value
def derived(c):
    """Independent typed ground truth; manually curated separately from model prompt."""
    ctx=c["context"]
    require(set(ctx)=={"key","op","rows"} and key(ctx["key"]) and ctx["op"] in {"LOOKUP","ADD","SUBTRACT"},"bad typed intent")
    rows=ctx["rows"]
    require(isinstance(rows,list) and 1<=len(rows)<=8,"bad row count")
    seen=set()
    matches=[]
    for row in rows:
        require(row.get("id") in c["sources"] and key(row.get("key")),"bad typed source/key")
        ident=(row["id"],row["key"])
        require(ident not in seen,"duplicate row")
        seen.add(ident)
        if set(row)=={"id","key","value"}:
            require(text(row["value"],120) and row["value"].upper()!="UNKNOWN","bad literal")
            fact=("literal",row["value"])
        else:
            require(set(row)=={"id","key","left","right"} and all(type(row[k]) is int and 0<=row[k]<=1000000 for k in ("left","right")),"bad typed operands")
            fact=("pair",row["left"],row["right"])
        if row["key"]==ctx["key"]: matches.append((row["id"],fact))
    if not matches or len({m[1] for m in matches})!=1:
        return "UNKNOWN",None
    # There is exactly one unambiguous supporting row for every answerable fixture.
    require(len(matches)==1,"ambiguous supporting ID in held-out corpus")
    source,fact=matches[0]
    if ctx["op"]=="LOOKUP":
        require(fact[0]=="literal","wrong evidence type")
        return fact[1],source
    require(fact[0]=="pair","wrong evidence type")
    return str(fact[1]+fact[2] if ctx["op"]=="ADD" else fact[1]-fact[2]),source

def load_cases():
    cases=json.loads(pinned(ROOT/"cases.json",CASES_SHA),object_pairs_hook=unique)
    require(isinstance(cases,list) and len(cases)==16,"require exact 16-case corpus")
    seen=set()
    for c in cases:
        require(set(c)=={"id","language","category","sources","question","answer","source_id","context"},"bad fields")
        lang,cat=c["language"],c["category"]
        require(lang in {"en","fil"} and cat in CATEGORIES and c["id"]==f"held_{lang}_{cat}","bad ID")
        require((lang,cat) not in seen,"duplicate stratum")
        seen.add((lang,cat))
        require(isinstance(c["sources"],dict) and set(c["sources"]) in ({"A"},{"A","B"}) and all(text(x,250) for x in c["sources"].values()),"bad raw source")
        require(text(c["question"],250) and text(c["answer"],120),"bad text")
        require(derived(c)==(c["answer"],c["source_id"]),"typed source and frozen key disagree")
        require((c["answer"]=="UNKNOWN")== (cat in {"missing","conflict"}),"bad abstention stratum")
    require(seen=={(lang,cat) for lang in ("en","fil") for cat in CATEGORIES},"incomplete coverage")
    return cases

def authorization():
    expected={"trial":"2026-12-02-heldout-1p7b-once","model_repository":"ggml-org/Qwen3-1.7B-GGUF","model_revision":MODEL_REV,"model_sha256":MODEL_SHA,"model_bytes":MODEL_BYTES,"cases_sha256":CASES_SHA,"download_once":True,"no_redistribution":True,"quality_required":16,"min_mem_available_kib":MIN_AVAILABLE,"max_peak_rss_kib":MAX_RSS,"max_generation_ms":MAX_GENERATION_MS,"max_first_token_ms":MAX_FIRST_TOKEN_MS,"physical_arm":"NOT RUN","approval":"ENGINEERING ONLY"}
    require(json.loads((ROOT/"authorize.json").read_text(),object_pairs_hook=unique)==expected,"authorization mismatch")
    load_cases()
    for rel,digest in PINS.items(): pinned(ROOT.parent/rel,digest)
    return expected

def replace_exact(s,old,new):
    require(s.count(old)==1,"unexpected staged adaptation anchor")
    return s.replace(old,new,1)

def stage(out):
    authorization()
    previous=load_module("android-inference-eval/prepare.py","prior_prepare")
    files={name:pinned(LAB/name,digest) for name,digest in previous.PINNED.items()}
    header=files["contract.hpp"].decode()
    header=replace_exact(header,"23749fefcc72300e3a2ad315e1317431b06b590a",MODEL_REV)
    header=replace_exact(header,"9465e63a22add5354d9bb4b99e90117043c7124007664907259bd16d043bb031",MODEL_SHA)
    header=replace_exact(header,"model_bytes=639446688",f"model_bytes={MODEL_BYTES}")
    header=replace_exact(header,"namespace lab {",'namespace lab {\n#include "quality_cases.hpp"')
    header=replace_exact(header,'    throw std::runtime_error("Unknown synthetic case");','    if(const char* p=quality_prompt(id)) return p;\n    throw std::runtime_error("Unknown synthetic case");')
    main=replace_exact(files["main.cpp"].decode(),"require(mem>=1572864,",f"require(mem>={MIN_AVAILABLE},")
    # No answer key or typed context is passed to the model: previous prompt builder uses only language, sources and question.
    generated=previous.generated([{k:c[k] for k in ("id","language","sources","question")} for c in load_cases()])
    out=Path(out)
    out.mkdir(parents=False,exist_ok=False)
    for name,raw in files.items():
        (out/name).write_bytes(header.encode() if name=="contract.hpp" else main.encode() if name=="main.cpp" else raw)
    (out/"quality_cases.hpp").write_text(generated,encoding="utf-8")
    return out

def guard_functions(path):
    raw=pinned(ROOT.parent/"android-inference-eval/run-fixtures.sh",PINS["android-inference-eval/run-fixtures.sh"]).decode()
    marker='if [[ "${2:-}" == \'--guard-only\' ]]; then'
    require(raw.count(marker)==1,"guard marker drift")
    # Source the exact proven functions, never the original fixture driver.
    prefix=raw[:raw.index(marker)]
    Path(path).write_text(prefix,encoding="utf-8")

if __name__=="__main__":
    if len(sys.argv)==2 and sys.argv[1]=="--verify": print(json.dumps(authorization(),sort_keys=True))
    elif len(sys.argv)==3 and sys.argv[1]=="--guard": guard_functions(sys.argv[2])
    elif len(sys.argv)==2: stage(sys.argv[1])
    else: raise SystemExit("usage: prepare.py --verify | --guard PATH | NEW_STAGE")
