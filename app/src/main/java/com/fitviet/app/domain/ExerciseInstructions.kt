package com.fitviet.app.domain

/**
 * P1-7 — "common mistakes" live inside [com.fitviet.app.data.local.entity.ExerciseEntity.instructions]
 * (no schema change): an entry starting with [MISTAKE_PREFIX] is a mistake, every other entry is a
 * technique step. The prefix keeps the text readable on any screen that shows the raw list.
 */
object ExerciseInstructions {
    const val MISTAKE_PREFIX = "Lỗi thường gặp: "

    data class Split(val steps: List<String>, val mistakes: List<String>)

    fun mistake(text: String): String = MISTAKE_PREFIX + text

    fun split(instructions: List<String>): Split {
        val (mistakes, steps) = instructions.partition { it.startsWith(MISTAKE_PREFIX) }
        return Split(
            steps = steps,
            mistakes = mistakes.map { it.removePrefix(MISTAKE_PREFIX).trim() }.filter { it.isNotEmpty() },
        )
    }
}
