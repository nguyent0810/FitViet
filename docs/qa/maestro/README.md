# End-to-end flows (Maestro)

The flows in `.maestro/` drive the real debug app through FitViet's main journeys. They are the
P1-14 safety net: if one of them breaks, a core workflow is broken for users.

| Flow | What it checks |
|---|---|
| `01_onboarding` | Four onboarding steps, the health disclaimer, landing in today's workout player |
| `02_workout_core` | Complete 3 sets, edit a completed set (+2.5 kg), add an exercise mid-workout via picker search without accents ("keo xa"), finish, summary totals (500 kg) |
| `03_resume_after_kill` | Log 2 sets, kill the app, Home shows the resume card, resuming continues at set 3 |
| `04_free_and_backdated` | Free workout and a workout 2 days ago from Home quick actions; both appear in Tiến độ |
| `05_nutrition` | Quick-add search "pho", 1½ portion, ring updates to 806 kcal, delete, undo |
| `06_measurements` | Home "Cập nhật cân nặng", save 68.5 kg, Profile and Tiến độ › Cơ thể show it |
| `07_theme_settings` | Switch to Sáng (light), open the privacy policy and content credits, switch back to Tối |
| `08_exercise_library` | Library search without accents, muscle-group filter, detail, add to today's workout |

Every flow starts from a fresh install state (`clearState`), so flows don't depend on each other and
can run in any order. Shared steps are in `.maestro/common/`.

Latest local run (2026-12-26, after merging master 60a33db; MuMu Player, Android 12, 1080×1920, Maestro 2.14.0): **8/8 passed**.
JUnit report in `results/report.xml`, named screenshots in `results/screenshots/`. Flows were run
one at a time on a shared emulator and their reports merged into one file.

## Install Maestro (once)

Maestro CLI is open source (Apache-2.0) and free. These flows use only the local CLI: no account,
no Maestro Cloud. It needs Java 17+ and `adb` (Android SDK platform-tools) on `PATH`.

- **macOS / Linux / Git Bash on Windows:** `tools/e2e/install-maestro.sh` downloads the pinned
  release zip from GitHub, checks its SHA-256 and unpacks it into `~/.maestro`.
- **Windows by hand:** download `maestro.zip` from
  https://github.com/mobile-dev-inc/Maestro/releases, check it against `checksums_sha256.txt`,
  and unzip so that `%USERPROFILE%\.maestro\bin\maestro.bat` exists.

Check with `~/.maestro/bin/maestro --version`. Set `MAESTRO_CLI_NO_ANALYTICS=1` to turn off the
CLI's usage analytics (the run script does this).

## Run locally

1. Start an emulator or connect a device (Android 8+; flows were written on 1080×1920).
2. Build and install the debug app (the flows target `com.fitviet.app`):
   ```
   ./gradlew assembleDebug
   adb -s <serial> install -r app/build/outputs/apk/debug/app-debug.apk
   ```
3. Run all flows. **Always pass the device** when more than one is connected, or Maestro may pick
   a phone:
   ```
   DEVICE=<serial> tools/e2e/run-e2e.sh
   # same as: maestro --device <serial> test .maestro/ --format junit --output build/e2e/report.xml --test-output-dir build/e2e/debug
   ```
   One flow: `maestro --device <serial> test .maestro/02_workout_core.yaml`.

The report lands in `build/e2e/report.xml`, named screenshots in `build/e2e/screenshots/`, and
step-by-step screenshots and logs of failures in `build/e2e/debug/`.

Flows clear the app's data. Don't run them on a device whose FitViet data you want to keep.

## Writing flows

- Prefer `id:` selectors. Key controls carry a Compose `testTag` (all listed in
  `app/src/main/java/com/fitviet/app/ui/common/TestTags.kt`); the nav host sets
  `testTagsAsResourceId`, so Maestro sees them as resource ids. Dialogs and bottom sheets are
  separate windows: a sheet that needs a tag sets `testTagsAsResourceId` on its own root (see
  `UpdateMeasurementSheet`). Otherwise use the Vietnamese text or content description.
- Text selectors are regular expressions that must match the whole text: escape `( ) . ?` and use
  `.*` for changing parts (`"Bài 1/.* · 2/.* set"`).
- Wait with `extendedWaitUntil` or the implicit wait of `tapOn` / `assertVisible`, never fixed
  sleeps. Use `scrollUntilVisible` for anything below the fold.
- Flow `name:` becomes a folder name: no `:` or other characters Windows forbids in paths.
- `tapOn` a Compose `BasicTextField` and then `inputText`; there's no `clearText` needed after a
  fresh `clearState`.

## CI

`.github/workflows/e2e.yml` runs the flows on an Android 12 (API 31) emulator on a GitHub
`ubuntu-latest` runner with KVM, via `reactivecircus/android-emulator-runner`. It runs nightly and
from the Actions tab (`workflow_dispatch`), not on every push, because a full run takes ~20-30
minutes. It needs no secrets. The report and screenshots are uploaded as the `maestro-e2e`
artifact.

## Shared emulator notes

On a machine where other tools also drive the emulator (UI Automator, instrumentation tests such as
the baseline profile generator), Maestro's on-device driver can be killed mid-run ("Device server
died" or "driver did not start up in time"). Wait until the other run ends and rerun the failed
flow; it is not a flow failure. Other tools may also install their own build over
`com.fitviet.app` or bring another app to the front mid-flow: reinstall this branch's debug APK and
rerun.
