# FitViet - app-specific R8 rules (release build: isMinifyEnabled + isShrinkResources).
# https://developer.android.com/studio/build/shrink-code
#
# Deliberately short. What the app uses already brings its own consumer rules:
#   - Room 2.6.1 keeps every RoomDatabase subclass (so FitVietDatabase -> FitVietDatabase_Impl is
#     still found by name); DAOs, entities and TypeConverters are called by generated code, not by
#     reflection, so they may be renamed freely.
#   - Compose, lifecycle/ViewModel, navigation-compose, AppCompat, core (FileProvider) and
#     kotlinx.coroutines ship their own rules.
#   - Manifest components (FitVietApp, MainActivity, receivers/providers) are kept by the rules AAPT2
#     generates from the merged manifest.
#   - Every ViewModel is created through an explicit ViewModelProvider.Factory (direct constructor
#     call, no reflective instantiation). org.json is a framework class. Nothing uses Class.forName,
#     kotlin-reflect, Gson/Moshi/kotlinx.serialization, Parcelize or JNI.

# --- Readable crash stack traces ------------------------------------------------------------------
# Keep line numbers (retrace with the build's mapping.txt) but hide the original source file names.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# --- Persisted enum constants ---------------------------------------------------------------------
# Enum constant names are DATA in this app: Room columns, backups and exported program/meal-plan JSON
# store `SomeEnum.X.name` as a string (SettingsEntity.selectedGoal, ExerciseEntity.muscleGroupCode /
# difficultyCode / movementType, ProgramEntity.goal / splitTemplate, MonthlyPlan* phase/split, ...) and
# read it back with `valueOf(stored)` / `entries.find { it.name == stored }`.
# R8 never changes the string `name()` returns, and proguard-android-optimize.txt already keeps
# values()/valueOf(String) for every enum, so this is defence in depth rather than a fix: it pins the
# constant fields and members of the app's own enums so no optimisation (enum unboxing, field
# renaming/merging) can ever get between a stored name and its constant. Cost: a few dozen small
# classes left un-obfuscated.
-keepclassmembers enum com.fitviet.app.** { *; }
