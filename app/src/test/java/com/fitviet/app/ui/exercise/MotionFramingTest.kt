package com.fitviet.app.ui.exercise

import com.fitviet.app.ui.exercise.motion.Bounds
import com.fitviet.app.ui.exercise.motion.Camera
import com.fitviet.app.ui.exercise.motion.Ink
import com.fitviet.app.ui.exercise.motion.MotionClip
import com.fitviet.app.ui.exercise.motion.MotionRuntime
import com.fitviet.app.ui.exercise.motion.MotionTestData
import com.fitviet.app.ui.exercise.motion.Op
import com.fitviet.app.ui.exercise.motion.PathData
import com.fitviet.app.ui.exercise.motion.Scene
import com.fitviet.app.ui.exercise.motion.bounds
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** r2-motion-polish — compact thumbnail framing and the hero's lying "front" camera ([MotionFraming]). */
class MotionFramingTest {

    private fun rect(x0: Float, y0: Float, x1: Float, y1: Float, ink: Ink, framed: Boolean = true) =
        Op(PathData().apply { moveTo(x0, y0); lineTo(x1, y0); lineTo(x1, y1); lineTo(x0, y1); close() }, ink, framed = framed)

    private val specs by lazy { MotionTestData.resolved().filter { it.ok }.associate { it.row.key to it.spec!! } }

    @Test
    fun `compact framing keeps the figure and the equipment next to it, and crops far equipment`() {
        val scene = Scene(listOf(
            rect(0f, 0f, 40f, 180f, Ink.BODY),
            rect(-10f, 100f, 50f, 110f, Ink.METAL), // a bar in the hands: kept whole
            rect(30f, 150f, 200f, 160f, Ink.FRAME), // a lever arm reaching far right: cropped
            rect(-300f, 0f, -290f, 250f, Ink.FRAME, framed = false), // scenery: never framed
        ))
        val b = MotionFraming.compactBounds(scene, scene.bounds())
        val margin = MotionFraming.COMPACT_MARGIN * 180f
        assertEquals(-10f, b.minX, 0.01f)
        assertEquals(40f + margin, b.maxX, 0.01f)
        assertEquals(0f, b.minY, 0.01f)
        assertEquals(180f, b.maxY, 0.01f)
    }

    @Test
    fun `compact framing of a scene without a figure falls back`() {
        val fallback = Bounds(0f, 0f, 1f, 1f)
        assertEquals(fallback, MotionFraming.compactBounds(Scene(listOf(rect(0f, 0f, 9f, 9f, Ink.METAL))), fallback))
    }

    @Test
    fun `compact framing never shrinks the figure and enlarges it for tall machines`() {
        var bigger = 0
        for (key in listOf("machine-high-row", "machine-lat-pulldown", "landmine-squat", "barbell-squat", "cable-fly", "pushups")) {
            val rt = MotionRuntime(specs.getValue(key))
            val engine = rt.staticBounds
            val compact = MotionFraming.compactBounds(rt.still, engine)
            assertTrue("$key: compact framing is inside the engine's", compact.width <= engine.width + 0.01f && compact.height <= engine.height + 0.01f)
            if (maxOf(compact.width, compact.height) < 0.9f * maxOf(engine.width, engine.height)) bigger++
        }
        assertTrue("the tall machines get a bigger figure", bigger >= 3)
    }

    @Test
    fun `lying exercises are viewed from the feet, standing ones are not`() {
        for (key in listOf("dumbbell-bench-press", "barbell-bench-press", "crunches", "lying-leg-curls", "superman", "barbell-glute-bridge")) {
            assertNotNull(key, MotionFraming.feetEndYaw(MotionClip(specs.getValue(key)).staticSkeleton()))
        }
        for (key in listOf("barbell-squat", "dumbbell-shoulder-press", "lateral-raise")) {
            assertNull(key, MotionFraming.feetEndYaw(MotionClip(specs.getValue(key)).staticSkeleton()))
        }
    }

    @Test
    fun `from the feet end the head is farther from the viewer than the feet`() {
        val spec = specs.getValue("dumbbell-bench-press")
        val sk = MotionClip(spec).staticSkeleton()
        val yaw = Math.toRadians(MotionFraming.feetEndYaw(sk)!!.toDouble())
        val toViewer = doubleArrayOf(kotlin.math.sin(yaw), kotlin.math.cos(yaw))
        fun depth(x: Float, z: Float) = x * toViewer[0] + z * toViewer[1]
        assertTrue(depth(sk.head.x, sk.head.z) < depth(sk.pelvis.x, sk.pelvis.z))
    }

    @Test
    fun `hero camera raises the lying front view and leaves other presets alone`() {
        val authored = Camera(yaw = -34f, pitch = 20f)
        val front = MotionFraming.heroCamera(MotionAngle.FRONT, authored, lyingFeetYaw = 90f)!!
        assertEquals(90f, front.yaw, 0f)
        assertEquals(MotionFraming.LYING_FRONT_PITCH, front.pitch, 0f)
        assertNull("the authored preset keeps the authored camera", MotionFraming.heroCamera(MotionAngle.SIDE, authored, 90f))
        assertEquals(35f, MotionFraming.heroCamera(MotionAngle.QUARTER, authored, 90f)!!.yaw, 0f)
        val standing = MotionFraming.heroCamera(MotionAngle.FRONT, Camera(yaw = 22f, pitch = 8f), null)!!
        assertEquals(90f, standing.yaw, 0f)
        assertEquals(8f, standing.pitch, 0f)
        assertTrue(abs(front.zoom - authored.zoom) < 1e-6f)
    }
}
