package com.fitviet.app.ui.workout

import com.fitviet.app.ui.navigation.FitVietDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveWorkoutIntentTest {

    @Test
    fun workoutRoutesAreRecognised() {
        assertTrue(LiveWorkoutIntent.isWorkoutRoute(FitVietDestination.Workout.route))
        assertTrue(LiveWorkoutIntent.isWorkoutRoute(FitVietDestination.WorkoutEmpty.route))
        assertTrue(LiveWorkoutIntent.isWorkoutRoute(FitVietDestination.WorkoutBackdated.route))
        assertFalse(LiveWorkoutIntent.isWorkoutRoute(FitVietDestination.WorkoutPreview.route))
        assertFalse(LiveWorkoutIntent.isWorkoutRoute(FitVietDestination.Home.route))
        assertFalse(LiveWorkoutIntent.isWorkoutRoute(null))
    }

    @Test
    fun afterProcessDeathOnHomeTheInterruptedSessionReopens() {
        assertEquals(12L, LiveWorkoutIntent.planDayToOpen(FitVietDestination.Home.route, isOnboarding = false, resumablePlanDayId = 12L))
        // Any non-workout screen the task came back on.
        assertEquals(12L, LiveWorkoutIntent.planDayToOpen(FitVietDestination.Diary.route, isOnboarding = false, resumablePlanDayId = 12L))
    }

    @Test
    fun staysPutWhenAlreadyOnTheWorkoutOrNothingToResume() {
        assertNull(LiveWorkoutIntent.planDayToOpen(FitVietDestination.Workout.route, isOnboarding = false, resumablePlanDayId = 12L))
        assertNull(LiveWorkoutIntent.planDayToOpen(FitVietDestination.Home.route, isOnboarding = false, resumablePlanDayId = null))
        assertNull(LiveWorkoutIntent.planDayToOpen(FitVietDestination.Onboarding.route, isOnboarding = true, resumablePlanDayId = 12L))
    }
}
