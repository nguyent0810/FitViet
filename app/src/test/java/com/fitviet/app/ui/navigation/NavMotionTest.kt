package com.fitviet.app.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import com.fitviet.app.ui.recap.HighlightsRoutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavMotionTest {
    private val home = FitVietDestination.Home.route
    private val programs = FitVietDestination.Programs.route
    private val diary = FitVietDestination.Diary.route
    private val nutrition = FitVietDestination.Nutrition.route
    private val handbook = FitVietDestination.Handbook.route
    private val exercise = FitVietDestination.ExerciseDetail.route
    private val workout = FitVietDestination.Workout.route

    @Test
    fun tabToTabIsFadeThroughBothWays() {
        assertEquals(NavMotionKind.TabSwitch, NavMotion.kindFor(home, diary, pop = false))
        assertEquals(NavMotionKind.TabSwitch, NavMotion.kindFor(nutrition, programs, pop = false))
        assertEquals(NavMotionKind.TabSwitch, NavMotion.kindFor(diary, home, pop = true))
    }

    @Test
    fun drillingInAndOutIsSharedAxis() {
        assertEquals(NavMotionKind.Forward, NavMotion.kindFor(programs, handbook, pop = false))
        assertEquals(NavMotionKind.Forward, NavMotion.kindFor(handbook, exercise, pop = false))
        assertEquals(NavMotionKind.Back, NavMotion.kindFor(exercise, handbook, pop = true))
        assertEquals(NavMotionKind.Back, NavMotion.kindFor(handbook, programs, pop = true))
    }

    @Test
    fun fullScreenTasksRiseAndSink() {
        assertEquals(NavMotionKind.ModalEnter, NavMotion.kindFor(home, workout, pop = false))
        assertEquals(NavMotionKind.ModalEnter, NavMotion.kindFor(home, FitVietDestination.WorkoutEmpty.route, pop = false))
        assertEquals(NavMotionKind.ModalEnter, NavMotion.kindFor(diary, HighlightsRoutes.RECAP_STORY, pop = false))
        assertEquals(NavMotionKind.ModalEnter, NavMotion.kindFor(diary, FitVietDestination.DiaryWeeklyRecap.route, pop = false))
        assertEquals(NavMotionKind.ModalExit, NavMotion.kindFor(workout, home, pop = true))
        assertEquals(NavMotionKind.ModalExit, NavMotion.kindFor(HighlightsRoutes.RECAP_STORY, HighlightsRoutes.RECAPS, pop = true))
    }

    @Test
    fun workoutPreviewIsAPageNotAModal() {
        assertFalse(NavMotion.isModal(FitVietDestination.WorkoutPreview.route))
        assertEquals(NavMotionKind.Forward, NavMotion.kindFor(programs, FitVietDestination.WorkoutPreview.route, pop = false))
    }

    @Test
    fun reducedMotionAndUnknownRoutesCut() {
        assertEquals(NavMotionKind.None, NavMotion.kindFor(home, diary, pop = false, reducedMotion = true))
        assertEquals(NavMotionKind.None, NavMotion.kindFor(home, workout, pop = false, reducedMotion = true))
        assertEquals(NavMotionKind.None, NavMotion.kindFor(null, home, pop = false))
        assertEquals(EnterTransition.None, NavMotion.enter(NavMotionKind.None))
        assertEquals(ExitTransition.None, NavMotion.exit(NavMotionKind.None))
    }

    @Test
    fun everyKindButNoneActuallyAnimates() {
        NavMotionKind.entries.filter { it != NavMotionKind.None }.forEach { kind ->
            assertNotEquals(kind.name, EnterTransition.None, NavMotion.enter(kind))
            assertNotEquals(kind.name, ExitTransition.None, NavMotion.exit(kind))
        }
    }

    @Test
    fun tabsMatchTheBottomNav() {
        BOTTOM_NAV_ROUTES.forEach { assertTrue(NavMotion.isTab(it)) }
        assertFalse(NavMotion.isTab(handbook))
        assertFalse(NavMotion.isTab(null))
    }
}
