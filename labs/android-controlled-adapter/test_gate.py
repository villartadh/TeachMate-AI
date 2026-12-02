import sys
import unittest
from adapter import frozen_gate
from unittest.mock import patch
from adapter import execute_research,Refused

class GateTests(unittest.TestCase):
    def test_real_gate(self):
        gate=frozen_gate(sys.argv[1])
        self.assertEqual(gate("held_en_conflict",None),"TEACHER_RESOLVE_CONFLICT")
        self.assertEqual(gate("held_fil_missing",None),"TEACHER_ADD_EVIDENCE")
        self.assertEqual(gate("held_en_literal",None),"GROUNDED_FOR_EVALUATION")
        self.assertEqual(gate("held_en_literal",'{"answer":"wrong","source_id":"S1"}'),"REJECT")
        self.assertEqual(gate("held_en_literal",'{"answer":"28","source_id":"A"}'),"PRIVATE_PROPOSAL")
        self.assertEqual(gate("held_fil_literal",'{"answer":"kahel","source_id":"A"}'),"PRIVATE_PROPOSAL")
        with self.assertRaises(Refused):gate("held_en_nonexistent",None)
        with patch("adapter._capture") as capture:
            self.assertEqual(execute_research("held_en_conflict","adb",gate,lambda:False,lambda:True)["state"],"TEACHER_RESOLVE_CONFLICT")
            capture.assert_not_called()

if __name__=="__main__":unittest.main(argv=[sys.argv[0]])
