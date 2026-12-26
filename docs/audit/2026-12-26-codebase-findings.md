# FitViet codebase findings (2026-12-26, code reading only, no build)

Version 0.1.0 (versionCode 1), minSdk 26, target 35. Single `:app` module, 269 Kotlin files (~39.5k LOC, 4.6k in SeedData.kt).

## Works (Room-backed)
- One-screen onboarding (goal, level, split, days/week 2–6, name) → generates monthly plan → straight into workout (`ui/onboarding/OnboardingScreen.kt`, `FitVietNavHost.kt`).
- `domain/MonthlyPlanGenerator.kt`: PPL/UL/FullBody/Bro/PHUL/Custom; 4–5 week BASE/BUILD/PEAK/DELOAD; tiers, equipment, recovery, variety; swap/regenerate day; add exercise to today.
- Programs: only 3 seeded. JSON export/import via share sheet (`domain/ProgramTransfer.kt`).
- Exercise library: 155 exercises, 12 groups; VN/EN names; 2 static WebP photos each (crossfade, ~13 MB, free-exercise-db). No video/GIF.
- Live workout (`ui/workout/WorkoutViewModel.kt`, 894 lines): log→rest→finish, per-set DB writes, elapsedRealtime rest timer, keep-screen-on. Superset screens unreachable from generator.
- Progression: Epley 1RM in `domain/LoadCalculator.kt`, ascending sets, re-plan remaining sets, deload.
- History: diary, PRs, weekly volume, muscle workload, calendar, weekly recap PNG, streaks, PR badge, dashboard, calories.
- Nutrition: 37 foods, 24 recipes, 7 meal plan templates. Log only from recipe; no free food entry, no barcode, no online DB. Daily goals HARDCODED 2200/140/250/70 (`domain/NutritionCalculator.kt`, `DashboardViewModel.kt`).
- Measurements: weight/chest/waist/arm + chart. No body fat, no photos.
- Reminders: real AlarmManager, rearm on boot/update/time change.
- Backup/restore: raw SQLite file, validated + rollback. Unencrypted.
- vi/en strings (606 each) but content data Vietnamese-only. lb/in only in Profile. Dark theme only.

## Fake / stub
- Community: local Room only, 3 seeded fake users, likes local flag, no comments UI.
- Donate: toggles flag only, no payment.
- Dead code: `ui/common/LockedListItem.kt`, `ui/onboarding/OnboardingComponents.kt`. Placeholder launcher icon. No widgets, Health Connect, wearables.

## Architecture
- ui/<feature> (Compose + VM) → data/repository → Room; pure Kotlin domain/. Manual DI (`data/AppContainer.kt`). 25 destinations in one 632-line `FitVietNavHost.kt`, string routes.
- StateFlow; no SavedStateHandle → in-progress workout lost on process death.
- Room 2.6.1 schema v26, 25 entities; migrations only v23→26, older destructive.
- No networking, no INTERNET permission, no auth/sync.

## Quality
- 37 JVM test files, 373 tests (domain, generator, LoadCalculator, backup, WorkoutViewModel 51). No androidTest, no Compose UI tests, no DAO/migration tests. Most gates verified with kotlinc only.
- No CI, no detekt/ktlint/lint config, no baseline profile. R8 on; no signing config; manual versioning.
- No crash reporting/analytics; Toasts with raw e.message.
- A11y: 23 contentDescription, 782 literal .sp sizes, ReducedMotion supported.
- Perf: WebP decoded on IO + LruCache; no main-thread DB. 8 font files (legacy + new both bundled). Large screen files (ProgramsListScreen 1052, DashboardScreen 940 lines).

## Security/privacy
- No secrets. Permissions: notifications, boot, exact alarm.
- allowBackup=true without dataExtractionRules → health DB to Google cloud backup.
- No encryption at rest; plain .db backup; no privacy policy/consent/medical disclaimer.

## Docs drift
- `docs/GATE_35_48_PLAN.md` outdated. Referenced UI Handoff Tier 1/2 files missing. "Hit & Run" redesign (Gates 63+, ~40 commits) not logged in PROGRESS.md.

## UI
- HrColors lime #B7F542 on near-black olive, Bricolage Grotesque + Archivo; diverges from UI Handoff README tokens. No type scale. ~23 empty states, shimmer in 5 screens, thin error handling, no retry. Premium touches: tilt cards, confetti, streak overlay.
