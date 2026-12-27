package com.fitviet.app.ui.exercise.motion

import org.junit.Assume.assumeTrue
import org.junit.Test

class MotionOpsCountTool {
    @Test
    fun count() {
        assumeTrue(System.getenv("MOTION_COUNT") != null)
        for (e in MotionTestData.entries()) {
            val rt = MotionRuntime(MotionPatterns.build(e.request))
            val sc = rt.scene(rt.clip.cycleSeconds * 0.3f)
            val byKind = sc.ops.groupingBy { when { it.radial != null -> "radial"; it.gradient != null -> "linear"; it.stroke > 0f -> "stroke"; else -> "solid" } }.eachCount()
            println("${e.request.id}: ops=${sc.ops.size} clips=${sc.ops.count { it.clip != null }} $byKind")
        }
    }
}
