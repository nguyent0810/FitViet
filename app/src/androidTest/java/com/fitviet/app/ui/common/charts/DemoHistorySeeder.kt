package com.fitviet.app.ui.common.charts

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fitviet.app.FitVietApp
import com.fitviet.app.data.local.entity.SetLogEntity
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.data.preferences.ThemeMode
import com.fitviet.app.domain.NutritionGoal
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Opt-in helper, not a test: fills the app under test with two years of realistic history so the
 * W2-H charts can be screenshotted and their scroll performance measured (`dumpsys gfxinfo`).
 * Does nothing unless run with `-e seedDemo true`; `-e theme light|dark` also sets the theme.
 * Only ever run it against a throwaway package (e.g. a temporary `applicationIdSuffix`): it
 * finishes onboarding and writes ~400 sessions into that install's database.
 */
@RunWith(AndroidJUnit4::class)
class DemoHistorySeeder {
    @Test
    fun seedTwoYears() = runBlocking {
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("seedDemo") == "true")
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as FitVietApp
        when (args.getString("theme")) {
            "light" -> app.themePreferences.setMode(ThemeMode.Light)
            "dark" -> app.themePreferences.setMode(ThemeMode.Dark)
        }
        // SharedPreferences.apply() is asynchronous; give it time to reach disk before the
        // instrumentation ends and the process is killed.
        Thread.sleep(1500)
        if (args.getString("themeOnly") == "true") return@runBlocking
        val db = app.container.database
        app.container.databaseReady.await()
        check(db.exerciseDao().count() > 0) { "exercise catalogue not seeded yet" }
        app.container.onboardingRepository.completeOnboarding(NutritionGoal.entries.first(), null, 4, "Minh")
        val exercises = db.exerciseDao().getAllOnce().filter { it.muscleGroupCode !in setOf("STRETCHING", "CARDIO", "FUNCTIONAL") && !it.nameVi.startsWith("Giãn") }
        fun pick(prefix: String) = exercises.filter { it.primaryMuscle.startsWith(prefix) }.take(3).map { it.id }
        val days = listOf(
            "Đẩy" to (pick("Ngực") + pick("Vai") + pick("Tay sau")),
            "Kéo" to (pick("Xô") + pick("Lưng giữa") + pick("Tay trước")),
            "Chân" to (pick("Đùi trước") + pick("Mông") + pick("Đùi sau")),
            "Thân trên" to (pick("Ngực").take(1) + pick("Xô").take(1) + pick("Vai").take(1) + pick("Bụng")),
        )
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val random = Random(7)
        check(days.all { it.second.isNotEmpty() }) { "no exercises picked: ${days.map { it.second.size }}" }
        var rotation = 0
        var date = today.minusDays(730)
        while (!date.isAfter(today)) {
            val weekday = date.dayOfWeek.value
            // Mon/Tue/Thu/Sat with the odd skipped day and a quiet holiday month.
            val planned = weekday in setOf(1, 2, 4, 6)
            val holiday = date.monthValue == 2 && date.year == today.year - 1
            if (planned && !holiday && random.nextFloat() > 0.18f) {
                val (label, ids) = days[rotation % days.size]
                // Skip hamstrings for the last 10 days so the map has something to say.
                val chosen = ids.filter { id -> !(date.isAfter(today.minusDays(10)) && exercises.first { it.id == id }.primaryMuscle.startsWith("Đùi sau")) }
                rotation++
                val progress = 1.0 + (730 - java.time.temporal.ChronoUnit.DAYS.between(date, today)) / 730.0 * 0.35
                val start = date.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()
                val sets = mutableListOf<SetLogEntity>()
                chosen.forEachIndexed { order, id ->
                    val exercise = exercises.first { it.id == id }
                    val base = when {
                        exercise.primaryMuscle.startsWith("Bụng") -> 0.0
                        exercise.primaryMuscle.startsWith("Đùi") || exercise.primaryMuscle.startsWith("Mông") -> 60.0 + (id % 5) * 10
                        exercise.primaryMuscle.startsWith("Tay") || exercise.primaryMuscle.startsWith("Vai") -> 10.0 + (id % 4) * 4
                        else -> 40.0 + (id % 5) * 8
                    }
                    repeat(3 + random.nextInt(2)) { index ->
                        sets += SetLogEntity(
                            sessionId = 0,
                            exerciseId = id,
                            exerciseOrder = order,
                            setIndex = index,
                            weightKg = Math.round(base * progress * (0.9 + random.nextDouble() * 0.2) / 2.5) * 2.5,
                            reps = 6 + random.nextInt(7),
                            isDone = true,
                        )
                    }
                }
                val volume = sets.sumOf { it.weightKg * it.reps }
                val sessionId = db.workoutSessionDao().insert(
                    WorkoutSessionEntity(
                        dayLabel = label,
                        startedAt = start,
                        completedAt = start + 3_600_000L,
                        totalVolumeKg = volume,
                        durationSeconds = 3600,
                        source = "FREE",
                    ),
                )
                db.setLogDao().insertAll(sets.map { it.copy(sessionId = sessionId) })
            }
            date = date.plusDays(1)
        }
    }
}
