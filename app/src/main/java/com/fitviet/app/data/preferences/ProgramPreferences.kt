package com.fitviet.app.data.preferences

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * W2-I — which program the current monthly plan was started from, so the Giáo án list can mark it
 * "Đang theo" and its detail screen offers "Mở lịch tháng" instead of "Bắt đầu". Kept outside Room
 * (the schema belongs to W2-G this wave). Both ids are sync uuids, never row ids, so a reset or a
 * restore can't make a stale entry point at a different row: the mark only counts while
 * [StartedProgram.planUuid] is still the active plan's uuid.
 */
data class StartedProgram(val programUuid: String, val planUuid: String)

interface StartedProgramStore {
    val started: StateFlow<StartedProgram?>

    fun record(started: StartedProgram)

    /** For tests and previews: forgets everything when the process ends. */
    class InMemory(initial: StartedProgram? = null) : StartedProgramStore {
        private val state = MutableStateFlow(initial)
        override val started: StateFlow<StartedProgram?> = state.asStateFlow()

        override fun record(started: StartedProgram) {
            state.value = started
        }
    }
}

class ProgramPreferences(context: Context) : StartedProgramStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())
    override val started: StateFlow<StartedProgram?> = state.asStateFlow()

    override fun record(started: StartedProgram) {
        prefs.edit {
            putString(KEY_PROGRAM_UUID, started.programUuid)
            putString(KEY_PLAN_UUID, started.planUuid)
        }
        state.value = started
    }

    private fun read(): StartedProgram? {
        val program = prefs.getString(KEY_PROGRAM_UUID, null) ?: return null
        val plan = prefs.getString(KEY_PLAN_UUID, null) ?: return null
        return StartedProgram(program, plan)
    }

    private companion object {
        const val PREFS_NAME = "programs"
        const val KEY_PROGRAM_UUID = "started_program_uuid"
        const val KEY_PLAN_UUID = "started_plan_uuid"
    }
}
