package com.fitviet.app.ui.share

import com.fitviet.app.domain.MuscleGroup
import java.text.Normalizer
import java.time.LocalDate

/** The three looks of a share card (plan W1-A). */
enum class ShareTemplate { SUMMARY, PR, MINIMAL }

/** Output size. Both are 1080 px wide: a full-screen story and a 4:5 feed post. */
enum class ShareRatio(val widthPx: Int, val heightPx: Int) {
    STORY(1080, 1920),
    POST(1080, 1350),
}

/** Card background, chosen in the sheet independently of the app theme. */
enum class ShareTheme { DARK, LIGHT }

/** Everything the sheet can change, in one value. */
data class ShareCardStyle(
    val template: ShareTemplate = ShareTemplate.SUMMARY,
    val ratio: ShareRatio = ShareRatio.STORY,
    val theme: ShareTheme = ShareTheme.DARK,
)

/** One personal record on a card. [reps] is set for a bodyweight record (weight 0), where the reps
 * are the record. */
data class SharePr(val exerciseName: String, val weightKg: Double, val reps: Int? = null) {
    val isBodyweight: Boolean get() = weightKg <= 0.0
}

/** Raw facts about a finished session (or a single PR), before card rules are applied. */
data class ShareCardInput(
    val sessionTitle: String,
    val date: LocalDate,
    val durationSeconds: Int,
    val totalVolumeKg: Double,
    val workingSets: Int,
    val totalReps: Int,
    val prs: List<SharePr>,
    val muscles: List<MuscleGroup>,
    val weekStreak: Int,
)

/** What the headline number of a card counts. A session with no external load (push-ups, pull-ups)
 * has 0 kg, so it shows reps instead of an embarrassing "0 kg". */
enum class HeadlineStat { VOLUME, REPS }

/**
 * A share card's content after the card rules (plan W1-A):
 * - names are shortened so a long Vietnamese session or exercise name never breaks the layout;
 * - at most [MAX_PRS] records, the heaviest first, with the rest counted in [morePrs];
 * - at most [MAX_MUSCLES] muscle groups;
 * - no body weight anywhere (the input has no field for it on purpose);
 * - the week streak only when it is at least one week.
 */
data class ShareCardModel(
    val title: String,
    val date: LocalDate,
    val durationMinutes: Int,
    val totalVolumeKg: Double,
    val workingSets: Int,
    val totalReps: Int,
    val headline: HeadlineStat,
    val prs: List<SharePr>,
    val morePrs: Int,
    val muscles: List<MuscleGroup>,
    val weekStreak: Int?,
) {
    val hasPr: Boolean get() = prs.isNotEmpty()
    val topPr: SharePr? get() = prs.firstOrNull()

    /** Templates that make sense for this content: the PR card needs a record. */
    val availableTemplates: List<ShareTemplate>
        get() = if (hasPr) ShareTemplate.entries else ShareTemplate.entries - ShareTemplate.PR

    /** [style] with a template this content supports (falls back to the summary). */
    fun coerce(style: ShareCardStyle): ShareCardStyle =
        if (style.template in availableTemplates) style else style.copy(template = ShareTemplate.SUMMARY)

    companion object {
        const val MAX_TITLE_CHARS = 30
        const val MAX_EXERCISE_CHARS = 26
        const val MAX_PRS = 3
        const val MAX_MUSCLES = 4

        fun from(input: ShareCardInput): ShareCardModel {
            val sortedPrs = input.prs
                .filter { it.exerciseName.isNotBlank() && (it.weightKg > 0.0 || (it.reps ?: 0) > 0) }
                .sortedWith(compareByDescending<SharePr> { it.weightKg }.thenByDescending { it.reps ?: 0 })
            return ShareCardModel(
                title = shorten(input.sessionTitle.trim(), MAX_TITLE_CHARS),
                date = input.date,
                durationMinutes = ((input.durationSeconds.coerceAtLeast(0) + 30) / 60),
                totalVolumeKg = input.totalVolumeKg.coerceAtLeast(0.0),
                workingSets = input.workingSets.coerceAtLeast(0),
                totalReps = input.totalReps.coerceAtLeast(0),
                headline = if (input.totalVolumeKg >= 1.0) HeadlineStat.VOLUME else HeadlineStat.REPS,
                prs = sortedPrs.take(MAX_PRS).map { it.copy(exerciseName = shorten(it.exerciseName.trim(), MAX_EXERCISE_CHARS)) },
                morePrs = (sortedPrs.size - MAX_PRS).coerceAtLeast(0),
                muscles = input.muscles.distinct().take(MAX_MUSCLES),
                weekStreak = input.weekStreak.takeIf { it >= 1 },
            )
        }

        /** A single-record card, opened from a PR row outside the finish screen. */
        fun forRecord(pr: SharePr, date: LocalDate, weekStreak: Int): ShareCardModel = from(
            ShareCardInput(
                sessionTitle = pr.exerciseName,
                date = date,
                durationSeconds = 0,
                totalVolumeKg = 0.0,
                workingSets = 0,
                totalReps = 0,
                prs = listOf(pr),
                muscles = emptyList(),
                weekStreak = weekStreak,
            ),
        )

        /**
         * Shortens [text] to at most [max] characters, cutting at a word boundary when one is close,
         * and ends it with "…". Counts code points, so a precomposed Vietnamese letter ("ễ") is one
         * character and is never split from its marks.
         */
        fun shorten(text: String, max: Int): String {
            val collapsed = Normalizer.normalize(text, Normalizer.Form.NFC).replace(Regex("\\s+"), " ")
            if (collapsed.codePointCount(0, collapsed.length) <= max) return collapsed
            val limit = collapsed.offsetByCodePoints(0, max - 1)
            val head = collapsed.substring(0, limit)
            val lastSpace = head.lastIndexOf(' ')
            val cut = if (lastSpace >= max / 2) head.substring(0, lastSpace) else head
            return cut.trimEnd(' ', ',', '·', '-', '–') + "…"
        }
    }
}
