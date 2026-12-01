"""Mock adb only; no model or real device required."""
import os
from pathlib import Path
import subprocess
import tempfile
import unittest

ROOT=Path(__file__).resolve().parent

class GuardTests(unittest.TestCase):
    def run_guard(self, mode):
        with tempfile.TemporaryDirectory() as tmp:
            tmp=Path(tmp)
            (tmp/"evidence").mkdir()
            adb=tmp/"adb"
            adb.write_text("""#!/bin/bash
set -eu
case "$*" in
  'shell settings get global airplane_mode_on') echo 1 ;;
  'shell settings get global mobile_data') echo 1 ;;
  'shell settings get global wifi_on')
      if [[ "$TEST_MODE" == wifi_on ]]; then echo 1
      elif [[ ! -f "$TEST_STATE" ]]; then touch "$TEST_STATE"; echo 3
      else echo 0; fi ;;
  'shell dumpsys connectivity')
      case "$TEST_MODE" in
        active_default) printf 'Active default network: 100\nCurrent Networks:\n  NetworkAgentInfo...\n\n' ;;
        active_other) printf 'Active default network: none\nCurrent Networks:\n  NetworkAgentInfo...\n\n' ;;
        unknown) printf 'permission denied\n' ;;
        duplicate) printf 'Active default network: none\nActive default network: none\nCurrent Networks:\n\nNext section:\n' ;;
        *) printf 'Active default network: none\n\nCurrent Networks:\n\nNext section:\n' ;;
      esac ;;
  'shell cmd connectivity airplane-mode enable'|'shell svc wifi disable'|'shell svc data disable') ;;
  *) exit 42 ;;
esac
""")
            adb.chmod(0o700)
            sleep=tmp/"sleep"
            sleep.write_text("#!/bin/bash\nexit 0\n")
            sleep.chmod(0o700)
            env=dict(os.environ,PATH=f"{tmp}:{os.environ['PATH']}",TEST_MODE=mode,TEST_STATE=str(tmp/"state"))
            proc=subprocess.run(["bash",str(ROOT/"run-fixtures.sh"),str(tmp/"evidence"),"--guard-only"],env=env,capture_output=True,text=True,timeout=15)
            return proc.returncode,(tmp/"evidence"/"offline-guards.txt").read_text()
    def test_stabilization(self):
        code,log=self.run_guard("transition")
        self.assertEqual(code,0)
        self.assertIn("attempt=1 airplane=1 wifi=3 generic_mobile_data=1 default_network=none current_network_lines=0",log)
        self.assertIn("attempt=2 airplane=1 wifi=0 generic_mobile_data=1 default_network=none current_network_lines=0",log)
    def test_refuse_connected_or_unknown(self):
        for mode in ("wifi_on","active_default","active_other","unknown","duplicate"):
            with self.subTest(mode=mode):
                code,log=self.run_guard(mode)
                self.assertNotEqual(code,0)
                self.assertIn("attempt=6",log)
                self.assertIn("REFUSED",log)
