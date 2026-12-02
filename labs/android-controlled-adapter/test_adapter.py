import sys
import unittest
from unittest.mock import patch
from adapter import *

def transcript(**overrides):
    f=dict(synthetic_only="true",case="held_en_literal",model_sha256=MODEL_SHA,
           verify_ms="1",load_ms="1",first_token_ms="1",generation_ms="2",
           tokens="4",eog="true",mem_available_before_kib="2097152",peak_rss_kib="100",
           output_hex='{"answer":"water","source_id":"S1"}'.encode().hex())
    f.update(overrides)
    return "RESULT "+" ".join(k+"="+v for k,v in f.items())

class Tests(unittest.TestCase):
    def test_actual_process(self):
        from adapter import _capture
        self.assertEqual(_capture([sys.executable,"-c","print('ok')"],lambda:False).strip(),"ok")
        for code,seconds in [("import time;time.sleep(5)",.05),("print('a'*40000)",5),("raise SystemExit(1)",5)]:
            with self.assertRaises(Refused): _capture([sys.executable,"-c",code],lambda:False,seconds)
        with self.assertRaises(Refused): _capture([sys.executable,"-c","print('no')"],lambda:True)
    def test_metrics(self):
        self.assertIn("water",parse(transcript(),"held_en_literal"))
        for fix in [{"eog":"false"},{"tokens":"49"},{"first_token_ms":"20001"},
                    {"generation_ms":"60001"},{"peak_rss_kib":"1835009"},{"mem_available_before_kib":"2097151"},
                    {"model_sha256":"0"*64},{"output_hex":"ff"},{"output_hex":"00"*1025}]:
            with self.assertRaises(Refused):parse(transcript(**fix),"held_en_literal")
        with self.assertRaises(Refused):parse(transcript()+"\n"+transcript(),"held_en_literal")
    @patch("adapter._capture")
    def test_no_generation_for_conflict(self,capture):
        got=execute_research("held_en_conflict","adb",lambda *_:"TEACHER_RESOLVE_CONFLICT",lambda:False,lambda:True)
        self.assertIsNone(got["proposal"]);capture.assert_not_called()
    @patch("adapter._capture",return_value=transcript())
    def test_research_output_not_promoted(self,capture):
        def gate(f,r):return "GROUNDED_FOR_EVALUATION" if r is None else "PRIVATE_PROPOSAL"
        got=execute_research("held_en_literal","adb",gate,lambda:False,lambda:True)
        self.assertEqual(got["state"],"RESEARCH_MATCH");self.assertIsNone(got["proposal"]);self.assertFalse(got["classroom_enabled"])
        with self.assertRaises(Refused):execute_research("held_en_literal","adb",lambda f,r:"GROUNDED_FOR_EVALUATION" if r is None else "REJECT",lambda:False,lambda:True)

if __name__=="__main__":unittest.main()
