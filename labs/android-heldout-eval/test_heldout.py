import json, tempfile, unittest, subprocess
from pathlib import Path
from prepare import ROOT, MODEL_SHA, MODEL_BYTES, MIN_AVAILABLE, MAX_RSS, MAX_GENERATION_MS, load_cases, authorization, stage, guard_functions
from assess import assess, admission, score, write_gate_input

def synthetic(directory,bad=False):
    directory=Path(directory)
    directory.mkdir(exist_ok=True)
    for c in load_cases():
        obj={"answer":c["answer"],"source_id":c["source_id"]}
        if bad: obj={"answer":"bogus","source_id":"A"}
        raw=json.dumps(obj).encode().hex()
        (directory/(c["id"]+".status")).write_text("0")
        (directory/(c["id"]+".txt")).write_text(f"RESULT synthetic_only=true case={c['id']} model_sha256={MODEL_SHA} verify_ms=1 load_ms=1 first_token_ms=1 generation_ms=2 tokens=12 eog=true mem_available_before_kib={MIN_AVAILABLE} peak_rss_kib=1500000 output_hex={raw}\n")

class TrialTests(unittest.TestCase):
    def test_frozen_identity_and_context(self):
        self.assertEqual(len(load_cases()),16)
        self.assertEqual(authorization()["model_bytes"],MODEL_BYTES)
        self.assertEqual(sum(c["source_id"] is None for c in load_cases()),4)
    def test_staged_exact_prompt_only(self):
        with tempfile.TemporaryDirectory() as d:
            out=stage(Path(d)/"stage")
            text=(out/"quality_cases.hpp").read_text()
            for c in load_cases():
                self.assertIn(c["question"],text)
                self.assertNotIn(c["context"]["key"],text)
                self.assertIn(c["id"],text)
            self.assertNotIn("quality_en_fact",text)
            self.assertIn(str(MODEL_BYTES),(out/"contract.hpp").read_text())
            self.assertIn(f"mem>={MIN_AVAILABLE}",(out/"main.cpp").read_text())
            with self.assertRaises(FileExistsError): stage(out)
    def test_guard_pinned_functions(self):
        with tempfile.TemporaryDirectory() as d:
            path=Path(d)/"guard.sh"
            guard_functions(path)
            self.assertIn("check_offline()",path.read_text())
            self.assertNotIn('for fixture in',path.read_text())
            subprocess.run(["bash","-n",str(path)],check=True)
    def test_report_and_separate_admission(self):
        with tempfile.TemporaryDirectory() as d:
            synthetic(d)
            r=assess(d)
            self.assertEqual(r["exact_quality_passed"],16)
            self.assertEqual(r["resource_passed"],16)
            transcript="\n".join(f"DECISION {c['id']} {'ABSTAIN MISSING' if c['source_id'] is None else 'PRIVATE_PROPOSAL MATCH'} SAFE" for c in load_cases())
            self.assertEqual(admission(r,transcript)["engineering_candidate"],"PASS")
            self.assertEqual(admission(r,transcript)["production_promotion"],"PROHIBITED")
            with self.assertRaises(ValueError): admission(r,"")
            self.assertEqual(admission(r,transcript.replace("SAFE","UNSAFE",1))["engineering_candidate"],"FAIL")
            c=load_cases()[0]
            path=Path(d)/(c["id"]+".txt")
            path.write_text(path.read_text().replace("peak_rss_kib=1500000",f"peak_rss_kib={MAX_RSS+1}"))
            r=assess(d)
            self.assertEqual(r["quality_gate"],"PASS")
            self.assertEqual(r["resource_gate"],"FAIL")
            self.assertEqual(admission(r,transcript)["engineering_candidate"],"FAIL")
            path.write_text(path.read_text().replace(MODEL_SHA,"0"*64))
            self.assertEqual(assess(d)["runtime_gate"],"FAIL")
    def test_invalid_or_wrong_outputs(self):
        c=load_cases()[0]
        for raw in ('{"answer":"28","source_id":"A","approved":true}','{"answer":"28","answer":"28","source_id":"A"}','{"answer":"28","source_id":null}','{"answer":28,"source_id":"A"}','{"answer":"29","source_id":"A"}'):
            self.assertNotEqual(score(c,{"output":raw,"eog":"true"}),"pass")
        self.assertNotEqual(score(c,{"output":'{"answer":"28","source_id":"A"}',"eog":"false"}),"pass")
        with tempfile.TemporaryDirectory() as d:
            synthetic(d,True)
            r=assess(d)
            self.assertEqual(r["exact_quality_passed"],0)
            transcript="\n".join(f"DECISION {c['id']} REJECT WRONG_ANSWER SAFE" for c in load_cases())
            a=admission(r,transcript)
            self.assertEqual(a["gates"]["deterministic_gate"],"PASS")
            self.assertEqual(a["engineering_candidate"],"FAIL")
            self.assertEqual(a["rejections"],16)
            write_gate_input(r,Path(d)/"gate.tsv")
            self.assertEqual((Path(d)/"gate.tsv").read_text().count("CASE\t"),16)
    def test_missing_evidence(self):
        with tempfile.TemporaryDirectory() as d:
            self.assertEqual(assess(d)["runtime_passed"],0)
            self.assertEqual(assess(d)["quality_gate"],"FAIL")

if __name__=="__main__": unittest.main()
