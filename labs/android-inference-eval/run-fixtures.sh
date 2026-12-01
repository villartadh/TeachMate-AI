#!/usr/bin/env bash
# Fail closed, recording guard values; never score incomplete evidence.
set -euo pipefail
root="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
evidence="${1:?evidence directory required}"
test -d "$evidence"
guard_log="$evidence/offline-guards.txt"
# The generic MOBILE_DATA value can differ from the per-subscription
# user setting on API35. Confirm the actual ConnectivityService snapshot.
check_offline() {
  local phase="$1" attempt="$2" airplane wifi data snapshot default_network current_networks
  if airplane=$(adb shell settings get global airplane_mode_on | tr -d '\r') &&
     wifi=$(adb shell settings get global wifi_on | tr -d '\r') &&
     data=$(adb shell settings get global mobile_data | tr -d '\r') &&
     snapshot=$(adb shell dumpsys connectivity | tr -d '\r'); then
    default_network=$(printf '%s\n' "$snapshot" | awk '/^[[:space:]]*Active default network: /{sub(/^[[:space:]]*Active default network: /,""); print}')
    # The framework prints one current network per agent until the blank line.
    current_networks=$(printf '%s\n' "$snapshot" | awk '
      /^[[:space:]]*Current Networks:[[:space:]]*$/{found++; inside=1; next}
      inside && /^[[:space:]]*$/{inside=0; ended++; next}
      inside{count++}
      END{if(found==1 && ended==1) print count+0; else print "unrecognized"}')
    printf '%s attempt=%s airplane=%q wifi=%q generic_mobile_data=%q default_network=%q current_network_lines=%q\n' "$phase" "$attempt" "$airplane" "$wifi" "$data" "$default_network" "$current_networks" | tee -a "$guard_log"
    [[ "$airplane" == 1 && "$wifi" == 0 && "$default_network" == none && "$current_networks" == 0 ]]
  else
    printf '%s attempt=%s adb read failed\n' "$phase" "$attempt" | tee -a "$guard_log"
    return 1
  fi
}
ensure_offline() {
  local phase="$1" attempt
  for attempt in 1 2 3 4 5 6; do
    if adb shell cmd connectivity airplane-mode enable >/dev/null &&
       adb shell svc wifi disable >/dev/null &&
       adb shell svc data disable >/dev/null &&
       check_offline "$phase" "$attempt"; then return 0; fi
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
  check_offline "$fixture-post" 1 || { echo "REFUSED: offline state lost after $fixture" >&2; exit 1; }
done
python3 "$root/assess.py" "$evidence"
