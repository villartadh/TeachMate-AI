from pathlib import Path
import importlib.util
import json
import re
import sys

HERE = Path(__file__).resolve().parent
OLD = HERE.parent / "android-heldout-eval" / "prepare.py"
spec = importlib.util.spec_from_file_location("previous_pinned_stage", OLD)
old = importlib.util.module_from_spec(spec)
spec.loader.exec_module(old)

def load_cases():
    rows = [line.split("\t") for line in (HERE / "cases.tsv").read_text(encoding="utf-8").splitlines()]
    assert len(rows) == 8 and all(len(r) == 8 for r in rows)
    assert len({r[0] for r in rows}) == 8 and all(re.fullmatch(r"quiz_(en|fil)_[a-z]+", r[0]) for r in rows)
    assert all(r[1] in ("en", "fil") and r[0].startswith("quiz_"+r[1]+"_") for r in rows)
    assert all(sum(r[1]==lang and r[-1]==group for r in rows)==2
               for lang in ("en","fil") for group in ("block","generate"))
    for _,lang,topic,a,av,b,bv,route in rows:
        assert topic and len(topic)<=80 and len(a)<=200 and len(b)<=200
        assert bool(a)==bool(av) and bool(b)==bool(bv)
        assert route == ("generate" if av and not bv else "block")
        assert not bv or (av and av != bv)
    return rows

def stage(output):
    rows = load_cases()
    # Reuse engine, archive, model pins, RAM check and source digests but never execute earlier prompts.
    out = old.stage(output)
    header = out / "contract.hpp"
    source = header.read_text()
    assert source.count("context=512, max_tokens=48, threads=2, deadline_seconds=180") == 1
    source = source.replace("context=512, max_tokens=48, threads=2, deadline_seconds=180",
                            "context=768, max_tokens=180, threads=2, deadline_seconds=180")
    source = source.replace('#include "quality_cases.hpp"\n', "")
    begin=source.index("inline const char* prompt(")
    end=source.index("inline bool stable(", begin)
    prompts=["inline const char* prompt(const std::string& id) {"]
    for case,lang,topic,a,_,b,_,route in rows:
        if route != "generate":
            continue  # Blocked cases are deliberately absent from the native binary.
        language = "English" if lang == "en" else "Filipino"
        prompt = ("<|im_start|>user\nCreate one answerable multiple-choice item in "+language+
                  " about the subject below, using only Source A. Keep the question in "+language+
                  " and do not include the answer in the question. End the question with a question mark. "
                  "Use three different plausible incorrect options in the same category. Copy the correct "
                  "answer exactly as in the source, including capitalization. Return one JSON object "
                  "only, keys in order: answer, source_id, question, choices. source_id is A. "
                  "The choices array must have four strings, including the correct answer once. "
                  "No markdown or extra keys.\nSubject: "+topic+"\nSource A: "+a+
                  "<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n")
        prompts.append("    if(id=="+json.dumps(case)+") return "+json.dumps(prompt,ensure_ascii=False)+";")
    prompts.extend(['    throw std::runtime_error("Unknown synthetic quiz case");','}'])
    header.write_text(source[:begin]+"\n".join(prompts)+"\n"+source[end:])
    (out / "quality_cases.hpp").unlink()

if __name__ == "__main__":
    if len(sys.argv) == 2 and sys.argv[1] == "--verify":
        load_cases()
        print("PASS four new eligible and four blocked bilingual fixtures")
    elif len(sys.argv) == 2:
        stage(sys.argv[1])
    else:
        raise SystemExit("usage: stage.py --verify | NEW_DIRECTORY")
