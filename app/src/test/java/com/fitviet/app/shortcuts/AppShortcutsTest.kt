package com.fitviet.app.shortcuts

import com.fitviet.app.R
import com.fitviet.app.ui.navigation.FitVietDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppShortcutsTest {

    @Test
    fun `no shortcuts before onboarding`() {
        assertTrue(AppShortcuts.specs(onboarded = false, hasOpenSession = false).isEmpty())
    }

    @Test
    fun `four shortcuts in a fixed order, today first`() {
        val targets = AppShortcuts.specs(onboarded = true, hasOpenSession = false).map { it.target }
        assertEquals(listOf(QuickTarget.TODAY, QuickTarget.EMPTY_WORKOUT, QuickTarget.LOG_MEAL, QuickTarget.LOG_WEIGHT), targets)
    }

    @Test
    fun `an open session turns the first shortcut into resume`() {
        val first = AppShortcuts.specs(onboarded = true, hasOpenSession = true).first()
        assertEquals(QuickTarget.TODAY, first.target)
        assertEquals(R.string.w3h_shortcut_resume_long, first.longLabel)
    }

    @Test
    fun `every published shortcut has a stable id`() {
        AppShortcuts.specs(onboarded = true, hasOpenSession = false).forEach { assertTrue(it.target.shortcutId != null) }
    }

    @Test
    fun `targets land on the existing screens`() {
        assertEquals(FitVietDestination.Workout.createRoute(), ShortcutLinks.routeFor(QuickTarget.TODAY, null, onboardingPending = false))
        assertEquals("workout?monthlyPlanDayId=7", ShortcutLinks.routeFor(QuickTarget.PLAN_DAY, 7L, onboardingPending = false))
        assertEquals(FitVietDestination.WorkoutEmpty.route, ShortcutLinks.routeFor(QuickTarget.EMPTY_WORKOUT, null, onboardingPending = false))
        assertEquals(com.fitviet.app.ui.nutrition.NutritionQuickAddRequest.ROUTE, ShortcutLinks.routeFor(QuickTarget.LOG_MEAL, null, onboardingPending = false))
        assertEquals(FitVietDestination.ProfileMeasure.route, ShortcutLinks.routeFor(QuickTarget.LOG_WEIGHT, null, onboardingPending = false))
    }

    @Test
    fun `onboarding first, and unknown or incomplete links just open the app`() {
        assertNull(ShortcutLinks.routeFor(QuickTarget.TODAY, null, onboardingPending = true))
        assertNull(ShortcutLinks.routeFor(QuickTarget.PLAN_DAY, null, onboardingPending = false))
        assertNull(ShortcutLinks.routeFor(null, null, onboardingPending = false))
        assertNull(QuickTarget.fromKey("bogus"))
        assertEquals(QuickTarget.LOG_MEAL, QuickTarget.fromKey("meal"))
    }
}
