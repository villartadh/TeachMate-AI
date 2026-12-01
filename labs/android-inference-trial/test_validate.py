import unittest
from validate import parse, cancel, SHA

GOOD = f"RESULT synthetic_only=true case=english model_sha256={SHA} verify_ms=321 load_ms=222 first_token_ms=100 generation_ms=550 tokens=8 eog=true mem_available_before_kib=2000000 peak_rss_kib=825000 output_hex=3020646567726565732043656c73697573"
class EvidenceTests(unittest.TestCase):
    def test_good(self):
        self.assertEqual(parse(GOOD, "english")["output"], "0 degrees Celsius")
    def test_wrong_identity(self):
        for value in (GOOD.replace(SHA, "0"*64), GOOD.replace("case=english","case=filipino"), GOOD+" case=english"):
            with self.assertRaises(ValueError):
                parse(value, "english")
    def test_bad_bounds(self):
        for value in (GOOD.replace("tokens=8","tokens=0"), GOOD.replace("tokens=8","tokens=49"), GOOD.replace("first_token_ms=100","first_token_ms=900"), GOOD.replace("mem_available_before_kib=2000000","mem_available_before_kib=1000"), GOOD.replace("generation_ms=550","generation_ms=181000")):
            with self.assertRaises(ValueError):
                parse(value, "english")
    def test_bad_text(self):
        for raw in ("0", "ff", "00", "20", ""):
            with self.assertRaises(ValueError):
                parse(GOOD.split("output_hex=")[0]+"output_hex="+raw, "english")
    def test_multiple(self):
        with self.assertRaises(ValueError):
            parse(GOOD+"\n"+GOOD, "english")
    def test_cancel(self):
        cancel("REFUSED: Cancelled\nexit_code=130\n")
        for value in ("exit_code=0", "exit_code=130", "REFUSED: Cancelled\nexit_code=143", GOOD+"\nREFUSED: Cancelled\nexit_code=130"):
            with self.assertRaises(ValueError):
                cancel(value)

if __name__ == "__main__":
    unittest.main()
