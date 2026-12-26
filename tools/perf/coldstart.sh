#!/usr/bin/env bash
# P1-13 manual cold-start measurement (time to first frame, `am start -W` TotalTime) for devices
# where Macrobenchmark's StartupBenchmark cannot drop the page cache (e.g. MuMu Player images).
# Needs a rooted device (su) for drop_caches. Install the benchmark build first:
#   ./gradlew :app:assembleBenchmark && adb -s "$ANDROID_SERIAL" install -r app/build/outputs/apk/benchmark/app-benchmark.apk
# and finish onboarding once, so the first frame is Home.
#
# Usage: ANDROID_SERIAL=<serial> tools/perf/coldstart.sh <none|profile|speed> [iterations]
set -euo pipefail
: "${ANDROID_SERIAL:?set ANDROID_SERIAL to the device to measure}"
export MSYS_NO_PATHCONV=1
ADB=(adb -s "$ANDROID_SERIAL")
PKG=com.fitviet.app.benchmark
ACT=$PKG/com.fitviet.app.MainActivity
mode=${1:?mode: none, profile or speed}
n=${2:-10}
case $mode in
  none) "${ADB[@]}" shell cmd package compile -f -m verify $PKG >/dev/null ;;
  profile)
    # What Macrobenchmark's CompilationMode.Partial does: install the bundled baseline profile
    # through ProfileInstaller, then compile with it.
    "${ADB[@]}" shell am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE $PKG/androidx.profileinstaller.ProfileInstallReceiver >/dev/null
    "${ADB[@]}" shell cmd package compile -f -m speed-profile $PKG >/dev/null ;;
  speed) "${ADB[@]}" shell cmd package compile -f -m speed $PKG >/dev/null ;;
  *) echo "unknown mode $mode" >&2; exit 2 ;;
esac
for i in $(seq 1 "$n"); do
  "${ADB[@]}" shell am force-stop $PKG
  "${ADB[@]}" shell "su -c 'echo 3 > /proc/sys/vm/drop_caches'"
  sleep 1.5
  t=$("${ADB[@]}" shell am start -W -n $ACT | grep TotalTime | awk '{print $2}' | tr -d '\r')
  echo "$mode $i ${t:-n/a}"
  sleep 2.5
done
"${ADB[@]}" shell am force-stop $PKG
