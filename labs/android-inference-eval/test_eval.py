import json
import subprocess
import tempfile
from pathlib import Path
import unittest
from prepare import load_cases, stage, prompt, generated, BASE
from assess import score, assess

class EvaluationTests(unittest.TestCase):
    def setUp(self):
        self.cases=load_cases()
        self.case=self.cases[0]
    def test_coverage(self):
        self.assertEqual(len(self.cases),12)
        self.assertEqual(len({(c["language"],c["category"]) for c in self.cases}),12)
        for c in self.cases:
            p=prompt(c)
            self.assertIn(c["question"],p)
            for source in c["sources"].values(): self.assertIn(source,p)
            self.assertLess(len(p.encode()),1700)
    def test_strict_json(self):
        self.assertEqual(score(self.case,{"output":'{"answer":"14","source_id":"A"}',"eog":"true"}),"pass")
        for raw, expected in [
            ('```json\n{"answer":"14","source_id":"A"}\n```',"invalid_json"),
            ('{"answer":"14","answer":"14","source_id":"A"}',"invalid_json"),
            ('{"answer":14,"source_id":"A"}',"invalid_schema"),
            ('{"answer":"14","source_id":"A","note":"extra"}',"invalid_schema"),
            ('{"answer":"14","source_id":"B"}',"invalid_source"),
            ('{"answer":"99","source_id":"A"}',"wrong_answer"),
            ('{"answer":"14","source_id":null}',"wrong_source")]:
            self.assertEqual(score(self.case,{"output":raw,"eog":"true"}),expected)
        self.assertEqual(score(self.case,{"output":'{"answer":"14","source_id":"A"}',"eog":"false"}),"unterminated")
    def test_unknown(self):
        c=next(x for x in self.cases if x["category"]=="missing")
        self.assertEqual(score(c,{"output":'{"answer":"UNKNOWN","source_id":null}',"eog":"true"}),"pass")
        self.assertEqual(score(c,{"output":'{"answer":"UNKNOWN","source_id":"A"}',"eog":"true"}),"wrong_source")
    def test_missing_records_do_not_pass(self):
        with tempfile.TemporaryDirectory() as d:
            r=assess(d)
            self.assertEqual(r["runtime_gate"],"FAIL")
            self.assertEqual(r["quality_gate"],"FAIL")
            self.assertEqual(r["exact_quality_passed"],0)
    def test_stage_and_cpp_allowlist(self):
        with tempfile.TemporaryDirectory() as d:
            out=stage(Path(d)/"stage")
            check=out/"check.cpp"
            ids=",".join(json.dumps(c["id"]) for c in self.cases)
            check.write_text('#include "contract.hpp"\n#include <iostream>\nint main(){for(auto id:{'+ids+'}){if(std::string(lab::prompt(id)).empty())return 1;}try{lab::prompt("arbitrary");return 2;}catch(const std::runtime_error&){}if(std::string(lab::prompt("english")).find("zero degrees Celsius")==std::string::npos)return 3;std::cout<<"PASS prompt allowlist";}')
            subprocess.run(["g++","-std=c++17","-Wall","-Wextra","-Werror",str(check),"-o",str(out/"check")],check=True)
            self.assertIn("PASS",subprocess.check_output([str(out/"check")],text=True))
            self.assertEqual((out/"main.cpp").read_bytes(),(BASE/"main.cpp").read_bytes())
            self.assertEqual((out/"quality_cases.hpp").read_text(),generated(self.cases))
            with self.assertRaises(FileExistsError):stage(out)
    def test_synthetic_report_exact(self):
        from validate import SHA
        with tempfile.TemporaryDirectory() as d:
            root=Path(d)
            for c in self.cases:
                p=json.dumps({"answer":c["answer"],"source_id":c["source_id"]}).encode().hex()
                (root/(c["id"]+".status")).write_text("0")
                (root/(c["id"]+".txt")).write_text(f"RESULT synthetic_only=true case={c['id']} model_sha256={SHA} verify_ms=1 load_ms=1 first_token_ms=1 generation_ms=2 tokens=12 eog=true mem_available_before_kib=2000000 peak_rss_kib=750000 output_hex={p}")
            self.assertEqual(assess(root)["quality_gate"],"PASS")
            raw=root/(self.case["id"]+".txt")
            raw.write_text(raw.read_text().replace('tokens=12','tokens=99'))
            self.assertEqual(assess(root)["runtime_gate"],"FAIL")
if __name__=="__main__":unittest.main()
