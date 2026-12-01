#!/usr/bin/env bash
# Fail closed, recording guard values; never score incomplete evidence.
set -euo pipefail
root="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
evidence="${1:?evidence directory required}"
test -d "$evidence"
guard_log="$evidence/offline-guards.txt"
ensure_offline() {
  local phase="$1" attempt airplane wifi data
  for attempt in 1 2 3 4 5 6; do
    if adb shell cmd connectivity airplane-mode enable >/dev/null &&
       adb shell svc wifi disable >/dev/null &&
       adb shell svc data disable >/dev/null &&
       airplane=$(adb shell settings get global airplane_mode_on | tr -d '\r') &&
       wifi=$(adb shell settings get global wifi_on | tr -d '\r') &&
       data=$(adb shell settings get global mobile_data | tr -d '\r'); then
      printf '%s attempt=%s airplane=%q wifi=%q mobile_data=%q\n' "$phase" "$attempt" "$airplane" "$wifi" "$data" | tee -a "$guard_log"
      if [[ "$airplane" == 1 && "$wifi" == 0 && "$data" == 0 ]]; then return 0; fi
    else
      printf '%s attempt=%s adb command failed\n' "$phase" "$attempt" | tee -a "$guard_log"
    fi
    sleep 2
  done
  printf 'REFUSED: offline device state could not be confirmed for %s\n' "$phase" | tee -a "$guard_log" >&2
  return 1
}
if [[ "${2:-}" == '--guard-only' ]]; then
  ensure_offline pre-acquisition
  exit
fi
ids="$(PYTHONPATH="$root" python3 -c 'from prepare import load_cases; print("\n".join(c["id"] for c in load_cases()))')"
mapfile -t fixtures <<< "$ids"
[[ "${#fixtures[@]}" == 12 ]] || { echo 'REFUSED: not exactly 12 fixtures' >&2; exit 1; }
for fixture in "${fixtures[@]}"; do
  [[ "$fixture" =~ ^quality_(en|fil)_[a-z]+$ ]] || { printf 'REFUSED: invalid fixture ID %q\n' "$fixture" >&2; exit 1; }
done
for fixture in "${fixtures[@]}"; do
  printf 'Starting frozen fixture %s\n' "$fixture"
  ensure_offline "$fixture"
  code=0
  timeout 210 adb shell "/data/local/tmp/tm-quality/lab --synthetic-case $fixture /data/local/tmp/tm-quality/candidate.gguf" > "$evidence/$fixture.txt" 2>&1 || code=$?
  printf '%s\n' "$code" > "$evidence/$fixture.status"
  printf '%s exit=%s\n' "$fixture" "$code"
done
python3 "$root/assess.py" "$evidence"
