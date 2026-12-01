#!/usr/bin/env bash
# SDK-only fallback for this dependency-free native app; no Maven downloads.
set -euo pipefail
[[ "$#" == 1 ]] || { echo "Usage: bash android/build-debug-apks.sh NEW_OUTPUT_DIR" >&2; exit 2; }
root="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
out="$1"
[[ ! -e "$out" ]] || { echo "Output directory already exists" >&2; exit 2; }
mkdir -p "$out"
out="$(cd "$out" && pwd)"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
[[ -n "$sdk" ]] || { echo "Set ANDROID_HOME to Android SDK" >&2; exit 2; }
jar="$sdk/platforms/android-35/android.jar"
bt="$sdk/build-tools/35.0.0"
test -f "$jar"
for tool in aapt2 d8 zipalign apksigner; do test -x "$bt/$tool"; done
for tool in javac jar keytool python3 zip; do command -v "$tool" >/dev/null; done
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
mkdir -p "$work/main/classes" "$work/main/dex" "$work/test/classes" "$work/test/dex"

python3 - "$root" "$work" <<'PY'
import sys, re
from pathlib import Path
from xml.etree import ElementTree as ET
root, work = map(Path, sys.argv[1:])
ns = "http://schemas.android.com/apk/res/android"
ET.register_namespace("android", ns)
def a(n): return f"{{{ns}}}{n}"
version = (root / "VERSION").read_text().strip()
code = (root / "VERSION_CODE").read_text().strip()
assert re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+-alpha\.[0-9]+", version)
assert code.isdigit() and 1 <= int(code) <= 2100000000
def setup(node, package):
    node.set("package", package)
    node.set(a("versionCode"), code)
    node.set(a("versionName"), version)
    sdk = ET.Element("uses-sdk", {a("minSdkVersion"): "26", a("targetSdkVersion"): "35"})
    node.insert(0, sdk)
main = ET.parse(root / "app/src/main/AndroidManifest.xml").getroot()
setup(main, "org.teachmate.offline")
main.find("application").set(a("debuggable"), "true")
assert not main.findall("uses-permission")
ET.ElementTree(main).write(work / "main/AndroidManifest.xml", encoding="utf-8", xml_declaration=True)
test = ET.Element("manifest")
setup(test, "org.teachmate.offline.test")
ET.SubElement(test, "application", {a("debuggable"): "true", a("allowBackup"): "false", a("label"): "TeachMate CI instrumentation"})
ET.SubElement(test, "instrumentation", {a("name"): "org.teachmate.offline.OfflineSmokeRunner", a("targetPackage"): "org.teachmate.offline"})
ET.ElementTree(test).write(work / "test/AndroidManifest.xml", encoding="utf-8", xml_declaration=True)
PY

# Compile Java 8 language/standard APIs with JDK 17 stubs and Android API 35 classes.
# D8 then desugars against Android runtime APIs; the app uses only Java 8 APIs available on API 26.
mapfile -d '' main_sources < <(find "$root/app/src/main/java" -name '*.java' -print0 | sort -z)
mapfile -d '' test_sources < <(find "$root/app/src/androidTest/java" -name '*.java' -print0 | sort -z)
javac --release 8 -classpath "$jar" -encoding UTF-8 -g -Xlint:all -d "$work/main/classes" "${main_sources[@]}"
jar cf "$work/main/classes.jar" -C "$work/main/classes" .
"$bt/d8" --debug --min-api 26 --lib "$jar" --output "$work/main/dex" "$work/main/classes.jar"
javac --release 8 -classpath "$jar:$work/main/classes.jar" -encoding UTF-8 -g -Xlint:all -d "$work/test/classes" "${test_sources[@]}"
jar cf "$work/test/classes.jar" -C "$work/test/classes" .
"$bt/d8" --debug --min-api 26 --lib "$jar" --classpath "$work/main/classes.jar" --output "$work/test/dex" "$work/test/classes.jar"

# Ephemeral test-only signing material is created in the temporary workspace and removed.
# Both APKs use the same throwaway certificate for instrumentation.
keytool -genkeypair -noprompt -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=TeachMate CI Debug, O=TeachMate, C=PH" -storetype PKCS12 \
    -storepass android -keypass android -keystore "$work/debug-keystore.p12"
make_apk() {
    local kind="$1" output="$2" dir="$work/$1"
    "$bt/aapt2" link -I "$jar" --manifest "$dir/AndroidManifest.xml" -o "$dir/unsigned.apk"
    test -f "$dir/dex/classes.dex"
    (cd "$dir/dex" && zip -q "$dir/unsigned.apk" classes*.dex)
    "$bt/zipalign" -f 4 "$dir/unsigned.apk" "$dir/aligned.apk"
    "$bt/apksigner" sign --ks "$work/debug-keystore.p12" --ks-key-alias androiddebugkey \
        --ks-pass pass:android --key-pass pass:android --out "$output" "$dir/aligned.apk"
    "$bt/apksigner" verify "$output"
    "$bt/zipalign" -c 4 "$output"
}
make_apk main "$out/app-debug.apk"
make_apk test "$out/app-debug-androidTest.apk"
echo "PASS SDK-only debug app and instrumentation APK compile, DEX, alignment and signing"
