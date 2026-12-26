package com.fitviet.app.ui.skills

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fitviet.app.FitVietApp
import com.fitviet.app.data.local.entity.SetLogEntity
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.data.local.seed.CalisthenicsExerciseNames as C
import com.fitviet.app.data.local.seed.SeedExerciseNames as S
import com.fitviet.app.data.preferences.ThemeMode
import com.fitviet.app.domain.NutritionGoal
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Opt-in helper, not a test: gives the app under test a few weeks of park training so the W3-F skill
 * screens can be screenshotted with every step state (mastered, passed, current, locked) and a
 * celebration. Does nothing unless run with `-e seedSkills true`; `-e theme light|dark` sets the
 * theme. Only run it against a throwaway package (a temporary `applicationIdSuffix`).
 */
@RunWith(AndroidJUnit4::class)
class SkillsDemoSeeder {
    @Test
    fun seedParkTraining() = runBlocking {
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("seedSkills") == "true" || args.getString("themeOnly") == "true")
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as FitVietApp
        when (args.getString("theme")) {
            "light" -> app.themePreferences.setMode(ThemeMode.Light)
            "dark" -> app.themePreferences.setMode(ThemeMode.Dark)
        }
        Thread.sleep(1500)
        if (args.getString("themeOnly") == "true") return@runBlocking
        val db = app.container.database
        app.container.databaseReady.await()
        app.container.onboardingRepository.completeOnboarding(NutritionGoal.entries.first(), null, 3, "Minh")
        val ids = db.exerciseDao().getAllOnce().filterNot { it.isCustom }.associate { it.nameVi to it.id }
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        // (days ago, exercise, reps per set)
        val log = listOf(
            Triple(30, S.FOREARM_DEAD_HANG, listOf(1, 1, 1)),
            Triple(28, S.FOREARM_DEAD_HANG, listOf(1, 1, 1)),
            Triple(28, S.CHEST_KNEE_PUSHUP, listOf(12, 12, 13)),
            Triple(26, S.FOREARM_DEAD_HANG, listOf(1, 1, 1)),
            Triple(26, S.ABS_HOLLOW_HOLD, listOf(1, 1, 1)),
            Triple(24, C.PULL_SCAPULAR, listOf(10, 10, 11)),
            Triple(24, S.PUSHUP, listOf(10, 10, 10)),
            Triple(21, S.BACK_INVERTED_ROW, listOf(10, 11, 10)),
            Triple(21, S.ABS_HOLLOW_HOLD, listOf(1, 1, 1)),
            Triple(19, C.PULL_NEGATIVE, listOf(5, 5, 6)),
            Triple(19, S.TRICEPS_BENCH_DIPS, listOf(12, 12, 12)),
            Triple(17, S.ABS_HOLLOW_HOLD, listOf(1, 1, 1)),
            Triple(14, C.PULL_BAND_ASSISTED, listOf(8, 8, 9)),
            Triple(14, S.TRICEPS_DIAMOND_PUSHUP, listOf(10, 10, 10)),
            Triple(12, S.DELT_PIKE_PUSHUP, listOf(8, 7)),
            Triple(10, C.DIP_SUPPORT_HOLD, listOf(1, 1, 1)),
            Triple(7, S.BACK_PULLUPS, listOf(6, 5, 4)),
            Triple(7, S.ABS_LYING_LEG_RAISE, listOf(12, 12, 12)),
            Triple(3, S.BACK_PULLUPS, listOf(8, 7, 6)),
            Triple(3, S.LEGS_BODYWEIGHT_SQUAT, listOf(20, 20, 22)),
        )
        log.groupBy { it.first }.toSortedMap(compareByDescending { it }).forEach { (daysAgo, entries) ->
            val start = today.minusDays(daysAgo.toLong()).atTime(17, 30).atZone(zone).toInstant().toEpochMilli()
            val sets = entries.flatMapIndexed { order, (_, name, reps) ->
                val id = checkNotNull(ids[name]) { "missing exercise $name" }
                reps.mapIndexed { index, r ->
                    SetLogEntity(sessionId = 0, exerciseId = id, exerciseOrder = order, setIndex = index, weightKg = 0.0, reps = r, isDone = true)
                }
            }
            val sessionId = db.workoutSessionDao().insert(
                WorkoutSessionEntity(
                    dayLabel = "Công viên",
                    startedAt = start,
                    completedAt = start + 2_700_000L,
                    totalVolumeKg = 0.0,
                    durationSeconds = 2700,
                    source = "FREE",
                ),
            )
            db.setLogDao().insertAll(sets.map { it.copy(sessionId = sessionId) })
        }
        // Everything but the latest step counts as celebrated, so opening the screen shows one
        // celebration (band-assisted pull-ups are the newest mastered step).
        app.container.skillsPreferences.acknowledge(
            listOf("pull_up_1", "pull_up_2", "pull_up_3", "pull_up_4", "push_up_1", "push_up_2", "push_up_3", "push_up_4", "dip_1", "dip_2", "l_sit_1", "l_sit_2", "front_lever_1", "pistol_1"),
        )
        Thread.sleep(1500)
    }
}
