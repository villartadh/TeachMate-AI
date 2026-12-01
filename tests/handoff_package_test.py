"""Handoff contracts: exact Git provenance, separate archives and tamper rejection."""
import importlib.util
import json
from pathlib import Path
import subprocess
import tempfile
import unittest
import zipfile

ROOT = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location("package_handoff", ROOT / "scripts/package_handoff.py")
h = importlib.util.module_from_spec(spec)
spec.loader.exec_module(h)


class HandoffTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name) / "root"
        self.root.mkdir()
        self.git("init", "-q")
        self.git("config", "user.email", "test@example.invalid")
        self.git("config", "user.name", "Test")
        (self.root / "VERSION").write_text("0.1.0-alpha.11\n")
        (self.root / "tracked.txt").write_text("pinned source")
        support = self.root / "docs/evidence/test/support.zip"
        support.parent.mkdir(parents=True)
        support.write_bytes(b"excluded evidence")
        self.git("add", ".")
        self.git("commit", "-qm", "pinned source")
        commit = self.git("rev-parse", "HEAD")
        self.c = {"schemaVersion": 1, "status": "ENGINEERING_PASS_NOT_PROMOTED",
                  "sourceCommit": commit, "sourceTree": self.git("rev-parse", "HEAD^{tree}"),
                  "protectedMain": commit, "version": "0.1.0-alpha.11"}
        # Uncommitted worktree drift and secrets must never enter the source.
        (self.root / "tracked.txt").write_text("uncommitted change")
        (self.root / ".env.local").write_text("synthetic-private")
        self.directory = Path(self.tmp.name) / "candidate"
        self.directory.mkdir()
        for name in h.DOCS:
            p = self.directory / name
            if name.endswith(".docx"):
                with zipfile.ZipFile(p, "w") as z:
                    z.writestr("[Content_Types].xml", "<Types/>")
                    z.writestr("word/document.xml", "<document/>")
            elif name.endswith(".pdf"):
                p.write_bytes(b"%PDF-1.7 synthetic fixture")
            elif name == "candidate.json":
                self.write_candidate()
            else:
                p.write_text("synthetic documentation")
        self.output = Path(self.tmp.name) / "output"

    def git(self, *args):
        return subprocess.check_output(["git", *args], cwd=self.root).decode().strip()

    def write_candidate(self):
        (self.directory / "candidate.json").write_text(json.dumps(self.c))

    def test_exact_blob_inventory_and_deterministic_split(self):
        h.build(self.root, self.directory, self.output)
        second = self.output.with_name("second")
        h.build(self.root, self.directory, second)
        for p in self.output.iterdir():
            self.assertEqual(p.read_bytes(), (second / p.name).read_bytes())
        source, handoff = h.archive_names(self.c)
        with zipfile.ZipFile(self.output / source) as z:
            self.assertEqual(z.namelist(), ["VERSION", "tracked.txt"])
            self.assertEqual(z.read("tracked.txt"), b"pinned source")
        with zipfile.ZipFile(self.output / handoff) as z:
            m = json.loads(z.read("handoff-manifest.json"))
            self.assertEqual(m["sourceArchive"]["excludedSupportArchives"],
                             ["docs/evidence/test/support.zip"])
            self.assertEqual(len(m["sourceArchive"]["files"]), 2)
            self.assertEqual(set(z.namelist()), set(h.DOCS) | {"handoff-manifest.json"})
        with self.assertRaises(FileExistsError):
            h.build(self.root, self.directory, self.output)

    def test_tamper_even_with_rewritten_sidecar(self):
        h.build(self.root, self.directory, self.output)
        source, _ = h.archive_names(self.c)
        changed = h.archive_bytes({"VERSION": (b"wrong", 0o100644),
                                   "tracked.txt": (b"pinned source", 0o100644)})
        (self.output / source).write_bytes(changed)
        (self.output / (source + ".sha256")).write_bytes(h.sidecar(source, changed))
        with self.assertRaisesRegex(ValueError, "content or metadata mismatch"):
            h.verify(self.root, self.directory, self.output)

    def test_invalid_sidecar_and_missing_documents(self):
        h.build(self.root, self.directory, self.output)
        _, handoff = h.archive_names(self.c)
        (self.output / (handoff + ".sha256")).write_bytes(b"wrong")
        with self.assertRaisesRegex(ValueError, "Invalid sidecar"):
            h.verify(self.root, self.directory, self.output)
        (self.directory / "TeachMate-AI-Operator-Manual.pdf").unlink()
        with self.assertRaisesRegex(ValueError, "Missing regular"):
            h.build(self.root, self.directory, self.output.with_name("other"))

    def test_invalid_candidate_identity(self):
        self.c["sourceTree"] = "0" * 40
        self.write_candidate()
        with self.assertRaisesRegex(ValueError, "tree mismatch"):
            h.build(self.root, self.directory, self.output)

    def test_unsafe_paths_and_tracked_secret(self):
        for name in ("", ".", "/absolute", "../escape", "a/../escape", "a//b",
                     "a\\b", "C:relative", ".git/config", "x/.env.local", "node_modules/x"):
            with self.subTest(name=name), self.assertRaises(ValueError):
                h.safe_name(name)
        self.git("add", ".env.local")
        self.git("commit", "-qm", "synthetic tracked secret")
        self.c["sourceCommit"] = self.git("rev-parse", "HEAD")
        self.c["sourceTree"] = self.git("rev-parse", "HEAD^{tree}")
        self.write_candidate()
        with self.assertRaisesRegex(ValueError, "Unsafe archive path"):
            h.build(self.root, self.directory, self.output)


if __name__ == "__main__":
    unittest.main()
