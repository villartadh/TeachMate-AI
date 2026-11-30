#!/usr/bin/env python3
"""Package and independently verify a pinned TeachMate engineering handoff."""
import argparse
import hashlib
import io
import json
from pathlib import Path, PurePosixPath
import re
import subprocess
import zipfile

ROOT = Path(__file__).resolve().parents[1]
DOCS = (
    "README.md", "acceptance-checklist.md", "candidate.json",
    "TeachMate-AI-Operator-Manual.docx", "TeachMate-AI-Operator-Manual.pdf",
    "TeachMate-AI-Engineering-Report.docx", "TeachMate-AI-Engineering-Report.pdf",
)
EXCLUDED = re.compile(r"docs/evidence/[^/]+/support\.zip\Z")
FORBIDDEN = {".git", "node_modules", ".next", "__pycache__", ".npmrc", ".netrc", ".ssh"}


def sha(data):
    return hashlib.sha256(data).hexdigest()


def git(root, *args):
    return subprocess.check_output(["git", *args], cwd=root)


def safe_name(name):
    p = PurePosixPath(name)
    if (not name or name == "." or p.is_absolute() or p.as_posix() != name
            or "\\" in name or ":" in name or any(ord(c) < 32 for c in name)
            or any(x in (".", "..") or x.casefold() in FORBIDDEN
                   or x.casefold().startswith(".env") for x in p.parts)):
        raise ValueError(f"Unsafe archive path: {name!r}")
    return name


def candidate_identity(root, directory):
    c = json.loads((directory / "candidate.json").read_text(encoding="utf-8"))
    if c["schemaVersion"] != 1 or c["status"] != "ENGINEERING_PASS_NOT_PROMOTED":
        raise ValueError("Candidate must be an engineering-pass, unpromoted v1 record")
    for field in ("sourceCommit", "sourceTree", "protectedMain"):
        if not re.fullmatch(r"[0-9a-f]{40}", c[field]):
            raise ValueError(f"Invalid candidate {field}")
    if not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+(?:-[0-9A-Za-z.-]+)?", c["version"]):
        raise ValueError("Invalid candidate version")
    commit = c["sourceCommit"]
    if git(root, "rev-parse", commit + "^{commit}").decode().strip() != commit:
        raise ValueError("Candidate commit mismatch")
    if git(root, "rev-parse", commit + "^{tree}").decode().strip() != c["sourceTree"]:
        raise ValueError("Candidate tree mismatch")
    if git(root, "show", commit + ":VERSION").decode().strip() != c["version"]:
        raise ValueError("Candidate version mismatch")
    git(root, "merge-base", "--is-ancestor", c["protectedMain"], commit)
    git(root, "merge-base", "--is-ancestor", commit, "HEAD")
    return c


def source_files(root, c):
    files, excluded, inventory, seen = {}, [], [], set()
    for entry in git(root, "ls-tree", "-r", "-z", c["sourceCommit"]).split(b"\0"):
        if not entry:
            continue
        meta, raw = entry.split(b"\t", 1)
        mode, kind, oid = meta.decode().split()
        name = safe_name(raw.decode("utf-8"))
        if name.casefold() in seen or kind != "blob" or mode not in ("100644", "100755"):
            raise ValueError(f"Unsupported or duplicate Git entry: {name}")
        seen.add(name.casefold())
        if EXCLUDED.fullmatch(name):
            excluded.append(name)
            continue
        data = git(root, "cat-file", "blob", oid)
        blob = hashlib.sha1(f"blob {len(data)}\0".encode() + data).hexdigest()
        if blob != oid:
            raise ValueError(f"Git blob mismatch: {name}")
        files[name] = (data, int(mode, 8))
        inventory.append({"path": name, "size": len(data), "sha256": sha(data),
                          "gitBlob": oid, "mode": mode})
    return files, sorted(inventory, key=lambda x: x["path"]), sorted(excluded)


def handoff_files(directory):
    files = {}
    for name in DOCS:
        p = directory / name
        if p.is_symlink() or not p.is_file():
            raise ValueError(f"Missing regular handoff file: {name}")
        data = p.read_bytes()
        if not data:
            raise ValueError(f"Empty handoff file: {name}")
        if name.endswith(".pdf") and not data.startswith(b"%PDF-"):
            raise ValueError(f"Invalid PDF: {name}")
        if name.endswith(".docx"):
            with zipfile.ZipFile(io.BytesIO(data)) as z:
                if z.testzip() or not {"[Content_Types].xml", "word/document.xml"} <= set(z.namelist()):
                    raise ValueError(f"Invalid DOCX: {name}")
        files[name] = (data, 0o100644)
    return files


