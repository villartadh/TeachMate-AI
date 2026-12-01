#!/usr/bin/env bash
# No network fetch, weights, Gradle or changes to the manual APK.
set -euo pipefail
[[ $# == 3 ]] || { echo 'Usage: bash build.sh CLEAN_PINNED_LLAMA_CHECKOUT arm64-v8a|x86_64 NEW_OUTPUT' >&2; exit 2; }
root="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
engine="$(cd "$1" && pwd)"
abi="$2"
out="$3"
[[ "$abi" == arm64-v8a || "$abi" == x86_64 ]]
[[ ! -e "$out" ]]
[[ "$(git -C "$engine" rev-parse HEAD)" == ba16f3f8c9ba560657c211d507039c3856d38d05 ]]
[[ -z "$(git -C "$engine" status --porcelain --untracked-files=all)" ]]
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
: "${sdk:?Android SDK required}"
ndk="$sdk/ndk/29.0.14206865"
cmake="$sdk/cmake/3.31.5/bin/cmake"
ninja="$sdk/cmake/3.31.5/bin/ninja"
test -f "$ndk/build/cmake/android.toolchain.cmake"
test -x "$cmake"
test -x "$ninja"
grep -E '^Pkg.Revision[[:space:]]*=[[:space:]]*29\.0\.14206865$' "$ndk/source.properties"
"$cmake" --version | head -1 | grep -Fx 'cmake version 3.31.5'
mkdir -p "$out"; out="$(cd "$out" && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
"$cmake" -S "$root" -B "$work/build" -G Ninja -DCMAKE_MAKE_PROGRAM="$ninja" \
  -DCMAKE_BUILD_TYPE=Release -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI="$abi" -DANDROID_PLATFORM=android-28 -DANDROID_STL=c++_static -DLLAMA_SOURCE="$engine"
"$cmake" --build "$work/build" --target teachmate-inference-lab --parallel 2
cp "$work/build/lab/teachmate-inference-lab" "$out/"
llvm="$ndk/toolchains/llvm/prebuilt/linux-x86_64/bin"
"$llvm/llvm-strip" --strip-debug "$out/teachmate-inference-lab"
"$llvm/llvm-readelf" -h -d -l "$out/teachmate-inference-lab" > "$out/elf.txt"
if [[ "$abi" == arm64-v8a ]]; then grep -E 'Machine:.*AArch64' "$out/elf.txt"; else grep -E 'Machine:.*(X86-64|x86-64)' "$out/elf.txt"; fi
# Static llama, ggml and libc++; Android platform shared libraries only.
python3 - "$out/elf.txt" <<'PY'
import re, sys
s=open(sys.argv[1]).read()
deps=re.findall(r'\(NEEDED\).*?\[([^\]]+)\]',s)
assert deps and set(deps) <= {'libc.so','libdl.so','libm.so','liblog.so','libandroid.so'}, deps
assert '/system/bin/linker64' in s
print('PASS expected Android ELF machine and platform dependencies:', deps)
PY
mkdir "$out/notices"
cp "$engine/LICENSE" "$out/notices/llama.cpp-LICENSE"
cp -R "$engine/licenses" "$out/notices/upstream-licenses"
# Preserve additional upstream notices conservatively, including vendor code.
while IFS= read -r -d '' notice; do
  dest="$out/notices/${notice#"$engine/"}"
  mkdir -p "$(dirname "$dest")"; cp "$notice" "$dest"
done < <(find "$engine/vendor" -type f \( -iname 'license*' -o -iname 'notice*' -o -iname 'copying*' \) -print0)
printf 'engine_commit=%s\nabi=%s\nandroid_api_min=28\nndk=29.0.14206865\ncmake=3.31.5\nmodel_bundled=false\nbuild=isolated engineering lab; not APK or release\n' "$(git -C "$engine" rev-parse HEAD)" "$abi" > "$out/provenance.txt"
(cd "$out" && sha256sum teachmate-inference-lab > SHA256SUMS)
