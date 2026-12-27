package com.fitviet.app.ui.exercise.motion

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionMathAndIkTest {

    @Test
    fun `easings start at 0, end at 1 and never run backwards`() {
        for (e in Easing.entries) {
            assertEquals(0f, e.apply(0f), 1e-6f)
            assertEquals(1f, e.apply(1f), 1e-6f)
            var prev = 0f
            for (i in 1..100) {
                val v = e.apply(i / 100f)
                assertTrue("$e not monotonic at $i", v >= prev - 1e-6f)
                prev = v
            }
        }
    }

    @Test
    fun `in-out easing has zero velocity at both turnarounds`() {
        val h = 1e-3f
        assertTrue(Easing.IN_OUT.apply(h) / h < 0.01f)
        assertTrue((1f - Easing.IN_OUT.apply(1f - h)) / h < 0.01f)
    }

    @Test
    fun `rotations are orthonormal and compose`() {
        val m = Mat3.rotY(33f) * Mat3.rotZ(-71f) * Mat3.rotX(12f)
        assertEquals(1f, m.xAxis.length, 1e-5f)
        assertEquals(1f, m.yAxis.length, 1e-5f)
        assertEquals(0f, m.xAxis dot m.yAxis, 1e-5f)
        // rotZ(+90) turns forward (x) into up (y).
        val v = Mat3.rotZ(90f) * Vec3.X
        assertEquals(0f, v.x, 1e-5f)
        assertEquals(1f, v.y, 1e-5f)
        val r = Mat3.axisAngle(Vec3(0f, 0f, 1f), 90f) * Vec3.X
        assertEquals(1f, r.y, 1e-5f)
    }

    @Test
    fun `two-bone IK reaches a reachable target exactly and keeps bone lengths`() {
        val root = Vec3(0f, 100f, 0f)
        val targets = listOf(Vec3(20f, 40f, 5f), Vec3(-30f, 70f, -10f), Vec3(0f, 20f, 0f), Vec3(50f, 100f, 20f))
        for (t in targets) {
            val ik = PoseSolver.twoBoneIk(root, t, 44f, 43f, Vec3.X)
            assertEquals(0f, ik.end.distanceTo(t), 1e-3f)
            assertEquals(44f, ik.mid.distanceTo(root), 1e-3f)
            assertEquals(43f, ik.end.distanceTo(ik.mid), 1e-3f)
            assertEquals(0f, ik.reachError, 1e-4f)
        }
    }

    @Test
    fun `IK bends towards the pole`() {
        val root = Vec3(0f, 100f, 0f)
        val target = Vec3(0f, 30f, 0f)
        val knee = PoseSolver.twoBoneIk(root, target, 44f, 43f, Vec3.X).mid
        assertTrue("knee should point forward (+x), was $knee", knee.x > 5f)
        val elbow = PoseSolver.twoBoneIk(root, target, 44f, 43f, -Vec3.X).mid
        assertTrue(elbow.x < -5f)
    }

    @Test
    fun `an unreachable target straightens the limb and reports the miss`() {
        val root = Vec3.ZERO
        val ik = PoseSolver.twoBoneIk(root, Vec3(0f, -100f, 0f), 44f, 43f, Vec3.X)
        assertEquals(13f, ik.reachError, 0.05f)
        assertEquals(87f, ik.end.distanceTo(root), 0.01f)
    }

    @Test
    fun `grounded feet sit exactly on the floor whatever their pitch`() {
        for (pitch in listOf(0f, 20f, 55f, 72f)) {
            val pose = Pose(pelvis = Vec3(0f, 80f, 0f), legR = LimbPose.foot(5f, 12f, pitch = pitch), legL = LimbPose.foot(5f, 12f, pitch = pitch))
            val sk = PoseSolver.solve(pose, emptyList())
            val l = sk.limb(Limb.LEG_R)
            val lowest = minOf((l.end + l.endFrame * Body.HEEL).y, (l.end + l.endFrame * Body.BALL).y, (l.end + l.endFrame * Body.TOE).y)
            assertEquals("pitch $pitch", 0f, lowest, 1e-3f)
        }
    }

    @Test
    fun `left side mirrors the right`() {
        val pose = Pose(pelvis = Vec3(0f, 90f, 0f), legR = LimbPose.foot(4f, 14f), legL = LimbPose.foot(4f, 14f), armR = LimbPose.armFk(40f, 20f, 60f), armL = LimbPose.armFk(40f, 20f, 60f))
        val sk = PoseSolver.solve(pose, emptyList())
        for ((r, l) in listOf(Limb.ARM_R to Limb.ARM_L, Limb.LEG_R to Limb.LEG_L)) {
            val a = sk.limb(r).end
            val b = sk.limb(l).end
            assertEquals(a.x, b.x, 1e-3f)
            assertEquals(a.y, b.y, 1e-3f)
            assertEquals(a.z, -b.z, 1e-3f)
        }
    }

    @Test
    fun `FK arm bend moves the hand forward and up (elbow flexion)`() {
        val straight = PoseSolver.solve(Pose(pelvis = Vec3(0f, 90f, 0f)).arms(LimbPose.armFk(0f, 0f, 0f)), emptyList()).limb(Limb.ARM_R)
        val bent = PoseSolver.solve(Pose(pelvis = Vec3(0f, 90f, 0f)).arms(LimbPose.armFk(0f, 0f, 90f)), emptyList()).limb(Limb.ARM_R)
        assertTrue(bent.end.x > straight.end.x + 20f)
        assertTrue(bent.end.y > straight.end.y + 20f)
        assertEquals(90f, angleBetween(bent.mid - bent.root, bent.end - bent.mid), 0.01f)
    }

    @Test
    fun `projected shapes wind counter-clockwise so merged paths never cancel`() {
        fun signedArea(p: PathData): Float {
            // Polygon through the on-curve points (good enough for orientation).
            val xs = ArrayList<Float>(); val ys = ArrayList<Float>()
            var i = 0
            for (c in 0 until p.cmdCount) {
                when (p.cmds[c]) {
                    PathData.MOVE, PathData.LINE -> { xs += p.pts[i]; ys += p.pts[i + 1]; i += 2 }
                    PathData.CUBIC -> { xs += p.pts[i + 4]; ys += p.pts[i + 5]; i += 6 }
                }
            }
            var a = 0f
            for (k in xs.indices) { val n = (k + 1) % xs.size; a += xs[k] * ys[n] - xs[n] * ys[k] }
            return a / 2f
        }
        val cap = PathData().also { Shapes.capsule(it, 0f, 0f, 8f, 40f, -10f, 5f) }
        val ell = PathData().also { Shapes.ellipse(it, 0f, 0f, 10f, 4f, 0.7f) }
        val proj = Projector(Camera(yaw = 30f, pitch = 10f))
        val ellipsoid = PathData().also { Shapes.ellipsoid(it, proj, Vec3(1f, 2f, 3f), Mat3.rotZ(20f), 5f, 9f, 3f) }
        val band = PathData().also { Shapes.cylinderBody(it, proj, Vec3.ZERO, Vec3(0f, 0f, 50f), 2f) }
        for ((name, p) in listOf("capsule" to cap, "ellipse" to ell, "ellipsoid" to ellipsoid, "cylinder" to band)) {
            assertTrue("$name area ${signedArea(p)}", signedArea(p) > 0f)
        }
    }

    @Test
    fun `projected sphere stays a circle of the same radius from any camera`() {
        val proj = Projector(Camera(yaw = 47f, pitch = 18f))
        val p = PathData()
        val long = Shapes.ellipsoid(p, proj, Vec3(3f, 4f, 5f), Mat3.rotY(20f), 7f, 7f, 7f)
        assertEquals(7f, long, 1e-3f)
    }

    @Test
    fun `framing fits bounds inside the box with padding`() {
        val f = MotionFrame.fit(Bounds(-50f, 0f, 50f, 200f), 400f, 400f, 0.05f)
        // Height-limited: 200 cm into 360 px.
        assertEquals(1.8f, f.scale, 1e-4f)
        val top = -200f * f.scale + f.dy
        val bottom = 0f * f.scale + f.dy
        assertEquals(20f, top, 1e-3f)
        assertEquals(380f, bottom, 1e-3f)
        assertTrue(abs((-50f * f.scale + f.dx) - (400f - (50f * f.scale + f.dx))) < 1e-3f)
    }
}
