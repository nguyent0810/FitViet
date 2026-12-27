package com.fitviet.app.domain

/**
 * P1-7 — "common mistakes" live inside [com.fitviet.app.data.local.entity.ExerciseEntity.instructions]
 * (no schema change): an entry starting with [MISTAKE_PREFIX] is a mistake, every other entry is a
 * technique step. The prefix keeps the text readable on any screen that shows the raw list.
 *
 * R2 library expansion — catalog instructions follow one template: a starting position line
 * ([SETUP_PREFIX]), the steps, one breathing line ([BREATHING_PREFIX]) and the mistakes. The English
 * column (`instructionsEn`) uses the English prefixes. Older lists without these lines are all steps.
 */
object ExerciseInstructions {
    const val MISTAKE_PREFIX = "Lỗi thường gặp: "
    const val SETUP_PREFIX = "Tư thế bắt đầu: "
    const val BREATHING_PREFIX = "Hơi thở: "
    const val MISTAKE_PREFIX_EN = "Common mistake: "
    const val SETUP_PREFIX_EN = "Setup: "
    const val BREATHING_PREFIX_EN = "Breathing: "

    data class Split(
        val steps: List<String>,
        val mistakes: List<String>,
        /** The starting position, when the list has one. */
        val setup: String? = null,
        /** The breathing cue, when the list has one. */
        val breathing: String? = null,
    )

    fun mistake(text: String): String = MISTAKE_PREFIX + text

    fun split(instructions: List<String>): Split {
        val steps = mutableListOf<String>()
        val mistakes = mutableListOf<String>()
        var setup: String? = null
        var breathing: String? = null
        for (line in instructions) {
            when {
                line.startsWith(MISTAKE_PREFIX) -> mistakes += line.removePrefix(MISTAKE_PREFIX).trim()
                line.startsWith(MISTAKE_PREFIX_EN) -> mistakes += line.removePrefix(MISTAKE_PREFIX_EN).trim()
                line.startsWith(SETUP_PREFIX) && setup == null -> setup = line.removePrefix(SETUP_PREFIX).trim()
                line.startsWith(SETUP_PREFIX_EN) && setup == null -> setup = line.removePrefix(SETUP_PREFIX_EN).trim()
                line.startsWith(BREATHING_PREFIX) && breathing == null -> breathing = line.removePrefix(BREATHING_PREFIX).trim()
                line.startsWith(BREATHING_PREFIX_EN) && breathing == null -> breathing = line.removePrefix(BREATHING_PREFIX_EN).trim()
                else -> steps += line
            }
        }
        return Split(
            steps = steps,
            mistakes = mistakes.filter { it.isNotEmpty() },
            setup = setup?.takeIf { it.isNotEmpty() },
            breathing = breathing?.takeIf { it.isNotEmpty() },
        )
    }
}
