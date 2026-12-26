package com.fitviet.app.domain

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** W2-I — schemaVersion and presetKey in program files. */
class ProgramFileVersionTest {
    private val sample = ProgramTransferData(
        titleVi = "Push Pull Legs 6 buổi",
        durationWeeks = 12,
        sessionsPerWeek = 6,
        level = "Nâng cao",
        equipment = "Phòng gym",
        days = listOf(
            ProgramTransferDay(1, "Push", false, listOf(ProgramTransferExercise("Đẩy ngực tạ đòn", 4, 8, 12))),
            ProgramTransferDay(7, "Nghỉ", true, emptyList()),
        ),
        goal = TrainingGoal.HYPERTROPHY.name,
        splitTemplate = SplitTemplate.PPL.name,
        presetKey = "ppl_6",
    )

    @Test
    fun `encode writes the current schema version and the preset key, and round-trips`() {
        val json = ProgramTransfer.encode(sample)
        val root = JSONObject(json)
        assertEquals(ProgramTransfer.SCHEMA_VERSION, root.getInt("schemaVersion"))
        assertEquals("ppl_6", root.getString("presetKey"))
        assertEquals(ProgramFileContent.Valid(sample), ProgramTransfer.inspect(json))
    }

    @Test
    fun `a file from before W2-I (no schemaVersion, no presetKey) still imports as version 1`() {
        val old = JSONObject(ProgramTransfer.encode(sample.copy(presetKey = null))).apply { remove("schemaVersion") }.toString()
        assertEquals(ProgramFileContent.Valid(sample.copy(presetKey = null)), ProgramTransfer.inspect(old))
    }

    @Test
    fun `a file from a newer app is reported as such, even if its other fields changed`() {
        val newer = """{"format":"fitviet-program-v1","schemaVersion":7,"somethingNew":{"x":1}}"""
        assertEquals(ProgramFileContent.NewerVersion(7), ProgramTransfer.inspect(newer))
        assertNull(ProgramTransfer.decode(newer))
    }

    @Test
    fun `a bad schemaVersion is invalid, not newer`() {
        val base = JSONObject(ProgramTransfer.encode(sample))
        assertEquals(ProgramFileContent.Invalid, ProgramTransfer.inspect(JSONObject(base.toString()).put("schemaVersion", "two").toString()))
        assertEquals(ProgramFileContent.Invalid, ProgramTransfer.inspect(JSONObject(base.toString()).put("schemaVersion", 0).toString()))
    }

    @Test
    fun `corrupt or foreign files are invalid`() {
        assertEquals(ProgramFileContent.Invalid, ProgramTransfer.inspect(""))
        assertEquals(ProgramFileContent.Invalid, ProgramTransfer.inspect("{\"format\":\"fitviet-program-v1\""))
        assertEquals(ProgramFileContent.Invalid, ProgramTransfer.inspect("""{"format":"other","schemaVersion":99}"""))
        assertEquals(ProgramFileContent.Invalid, ProgramTransfer.inspect("[1,2,3]"))
    }

    @Test
    fun `an unknown preset key is dropped, the program still imports`() {
        val json = JSONObject(ProgramTransfer.encode(sample)).put("presetKey", "not_a_preset").toString()
        val content = ProgramTransfer.inspect(json)
        assertTrue(content is ProgramFileContent.Valid)
        assertNull((content as ProgramFileContent.Valid).data.presetKey)
    }
}
