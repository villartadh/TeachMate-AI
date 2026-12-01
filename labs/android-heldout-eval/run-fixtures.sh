#!/usr/bin/env bash
set -euo pipefail
eval_root="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
evidence="${1:?evidence directory required}"
test -d "$evidence"
guard="$(mktemp)"
trap 'rm -f "$guard"' EXIT
python3 "$eval_root/prepare.py" --guard "$guard"
# shellcheck source=/dev/null
source "$guard"
if [[ "${2:-}" == '--guard-only' ]]; then
  ensure_offline pre-acquisition
  exit
fi
ids="$(PYTHONPATH="$eval_root" python3 -c 'from prepare import load_cases; print("\n".join(c["id"] for c in load_cases()))')"
mapfile -t fixtures <<< "$ids"
[[ "${#fixtures[@]}" == 16 ]] || { echo 'REFUSED: not exactly 16 fixtures' >&2; exit 1; }
for fixture in "${fixtures[@]}"; do
  [[ "$fixture" =~ ^held_(en|fil)_[a-z]+$ ]] || { echo 'REFUSED: invalid fixture ID' >&2; exit 1; }
done
for fixture in "${fixtures[@]}"; do
  printf 'Starting frozen held-out fixture %s\n' "$fixture"
  ensure_offline "$fixture"
  code=0
  timeout 210 adb shell "/data/local/tmp/tm-heldout/lab --synthetic-case $fixture /data/local/tmp/tm-heldout/candidate.gguf" > "$evidence/$fixture.txt" 2>&1 || code=$?
  printf '%s\n' "$code" > "$evidence/$fixture.status"
  printf '%s exit=%s\n' "$fixture" "$code"
  check_offline "$fixture-post" 1 || { echo "REFUSED: offline state lost after $fixture" >&2; exit 1; }
done
python3 "$eval_root/assess.py" "$evidence"
