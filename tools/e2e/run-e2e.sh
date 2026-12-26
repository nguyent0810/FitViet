#!/usr/bin/env bash
# Runs every flow in .maestro/ against the debug build and writes the JUnit report and screenshots
# to the output folder (default build/e2e, gitignored). Run from the repo root.
#   tools/e2e/run-e2e.sh                     # the only connected device
#   DEVICE=127.0.0.1:16416 tools/e2e/run-e2e.sh  # one device among several
set -uo pipefail
OUT="${OUT:-build/e2e}"
MAESTRO="${MAESTRO:-$HOME/.maestro/bin/maestro}"
export MAESTRO_CLI_NO_ANALYTICS=1
export MAESTRO_CLI_ANALYSIS_NOTIFICATION_DISABLED=true
DEVICE_ARGS=()
if [ -n "${DEVICE:-}" ]; then DEVICE_ARGS=(--device "$DEVICE"); fi

rm -rf "$OUT" && mkdir -p "$OUT/screenshots"
"$MAESTRO" "${DEVICE_ARGS[@]}" test .maestro/ \
  --format junit --output "$OUT/report.xml" \
  --test-output-dir "$OUT/debug"
STATUS=$?
# Copy the flows' named screenshots (takeScreenshot) next to the report; failure screenshots stay
# in debug/.
find "$OUT/debug" -path '*/takeScreenshot/*.png' -exec cp {} "$OUT/screenshots/" \; 2>/dev/null || true
exit $STATUS
