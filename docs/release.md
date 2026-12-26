# Release notes for maintainers

## Crash reports (P1-15)

FitViet uses [ACRA](https://github.com/ACRA/acra) 5.13.1 with the dialog and mail plugins only
(`acra-dialog`, `acra-mail`). There is no network sender and the app has no `INTERNET` permission.

- After a crash, `crash/CrashReportActivity` (ACRA's `reportDialogClass`, runs in the `:acra`
  process) asks whether to email the report. "Gửi qua email" opens the user's email app with the
  report as plain text in the body; "Không gửi" deletes it.
- Settings › Quyền riêng tư › Gửi báo cáo lỗi: on (default) = ask each time, off = ACRA disabled.
  Stored in `shared_prefs/crash_reporting.xml` under ACRA's own key `acra.enable`.
- Report fields are listed in `CrashReporting.REPORT_FIELDS`; `CrashReportPreferencesTest` fails if
  any field from `CrashReporting.FORBIDDEN_FIELDS` (SharedPreferences, logcat, device or
  installation id, file paths, settings, ...) is added.

**Owner must set the mailbox:** `crash_report_email` in
`app/src/main/res/values/strings_w4_acra_perf.xml` is the placeholder
`crash-reports@fitviet.invalid` (the `.invalid` domain can never receive mail). Replace it with a real
address before the first public release.

Before releasing, check the merged manifest still has no internet permission:

```sh
./gradlew assembleRelease
$ANDROID_HOME/build-tools/35.0.0/aapt2 dump permissions app/build/outputs/apk/release/app-release-unsigned.apk
```

The list must not contain `android.permission.INTERNET`.

## R8 mapping and retrace

Release builds are minified with R8, so stack traces in crash emails are obfuscated
(`at I2.A.a(SourceFile:1)`). Each CI build on `master` uploads the matching mapping file as the
`r8-mapping` artifact (`.github/workflows/ci.yml`, step "Upload R8 mapping",
`app/build/outputs/mapping/release/mapping.txt`). GitHub keeps artifacts for 90 days by default, so
**download the mapping of every build you publish and keep it with the release** (for example as a
release asset), named after the version code (`mapping-<versionCode>.txt`).

The report contains `APP_VERSION_CODE`; use the mapping of exactly that build.

To decode a stack trace:

1. Save the stack trace from the email to a file, e.g. `stack.txt` (everything from the exception
   line through the last `at ...` line).
2. Run retrace from the Android SDK command-line tools:

   ```sh
   # macOS / Linux
   $ANDROID_HOME/cmdline-tools/latest/bin/retrace mapping-<versionCode>.txt stack.txt
   # Windows
   %ANDROID_HOME%\cmdline-tools\latest\bin\retrace.bat mapping-<versionCode>.txt stack.txt
   ```

   Output shows the original class, method and line, e.g.
   `at com.fitviet.app.data.local.seed.SeedGate.shouldSeed(SeedGate.kt:42)`.

If the mapping is missing, the trace cannot be decoded; rebuilding the same commit does not
guarantee the same obfuscated names.

## Play Console

- Data safety: declare "App info and performance › Crash logs", collected only when the user sends
  it, optional, not shared, used for app functionality / analytics (bug fixing).
- Upload `mapping.txt` with each release in Play Console too, so Android vitals shows readable traces.

## Baseline profile and benchmarks (P1-13)

See `docs/perf/2026-12-26-baseline.md`. Regenerate the baseline profile on a real Android 13+ device
(or a rooted one) before a release that changes start-up or the main screens:

```sh
ANDROID_SERIAL=<device serial> ./gradlew :app:generateReleaseBaselineProfile
```

Always set `ANDROID_SERIAL` when more than one device is connected; otherwise the profile generator
and benchmarks install and run on every connected device.
