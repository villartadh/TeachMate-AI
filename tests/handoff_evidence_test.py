"""Test that handoff evidence rejects an unrelated run, missing steps and wrong artifacts."""
import copy
import importlib.util
import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location("verify_candidate_ci", ROOT / "scripts/verify_candidate_ci.py")
v = importlib.util.module_from_spec(spec)
spec.loader.exec_module(v)


class EvidenceTest(unittest.TestCase):
    def setUp(self):
        self.c = json.loads((ROOT / "docs/releases/candidate-898e2f3/candidate.json").read_text())
        self.repo, self.sha, self.run_id = self.c["repository"], self.c["sourceCommit"], self.c["runId"]
        self.run = {"id": self.run_id, "head_sha": self.sha, "status": "completed",
                    "conclusion": "success", "path": ".github/workflows/engineering.yml"}
        self.jobs, self.artifacts = [], []
        for platform, job in (("linux", "engineering"), ("windows", "windows-package")):
            r = self.c[platform]
            steps = [{"name": f"Preserve verified {platform.capitalize()} candidate", "conclusion": "success"}]
            if platform == "linux":
                steps.append({"name": self.c["crossVersion"]["evidenceStep"], "conclusion": "success"})
            self.jobs.append({"id": r["jobId"], "name": job, "status": "completed", "conclusion": "success",
                              "run_id": self.run_id, "steps": steps})
            self.artifacts.append({"id": r["artifactId"], "name": f"TeachMate-AI-{platform}-x64-{self.sha}",
                                   "digest": "sha256:" + r["artifactSha256"], "expired": False, "size_in_bytes": 50,
                                   "workflow_run": {"id": self.run_id, "head_sha": self.sha}})

    def validate(self):
        v.verify(self.c, self.repo, self.run, self.jobs, self.artifacts)

    def test_matching_evidence(self):
        self.validate()

    def test_wrong_run(self):
        for key, val in (("head_sha", "0"*40), ("status", "in_progress"), ("conclusion", "failure"),
                         ("path", ".github/workflows/other.yml"), ("id", 1)):
            with self.subTest(key=key):
                original = self.run[key]
                self.run[key] = val
                with self.assertRaises(ValueError):
                    self.validate()
                self.run[key] = original

    def test_missing_or_failing_job_and_required_step(self):
        original = copy.deepcopy(self.jobs)
        self.jobs[0]["steps"][1]["conclusion"] = "skipped"
        with self.assertRaisesRegex(ValueError, "Missing successful step"):
            self.validate()
        self.jobs = copy.deepcopy(original)
        self.jobs[1]["conclusion"] = "failure"
        with self.assertRaisesRegex(ValueError, "did not pass"):
            self.validate()
        self.jobs = original[:1]
        with self.assertRaisesRegex(ValueError, "Missing or duplicate"):
            self.validate()

    def test_wrong_expired_artifact_and_duplicate_id(self):
        original = copy.deepcopy(self.artifacts)
        for key, value in (("expired", True), ("digest", "sha256:" + "0"*64), ("name", "other"), ("size_in_bytes", 0)):
            with self.subTest(key=key):
                self.artifacts = copy.deepcopy(original)
                self.artifacts[0][key] = value
                with self.assertRaisesRegex(ValueError, "artifact identity"):
                    self.validate()
        self.artifacts = original + original[:1]
        with self.assertRaisesRegex(ValueError, "Missing or duplicate"):
            self.validate()

    def test_repository_mismatch(self):
        self.repo = "other/repo"
        with self.assertRaisesRegex(ValueError, "repository mismatch"):
            self.validate()


if __name__ == "__main__":
    unittest.main()
