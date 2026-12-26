package com.fitviet.app.util

import com.fitviet.app.data.local.entity.ProgramEntity
import com.fitviet.app.domain.ProgramPresets
import com.fitviet.app.domain.ProgramTransfer
import com.fitviet.app.domain.ProgramTransferData
import com.fitviet.app.domain.ProgramTransferDay
import com.fitviet.app.domain.ProgramTransferExercise
import java.io.IOException
import java.io.InputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/** W2-I — the reader behind the import preview: broken, too large, newer, unreadable, duplicate. */
class ProgramFileReadTest {
    private val data = ProgramTransferData(
        titleVi = "Lịch của Minh",
        durationWeeks = 6,
        sessionsPerWeek = 3,
        level = "Trung cấp",
        equipment = "Phòng gym",
        days = listOf(ProgramTransferDay(1, "Full Body A", false, listOf(ProgramTransferExercise("Squat", 3, 8, 10)))),
    )

    @Test
    fun `a valid file is ready`() {
        val result = readProgramFile { ProgramTransfer.encode(data).byteInputStream() }
        assertEquals(ProgramFileReadResult.Ready(data), result)
    }

    @Test
    fun `a damaged file is invalid`() {
        assertSame(ProgramFileReadResult.Invalid, readProgramFile { ProgramTransfer.encode(data).dropLast(20).byteInputStream() })
        assertSame(ProgramFileReadResult.Invalid, readProgramFile { ByteArray(0).inputStream() })
        assertSame(ProgramFileReadResult.Invalid, readProgramFile { "\u0000\u0001binary".byteInputStream() })
    }

    @Test
    fun `a file over the limit is too large and is not read whole`() {
        var bytesRead = 0L
        val endless = object : InputStream() {
            override fun read(): Int = 'a'.code.also { bytesRead++ }
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                b.fill('a'.code.toByte(), off, off + len)
                bytesRead += len
                return len
            }
        }
        assertSame(ProgramFileReadResult.TooLarge, readProgramFile(maxBytes = 64 * 1024) { endless })
        assert(bytesRead <= 64 * 1024 + 8 * 1024) { "read $bytesRead bytes" }
    }

    @Test
    fun `a file from a newer FitViet is reported with its version`() {
        val newer = """{"format":"fitviet-program-v1","schemaVersion":${ProgramTransfer.SCHEMA_VERSION + 1}}"""
        assertEquals(ProgramFileReadResult.NewerVersion(ProgramTransfer.SCHEMA_VERSION + 1), readProgramFile { newer.byteInputStream() })
    }

    @Test
    fun `a file that can't be opened is unreadable`() {
        assertSame(ProgramFileReadResult.Unreadable, readProgramFile { null })
        assertSame(ProgramFileReadResult.Unreadable, readProgramFile { throw IOException("gone") })
        assertSame(ProgramFileReadResult.Unreadable, readProgramFile { throw SecurityException("revoked") })
    }

    private fun program(title: String, sessions: Int = 3, id: Long = 1) = ProgramEntity(
        id = id, titleVi = title, imageAsset = "", durationWeeks = 6, sessionsPerWeek = sessions, level = "Trung cấp",
        equipment = "Phòng gym", tags = emptyList(),
    )

    @Test
    fun `a built-in program is a duplicate by preset key, whatever the file calls it`() {
        val builtIn = program(ProgramPresets.forKey("ppl_6")!!.titleVi, sessions = 6, id = 5)
        val file = data.copy(titleVi = "Đẩy · Kéo · Chân 6 buổi", sessionsPerWeek = 6, presetKey = "ppl_6")
        assertEquals(builtIn, findDuplicateProgram(file, listOf(program("Khác", id = 1), builtIn)))
    }

    @Test
    fun `an old file of a built-in program (no preset key) is matched by its storage title`() {
        val builtIn = program("Upper/Lower 4 buổi", sessions = 4, id = 9)
        val file = data.copy(titleVi = "Upper/Lower 4 buổi", sessionsPerWeek = 4)
        assertEquals(builtIn, findDuplicateProgram(file, listOf(builtIn)))
    }

    @Test
    fun `an imported program is a duplicate when title (accents and case ignored) and days match`() {
        val existing = program("lich cua MINH", sessions = 3)
        assertEquals(existing, findDuplicateProgram(data, listOf(existing)))
        assertNull(findDuplicateProgram(data, listOf(program("lich cua MINH", sessions = 4))))
        assertNull(findDuplicateProgram(data, listOf(program("Lịch của Lan"))))
    }

    @Test
    fun `copy titles count up past the ones already taken`() {
        assertEquals("Lịch (2)", nextCopyTitle("Lịch", listOf("Lịch")))
        assertEquals("Lịch (4)", nextCopyTitle("Lịch", listOf("Lịch", "Lịch (2)", "Lịch (3)")))
        assertEquals("Lịch (3)", nextCopyTitle("Lịch (2)", listOf("Lịch", "Lịch (2)")))
    }

    @Test
    fun `exported files carry the fitviet json extension`() {
        assertEquals("Đẩy · Kéo · Chân 6 buổi.fitviet.json", programFileName("Đẩy · Kéo · Chân 6 buổi"))
    }
}
