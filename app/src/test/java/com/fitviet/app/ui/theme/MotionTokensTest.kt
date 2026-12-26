package com.fitviet.app.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTokensTest {
    @Test
    fun durationScaleIsStrictlyIncreasing() {
        val scale = with(Motion.Duration) {
            listOf(Short2, Short4, Medium1, Medium2, Medium4, Long1, Long2, ExtraLong1, ExtraLong2, ExtraLong3)
        }
        assertEquals(scale.sorted(), scale)
        assertEquals("no duplicate tokens", scale.size, scale.toSet().size)
    }

    @Test
    fun fadeThroughFitsTheMaterialBudget() {
        // Material fade-through: ~90 ms out, ~210 ms in, starting once the outgoing half is done.
        assertEquals(300, Motion.Duration.FadeThroughOut + Motion.Duration.FadeThroughIn)
        assertTrue(Motion.Duration.FadeThroughOut < Motion.Duration.FadeThroughIn)
    }

    @Test
    fun screenTransitionsStayShort() {
        // Navigation must never feel sluggish: no screen-level token above 400 ms.
        assertTrue(Motion.Duration.Medium2 <= 400)
        assertTrue(Motion.Duration.Medium4 <= 400)
    }

    @Test
    fun tweenOrSnapCutsUnderReducedMotion() {
        assertTrue(Motion.tweenOrSnap<Float>(Motion.Duration.Medium2, reduced = true) is SnapSpec)
        val spec = Motion.tweenOrSnap<Float>(Motion.Duration.Medium2, delayMillis = 50) as TweenSpec
        assertEquals(Motion.Duration.Medium2, spec.durationMillis)
        assertEquals(350, Motion.totalMillis(spec))
    }

    @Test
    fun springOrSnapCutsUnderReducedMotion() {
        assertTrue(Motion.springOrSnap<Float>(Motion.Springs.SpatialDefault, reduced = true) is SnapSpec)
        val spring = Motion.springOrSnap<Float>(Motion.Springs.SpatialDefault) as SpringSpec
        assertEquals(Motion.Springs.SpatialDefault.dampingRatio, spring.dampingRatio)
        assertEquals(Motion.Springs.SpatialDefault.stiffness, spring.stiffness)
    }

    @Test
    fun effectsSpringsNeverOvershoot() {
        listOf(Motion.Springs.EffectsFast, Motion.Springs.EffectsDefault, Motion.Springs.EffectsSlow).forEach {
            assertEquals(Spring.DampingRatioNoBouncy, it.dampingRatio)
        }
    }

    @Test
    fun spatialSpringsGetSlowerAsThingsGetBigger() {
        with(Motion.Springs) {
            assertTrue(SpatialFast.stiffness > SpatialDefault.stiffness)
            assertTrue(SpatialDefault.stiffness > SpatialSlow.stiffness)
            assertTrue(EffectsFast.stiffness > EffectsDefault.stiffness)
            assertTrue(EffectsDefault.stiffness > EffectsSlow.stiffness)
            // Only the expressive (celebration) flavour may visibly bounce.
            listOf(SpatialFast, SpatialDefault, SpatialSlow).forEach { assertTrue(it.dampingRatio >= 0.85f) }
            assertTrue(ExpressiveFast.dampingRatio < SpatialFast.dampingRatio)
        }
    }
}
