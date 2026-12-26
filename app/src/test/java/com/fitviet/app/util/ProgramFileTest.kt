package com.fitviet.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgramFileTest {
    @Test
    fun `text within the limit is read whole, across several buffers`() {
        val text = "Giáo án ".repeat(5_000)
        assertEquals(text, text.byteInputStream().readTextUpTo(text.toByteArray().size))
    }

    @Test
    fun `text over the limit is refused`() {
        assertNull(ByteArray(10_001).inputStream().readTextUpTo(10_000))
    }

    @Test
    fun `file name keeps the title but drops characters file systems reject`() {
        assertEquals("Tăng cơ toàn thân 8 tuần.fitviet.json", programFileName("Tăng cơ toàn thân 8 tuần"))
        assertEquals("Ngực Vai A.fitviet.json", programFileName("Ngực/Vai\\ \n\"A\"?"))
        assertEquals("FitViet.fitviet.json", programFileName(" /// "))
    }
}
