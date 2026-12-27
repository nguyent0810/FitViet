package com.fitviet.app.ui.exercise.motion

import org.junit.Assume.assumeTrue
import org.junit.Test

class MotionDebugTool {
    @Test
    fun dump() {
        val id = System.getenv("MOTION_DEBUG")
        assumeTrue(!id.isNullOrBlank())
        val e = MotionTestData.entries().first { it.request.id == id }
        val rt = MotionRuntime(MotionPatterns.build(e.request))
        val from = System.getenv("MOTION_T0")?.toFloat() ?: 0f
        val to = System.getenv("MOTION_T1")?.toFloat() ?: rt.clip.cycleSeconds
        var t = from
        while (t <= to) {
            val p = rt.clip.poseAt(t)
            val sk = PoseSolver.solve(p, rt.spec.equipment)
            val a = JointAngles.of(sk)
            val r = sk.limb(Limb.LEG_R)
            println("t=%.2f pelvis=(%.1f,%.1f) lean=%.1f knee=(%.1f,%.1f) ankle=(%.1f,%.1f) kneeFlex=%.0f dorsi=%.0f hip=%.0f elbow=%.0f reachA=%.2f footPitch=%.0f hand=(%.1f,%.1f,%.1f) ik=%s".format(
                t, sk.pelvis.x, sk.pelvis.y, p.lean, r.mid.x, r.mid.y, r.end.x, r.end.y, a.kneeFlex[0], a.ankleDorsi[0], a.hipFlex[0], a.elbowFlex[0], sk.limb(Limb.ARM_R).reachError, p.legR.endPitch, sk.limb(Limb.ARM_R).end.x, sk.limb(Limb.ARM_R).end.y, sk.limb(Limb.ARM_R).end.z, p.armR.ik))
            t += (System.getenv("MOTION_DT")?.toFloat() ?: 0.05f)
        }
    }
}
