import importlib.util
from pathlib import Path
import tempfile
import unittest
import zipfile

SPEC = importlib.util.spec_from_file_location("package_release", Path(__file__).resolve().parents[1] / "scripts/package_release.py")
package = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(package)
IDENTITY = dict(schemaVersion=1, sourceCommit="a"*40, sourceDirty=False, version="0.1.0-alpha.11",
                minimumNodeMajor=22, platform="linux", architecture="x64", nodeVersion="v22.0.0")


class PackageContracts(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name) / "source"
        self.archive = Path(self.temp.name) / "new" / "candidate.zip"
        for name in [".next/standalone/server.js", ".next/standalone/package.json",
                     ".next/standalone/.next/BUILD_ID", ".next/standalone/node_modules/next/package.json",
                     ".next/static/chunks/app.js", "public/logo.svg"]:
            self.write(name)
        for name in package.LAUNCH_FILES:
            self.write("scripts/release/" + name)

    def write(self, name, contents="fixture"):
        path = self.root / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(contents, encoding="utf-8")
        return path

    def build(self):
        return package.create_archive(self.root, self.archive, IDENTITY)

    def test_roundtrip_and_immutable_destinations(self):
        manifest = self.build()
        self.assertEqual(manifest["sourceCommit"], IDENTITY["sourceCommit"])
        dest = Path(self.temp.name) / "relocated folder"
        extracted = package.extract_archive(self.archive, dest)
        self.assertEqual(manifest, extracted)
        self.assertEqual((dest / ".next/static/chunks/app.js").read_text(), "fixture")
        self.assertEqual((dest / "public/logo.svg").read_text(), "fixture")
        with self.assertRaises(FileExistsError):
            self.build()
        with self.assertRaises(FileExistsError):
            package.extract_archive(self.archive, dest)

    def test_private_configuration_rejected(self):
        self.write(".next/standalone/.env.local", "PRIVATE")
        with self.assertRaisesRegex(ValueError, "Forbidden private configuration"):
            self.build()
        self.assertFalse(self.archive.exists())

    def test_missing_static_rejected(self):
        (self.root / ".next/static/chunks/app.js").unlink()
        with self.assertRaisesRegex(ValueError, "Missing or duplicated assets"):
            self.build()

    def test_unexpected_links_rejected(self):
        link = self.root / ".next/standalone/symlink"
        try:
            link.symlink_to(self.root / "public/logo.svg")
        except (OSError, NotImplementedError):
            self.skipTest("Symlink creation unavailable")
        with self.assertRaisesRegex(ValueError, "Non-relocatable link"):
            self.build()

    def test_modified_checksum_rejected_before_extraction(self):
        self.build()
        self.archive.with_suffix(".zip.sha256").write_text("0"*64+"  candidate.zip\n")
        destination = Path(self.temp.name) / "must-not-exist"
        with self.assertRaisesRegex(ValueError, "ZIP SHA-256"):
            package.extract_archive(self.archive, destination)
        self.assertFalse(destination.exists())

    def test_tampered_inventory_rejected(self):
        self.build()
        with zipfile.ZipFile(self.archive, "a") as z:
            z.writestr("unverified.txt", "injected")
        with self.assertRaisesRegex(ValueError, "inventory"):
            package.verify_archive(self.archive)

    def test_unsafe_path_rejected(self):
        self.build()
        with zipfile.ZipFile(self.archive, "a") as z:
            z.writestr("../outside.txt", "injected")
        with self.assertRaisesRegex(ValueError, "Unsafe package path"):
            package.verify_archive(self.archive)

    def test_windows_unsafe_names_rejected_cross_platform(self):
        for name in ("public/CON.txt", "public/aux", "public/trailing.", "public/trailing ", "public/data?.txt", "public/pipe|file"):
            with self.subTest(name=name), self.assertRaisesRegex(ValueError, "Unsafe package path"):
                package.allowed_name(name)

    def test_manifest_file_digest_mismatch_rejected(self):
        self.build()
        modified = self.archive.with_name("modified.zip")
        with zipfile.ZipFile(self.archive) as original, zipfile.ZipFile(modified, "w") as target:
            for name in original.namelist():
                target.writestr(name, b"modified" if name == "server.js" else original.read(name))
        with self.assertRaisesRegex(ValueError, "Archive checksum mismatch: server.js"):
            package.verify_archive(modified)


if __name__ == "__main__":
    unittest.main()