def archive_bytes(files):
    out = io.BytesIO()
    with zipfile.ZipFile(out, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as z:
        for name, (data, mode) in sorted(files.items()):
            info = zipfile.ZipInfo(safe_name(name), (1980, 1, 1, 0, 0, 0))
            info.create_system = 3
            info.external_attr = mode << 16
            z.writestr(info, data, compress_type=zipfile.ZIP_DEFLATED, compresslevel=6)
    return out.getvalue()


def archive_names(c):
    stem = f"TeachMate-AI-{c['version']}-{c['sourceCommit'][:7]}"
    return stem + "-source.zip", stem + "-handoff.zip"


def sidecar(name, data):
    return f"{sha(data)}  {name}\n".encode("ascii")


def manifest(c, source_name, source_data, inventory, excluded, docs):
    m = {
        "schemaVersion": 1,
        "candidate": c,
        "sourceArchive": {"name": source_name, "sha256": sha(source_data),
                          "files": inventory, "excludedSupportArchives": excluded},
        "handoffFiles": [{"path": name, "size": len(data), "sha256": sha(data)}
                         for name, (data, _) in sorted(docs.items())],
    }
    return (json.dumps(m, indent=2, ensure_ascii=False, sort_keys=True) + "\n").encode("utf-8")


def assert_archive(data, expected):
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        if z.namelist() != sorted(expected) or z.testzip() is not None:
            raise ValueError("Unexpected archive inventory or CRC")
        for item in z.infolist():
            name = safe_name(item.filename)
            payload, mode = expected[name]
            if (item.external_attr >> 16 != mode or item.date_time != (1980, 1, 1, 0, 0, 0)
                    or item.file_size != len(payload) or sha(z.read(item)) != sha(payload)):
                raise ValueError(f"Archive content or metadata mismatch: {name}")


def prepare(root, directory):
    c = candidate_identity(root, directory)
    files, inventory, excluded = source_files(root, c)
    source_name, handoff_name = archive_names(c)
    return c, files, inventory, excluded, source_name, handoff_name, handoff_files(directory)


def build(root, directory, output):
    c, files, inventory, excluded, source_name, handoff_name, docs = prepare(root, directory)
    source = archive_bytes(files)
    docs["handoff-manifest.json"] = (manifest(c, source_name, source, inventory, excluded, docs), 0o100644)
    handoff = archive_bytes(docs)
    output.mkdir(parents=True, exist_ok=False)
    for name, data in ((source_name, source), (handoff_name, handoff)):
        (output / name).write_bytes(data)
        (output / (name + ".sha256")).write_bytes(sidecar(name, data))
    verify(root, directory, output)


def verify(root, directory, output):
    c, files, inventory, excluded, source_name, handoff_name, docs = prepare(root, directory)
    expected = {source_name, handoff_name, source_name + ".sha256", handoff_name + ".sha256"}
    if {p.name for p in output.iterdir()} != expected:
        raise ValueError("Unexpected output inventory")
    source = (output / source_name).read_bytes()
    handoff = (output / handoff_name).read_bytes()
    for name, data in ((source_name, source), (handoff_name, handoff)):
        if (output / (name + ".sha256")).read_bytes() != sidecar(name, data):
            raise ValueError(f"Invalid sidecar: {name}")
    assert_archive(source, files)
    docs["handoff-manifest.json"] = (manifest(c, source_name, source, inventory, excluded, docs), 0o100644)
    assert_archive(handoff, docs)
    print(f"PASS {source_name}: {len(files)} exact Git files, {len(excluded)} support ZIPs excluded, SHA-256 {sha(source)}")
    print(f"PASS {handoff_name}: {len(docs)} files, SHA-256 {sha(handoff)}")


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("action", choices=("build", "verify"))
    p.add_argument("--candidate", required=True, type=Path)
    p.add_argument("--output", required=True, type=Path)
    a = p.parse_args()
    try:
        (build if a.action == "build" else verify)(ROOT, a.candidate, a.output)
    except (OSError, ValueError, KeyError, zipfile.BadZipFile, subprocess.CalledProcessError) as exc:
        p.exit(1, f"FAIL: {exc}\n")


if __name__ == "__main__":
    main()
