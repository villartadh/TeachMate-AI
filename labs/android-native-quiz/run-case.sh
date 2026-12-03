#!/usr/bin/env bash
set -euo pipefail
evidence="$1"
fixture="$2"
[[ "$fixture" =~ ^quiz_(en|fil)_[a-z]+$ ]]
guard="$(mktemp)"
trap 'rm -f "$guard"' EXIT
python3 labs/android-heldout-eval/prepare.py --guard "$guard"
source "$guard"
ensure_offline "$fixture" >&2
# Fixed path and ID alphabet. No model output is evaluated as shell input.
status=0
timeout 195 adb shell -T /data/local/tmp/tm-heldout/lab --synthetic-case "$fixture" /data/local/tmp/tm-heldout/candidate.gguf || status=$?
check_offline "$fixture-post" 1 >&2
exit "$status"
