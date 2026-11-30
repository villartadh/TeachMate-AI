"""Build and validate a relocatable, platform-specific TeachMate candidate ZIP."""
import argparse
import hashlib
import json
import os
import re
from pathlib import Path, PurePosixPath
import shutil
import stat
import subprocess
import zipfile

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = "package-manifest.json"
LAUNCH_FILES = ("start.cjs", "verify.cjs", "START-TEACHMATE.cmd", "VERIFY-TEACHMATE.cmd", "start-teachmate.sh", "START-HERE.txt")


def digest(stream):
    result = hashlib.sha256()
    size = 0
    while chunk := stream.read(1024 * 1024):
        result.update(chunk)
        size += len(chunk)
    return {"sha256": result.hexdigest(), "size": size}


def allowed_name(name):
    path = PurePosixPath(name)
    if (path.is_absolute() or not path.parts or name != path.as_posix() or
            any(p in ("", ".", "..") or ":" in p or "\\" in p for p in path.parts)):
        raise ValueError(f"Unsafe package path: {name}")
    for part in path.parts:
        # Apply portable Windows path restrictions on every platform.
        if (re.search(r'[<>:"\\|?*\x00-\x1f\x7f]', part) or part.endswith((" ", ".")) or
                re.match(r"^(?:con|prn|aux|nul|com[1-9]|lpt[1-9])(?:\.|$)", part, re.I)):
            raise ValueError(f"Unsafe package path: {name}")
        lower = part.lower()
        if lower.startswith(".env") or lower in (".git", ".npmrc", ".netrc") or lower.endswith((".pem", ".key", ".pfx", ".p12")):
            raise ValueError(f"Forbidden private configuration path: {name}")
    return path


def walk(source, prefix=""):
    """Trace output must contain regular files, not machine-specific links."""
    if not source.is_dir():
        raise ValueError(f"Required package directory missing: {source.name}")
    for item in sorted(source.iterdir()):
        name = f"{prefix}/{item.name}" if prefix else item.name
        allowed_name(name)
        info = item.lstat()
        reparse = getattr(info, "st_file_attributes", 0) & getattr(stat, "FILE_ATTRIBUTE_REPARSE_POINT", 0)
        if item.is_symlink() or reparse:
            raise ValueError(f"Non-relocatable link in trace: {name}")
        if item.is_dir():
            yield from walk(item, name)
        elif item.is_file():
            yield name, item
        else:
            raise ValueError(f"Non-regular trace file: {name}")


def collect(root):
    files = dict(walk(root / ".next" / "standalone"))
    if not {"server.js", "package.json", ".next/BUILD_ID", "node_modules/next/package.json"} <= files.keys():
        raise ValueError("Standalone trace is missing its server, manifest or build ID")
    for source, prefix in ((root / ".next" / "static", ".next/static"), (root / "public", "public")):
        assets = dict(walk(source, prefix))
        if not assets or files.keys() & assets.keys():
            raise ValueError(f"Missing or duplicated assets: {prefix}")
        files.update(assets)
    for name in LAUNCH_FILES:
        path = root / "scripts" / "release" / name
        if not path.is_file() or path.is_symlink() or name in files:
            raise ValueError(f"Missing or duplicated launcher file: {name}")
        files[name] = path
    if MANIFEST in files:
        raise ValueError("Trace contains a conflicting package manifest")
    return files


def metadata(root):
    node = json.loads(subprocess.check_output(
        ["node", "-p", "JSON.stringify({platform:process.platform,architecture:process.arch,nodeVersion:process.version})"],
        text=True, cwd=root))
    commit = subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=root, text=True).strip()
    dirty = subprocess.run(["git", "diff", "--quiet", "HEAD", "--"], cwd=root).returncode
    if dirty not in (0, 1):
        raise ValueError("Cannot verify source identity")
    if os.environ.get("GITHUB_ACTIONS") == "true" and (dirty or commit != os.environ.get("GITHUB_SHA")):
        raise ValueError("Hosted packaging source does not match its clean CI commit")
    return dict(schemaVersion=1, sourceCommit=commit, sourceDirty=bool(dirty),
                version=(root / "VERSION").read_text().strip(), minimumNodeMajor=22, **node)


