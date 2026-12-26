package com.fitviet.app.ui.common.musclemap

import com.fitviet.app.domain.MuscleRegion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BodyPathDataTest {
    private val number = Regex("-?\\d+(?:\\.\\d+)?")

    @Test
    fun `mirror flips x and keeps y`() {
        assertEquals("M 190,8 C 180,10 170,20 160,30 L 100,40 Z", BodyPathMirror.mirror("M10,8 C20,10 30,20 40,30 L100,40 Z", 200f))
        assertEquals("M 99.5,1", BodyPathMirror.mirror("M100.5,1", 200f))
    }

    @Test
    fun `every muscle is drawn on the front or the back`() {
        val drawn = BodyPathData.FRONT.keys + BodyPathData.BACK.keys
        assertEquals(MuscleRegion.entries.toSet(), drawn)
    }

    @Test
    fun `all path data is absolute, in bounds and on the authored half`() {
        val all = listOf(BodyPathData.SILHOUETTE) + BodyPathData.FRONT.values.flatten() + BodyPathData.BACK.values.flatten() +
            BodyPathData.FRONT_DETAIL + BodyPathData.BACK_DETAIL
        all.forEach { d ->
            assertTrue("relative command in $d", d.none { it in "mlczhvsqta" })
            val values = number.findAll(d).map { it.value.toFloat() }.toList()
            assertEquals("odd coordinate count in $d", 0, values.size % 2)
            values.chunked(2).forEach { (x, y) ->
                assertTrue("x out of half in $d", x in 0f..101f)
                assertTrue("y out of bounds in $d", y in 0f..BodyPathData.HEIGHT)
            }
            // Mirroring twice is the identity.
            assertEquals(BodyPathMirror.mirror(d, 200f), BodyPathMirror.mirror(BodyPathMirror.mirror(BodyPathMirror.mirror(d, 200f), 200f), 200f))
        }
    }
}
