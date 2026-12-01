import hashlib
import pathlib
import tempfile
import unittest
from physical import safety, pinned, ADB

BAT = "  level: 85\n  temperature: 280\n"
THERM = "Thermal Status: 0\n"
MEM = "MemAvailable:  2000000 kB\n"
DF = "Filesystem 1K-blocks Used Available Use% Mounted on\nx 9000000 100000 8900000 1% /data\n"
class Guards(unittest.TestCase):
    def test_ok(self):
        self.assertEqual(safety(BAT,THERM,MEM,"0","1","0",DF)["storage_free_kib"],8900000)
    def test_refusal(self):
        samples=[(BAT.replace("85","49"),THERM,MEM,"0","1","0",DF),
                 (BAT.replace("280","380"),THERM,MEM,"0","1","0",DF),
                 (BAT,THERM.replace("0","3"),MEM,"0","1","0",DF),
                 (BAT,"unknown",MEM,"0","1","0",DF),
                 (BAT,THERM,MEM.replace("2000000","1024"),"0","1","0",DF),
                 (BAT,THERM,MEM,"1","1","0",DF),
                 (BAT,THERM,MEM,"0","0","0",DF),
                 (BAT,THERM,MEM,"0","1","1",DF),
                 (BAT,THERM,MEM,"0","1","0",DF.replace("8900000","5"))]
        for sample in samples:
            with self.subTest(sample=sample),self.assertRaises(ValueError): safety(*sample)
    def test_pinned(self):
        with tempfile.TemporaryDirectory() as d:
            path=pathlib.Path(d)/"test";path.write_bytes(b"test")
            self.assertEqual(pinned(path,hashlib.sha256(b"test").hexdigest(),4),path.resolve())
            for digest,size in (("0"*64,4),(hashlib.sha256(b"test").hexdigest(),5)):
                with self.assertRaises(ValueError): pinned(path,digest,size)
    def test_serial(self):
        for serial in ("emulator-5554","127.0.0.1:5555","serial;command",""):
            with self.assertRaises(ValueError): ADB("adb",serial)

class Workflow(unittest.TestCase):
    class FakeADB:
        def __init__(self, fail_case=None, fail_cleanup=False):
            self.fail_case, self.fail_cleanup = fail_case,fail_cleanup
            self.events=[]
        def identity(self): return {"abi":"arm64-v8a","api":35,"emulator_flags_clear":True}
        def snapshot(self,storage=False): return safety(BAT,THERM,MEM,"0","1","0",DF if storage else None)
        def shell(self,cmd):
            from physical import MODEL_BYTES,BINARY_SHA
            self.events.append(cmd)
            if "stat -c" in cmd:return str(MODEL_BYTES)
            if "sha256sum" in cmd:return BINARY_SHA+"  /data/lab"
            if "--backend-check" in cmd:return "PASS cpu_backend=true gpu_offload=false rpc=false model_loaded=false"
            if "rmdir" in cmd and self.fail_cleanup: raise ValueError("cleanup failed")
            return ""
        def command(self,*parts,**kwargs):
            from types import SimpleNamespace
            from test_validate import GOOD
            self.events.append(parts)
            if parts[0]=="push": return SimpleNamespace(stdout="",stderr="",returncode=0)
            if "kill -TERM" in parts[1]: return SimpleNamespace(stdout="exit_code=130",stderr="REFUSED: Cancelled",returncode=0)
            case="filipino" if "--synthetic-case filipino" in parts[1] else "english"
            return SimpleNamespace(stdout=GOOD.replace("case=english","case="+case),stderr="",returncode=1 if case==self.fail_case else 0)
    def test_success_and_cleanup(self):
        from physical import run_trial
        import json
        with tempfile.TemporaryDirectory() as d:
            out=pathlib.Path(d)/"evidence"
            adb=self.FakeADB()
            run_trial(adb,"test-binary","test-model",out)
            self.assertTrue(json.loads((out/"report.json").read_text())["staged_copies_removed"])
            self.assertIn("rmdir",adb.events[-1])
    def test_failure_no_pass_and_cleanup(self):
        from physical import run_trial
        for kwargs in ({"fail_case":"english"},{"fail_cleanup":True}):
            with tempfile.TemporaryDirectory() as d:
                adb=self.FakeADB(**kwargs)
                out=pathlib.Path(d)/"evidence"
                with self.assertRaises(ValueError):run_trial(adb,"test-binary","test-model",out)
                self.assertFalse((out/"report.json").exists())
                self.assertIn("rmdir",adb.events[-1])

if __name__=="__main__": unittest.main()