def create_archive(root, archive, identity):
    verify_identity(identity)
    files = collect(root)
    archive.parent.mkdir(parents=True, exist_ok=True)
    sidecar = archive.with_suffix(archive.suffix + ".sha256")
    if archive.exists() or sidecar.exists():
        raise FileExistsError("Package or checksum already exists")
    manifest = dict(identity, files={})
    # Never overwrite an existing artifact. Record every byte from the ZIP rather
    # than hashing a source file before a potentially separate read.
    with zipfile.ZipFile(archive, "x", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as z:
        for name, source in sorted(files.items()):
            # ZipFile.write normalizes arcname using the host OS. In Python
            # 3.12 on Windows its in-memory original name can retain backslashes
            # while the stored local header uses slashes. Use explicit portable
            # names and regular-file attributes, then close/reopen before hashing.
            info = zipfile.ZipInfo(name)
            info.compress_type = zipfile.ZIP_DEFLATED
            info.create_system = 3
            info.external_attr = (stat.S_IFREG | 0o644) << 16
            with source.open("rb") as stream, z.open(info, "w", force_zip64=True) as target:
                shutil.copyfileobj(stream, target)
    with zipfile.ZipFile(archive, "a", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as z:
        for name in sorted(files):
            with z.open(name) as stream:
                manifest["files"][name] = digest(stream)
        z.writestr(MANIFEST, json.dumps(manifest, indent=2, sort_keys=True) + "\n")
    verify_archive(archive)
    with archive.open("rb") as stream:
        checksum = digest(stream)["sha256"]
    with sidecar.open("x", encoding="utf-8", newline="\n") as out:
        out.write(f"{checksum}  {archive.name}\n")
    return manifest


def verify_identity(manifest):
    if (manifest.get("schemaVersion") != 1 or
            not re.fullmatch(r"[a-f0-9]{40}", str(manifest.get("sourceCommit", ""))) or
            type(manifest.get("sourceDirty")) is not bool or
            not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+(?:[-+][A-Za-z0-9.-]+)?", str(manifest.get("version", ""))) or
            manifest.get("minimumNodeMajor") != 22 or
            manifest.get("platform") not in ("linux", "win32", "darwin") or
            manifest.get("architecture") not in ("x64", "arm64") or
            not re.fullmatch(r"v[0-9]+\.[0-9]+\.[0-9]+", str(manifest.get("nodeVersion", "")))):
        raise ValueError("Invalid package source or runtime identity")


def verify_archive(archive):
    with zipfile.ZipFile(archive) as z:
        names = z.namelist()
        if len(names) != len(set(names)) or len(names) != len(set(n.casefold() for n in names)):
            raise ValueError("Duplicate archive entry")
        for info in z.infolist():
            allowed_name(info.filename)
            if info.is_dir() or stat.S_ISLNK(info.external_attr >> 16):
                raise ValueError("Unexpected directory or link archive entry")
        manifest = json.loads(z.read(MANIFEST))
        verify_identity(manifest)
        if (not isinstance(manifest.get("files"), dict) or
                set(names) != set(manifest["files"]) | {MANIFEST}):
            raise ValueError("Archive inventory does not match manifest")
        required = {"server.js", "package.json", ".next/BUILD_ID", "node_modules/next/package.json", *LAUNCH_FILES}
        if (not required <= set(manifest["files"]) or not any(n.startswith(".next/static/") for n in names)
                or not any(n.startswith("public/") for n in names)):
            raise ValueError("Archive is missing required runtime content")
        for name, expected in manifest["files"].items():
            with z.open(name) as stream:
                if digest(stream) != expected:
                    raise ValueError(f"Archive checksum mismatch: {name}")
    return manifest


def verify_checksum(archive):
    with archive.open("rb") as stream:
        actual = digest(stream)["sha256"]
    expected = f"{actual}  {archive.name}\n"
    sidecar = archive.with_suffix(archive.suffix + ".sha256")
    if sidecar.read_text(encoding="utf-8") != expected:
        raise ValueError("ZIP SHA-256 checksum mismatch")


def extract_archive(archive, destination):
    verify_checksum(archive)
    manifest = verify_archive(archive)
    destination.mkdir(parents=True, exist_ok=False)
    with zipfile.ZipFile(archive) as z:
        for name in z.namelist():
            out = destination.joinpath(*allowed_name(name).parts)
            out.parent.mkdir(parents=True, exist_ok=True)
            with z.open(name) as source, out.open("xb") as target:
                shutil.copyfileobj(source, target)
    for name, expected in manifest["files"].items():
        with destination.joinpath(*PurePosixPath(name).parts).open("rb") as stream:
            if digest(stream) != expected:
                raise ValueError(f"Extracted checksum mismatch: {name}")
    return manifest


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    create = sub.add_parser("create")
    create.add_argument("--output", type=Path, required=True)
    verify = sub.add_parser("verify")
    verify.add_argument("archive", type=Path)
    extract = sub.add_parser("extract")
    extract.add_argument("archive", type=Path)
    extract.add_argument("destination", type=Path)
    args = parser.parse_args()
    if args.command == "create":
        manifest = create_archive(ROOT, args.output.resolve(), metadata(ROOT))
    elif args.command == "verify":
        verify_checksum(args.archive)
        manifest = verify_archive(args.archive)
    else:
        manifest = extract_archive(args.archive, args.destination)
    print(f"PASS candidate {manifest['version']} | {manifest['platform']}/{manifest['architecture']} | "
          f"{len(manifest['files'])} verified files | source {manifest['sourceCommit']} | dirty={manifest['sourceDirty']}")


if __name__ == "__main__":
    main()
