package com.fitviet.app.workoutlive

import android.content.Context
import com.fitviet.app.R
import java.util.Locale
import kotlin.math.roundToLong

/** Everything the notification shows, resolved to text and wall-clock times. Pure data. */
data class LiveNotificationContent(
    val title: String,
    val text: String,
    /** The session title, shown in the header row. */
    val subText: String,
    /** Wall-clock base of the system chronometer: the rest deadline (counting down) or the session
     * start (counting up). */
    val chronometerBaseWallMillis: Long,
    val chronometerCountDown: Boolean,
    /** Status-bar chip text of a promoted notification ("Set 3/4"); null lets the chip show the
     * chronometer instead (the rest countdown). */
    val shortCriticalText: String?,
    /** "+15 giây" and "Bỏ qua". */
    val showRestActions: Boolean,
    val progress: Int,
    val progressMax: Int,
    /** Progress-bar segments, one per block (API 36 ProgressStyle). Their sum is [progressMax]. */
    val segments: List<Int>,
    val isResting: Boolean,
)

/** The user-visible templates, so [LiveNotificationMapper] stays a pure function. */
data class LiveTexts(
    val locale: Locale,
    val resting: String,
    /** %1$d/%2$d · %3$s (load) */
    val setLine: String,
    val warmupLine: String,
    val roundLine: String,
    /** %1$s kg × %2$d */
    val load: String,
    /** "12 lần" for a 0 kg (bodyweight) set (a plural in English). */
    val loadBodyweight: (Int) -> String,
    /** %1$s (exercise) · %2$s (set line) */
    val restNext: String,
    val restNothingNext: String,
    /** Sets done: %1$d/%2$d */
    val setsDone: String,
    val emptySession: String,
    /** %1$d/%2$d */
    val chipSet: String,
    val chipRound: String,
    /** W2-G — %1$d (the working set it continues), %3$s load. */
    val dropLine: String = "Drop set · %3\$s",
) {
    companion object {
        fun from(context: Context, english: Boolean) = LiveTexts(
            locale = Locale.forLanguageTag(if (english) "en" else "vi"),
            resting = context.getString(R.string.w1b_live_resting),
            setLine = context.getString(R.string.w1b_live_set_line),
            warmupLine = context.getString(R.string.w1b_live_warmup_line),
            roundLine = context.getString(R.string.w1b_live_round_line),
            load = context.getString(R.string.w1b_live_load),
            loadBodyweight = { reps -> context.resources.getQuantityString(R.plurals.w1b_live_load_bodyweight, reps, reps) },
            restNext = context.getString(R.string.w1b_live_rest_next),
            restNothingNext = context.getString(R.string.w1b_live_rest_nothing_next),
            setsDone = context.getString(R.string.w1b_live_sets_done),
            emptySession = context.getString(R.string.w1b_live_empty_session),
            chipSet = context.getString(R.string.w1b_live_chip_set),
            chipRound = context.getString(R.string.w1b_live_chip_round),
            dropLine = context.getString(R.string.w2g_live_drop_line),
        )
    }
}

/** How the notification is presented on this device. */
data class LivePresentation(
    /** API 36+: the platform ProgressStyle (segmented bar), allowed in a promoted notification. */
    val useProgressStyle: Boolean,
    /** API 36+ and the user still allows promoted notifications for the app. */
    val requestPromoted: Boolean,
) {
    companion object {
        const val API_PROMOTED = 36

        fun of(sdkInt: Int, canPostPromoted: Boolean) = LivePresentation(
            useProgressStyle = sdkInt >= API_PROMOTED,
            requestPromoted = sdkInt >= API_PROMOTED && canPostPromoted,
        )
    }
}

/** W1-B — [WorkoutLiveState] → [LiveNotificationContent]. */
object LiveNotificationMapper {

    /** [sessionTitle] turns the stored session label ("Upper A") into the one the app shows
     * ("Thân trên A"); see `util/SessionLabelText.kt`. */
    fun map(
        state: WorkoutLiveState,
        texts: LiveTexts,
        english: Boolean,
        nowElapsedMillis: Long,
        nowWallMillis: Long,
        sessionTitle: (String) -> String = { it },
    ): LiveNotificationContent {
        val title = sessionTitle(state.sessionTitle)
        // A rest that already ran out (nobody published since, e.g. the process was killed) reads
        // as the set that follows it, never as a chronometer counting into negative time.
        val shown = if (state is WorkoutLiveState.Resting && state.restEndsAtElapsedMillis <= nowElapsedMillis) state.afterRest() else state
        val toWall = { elapsed: Long -> nowWallMillis + (elapsed - nowElapsedMillis) }
        val segments = state.blockSetCounts.filter { it > 0 }
        val progressMax = state.totalSets.coerceAtLeast(0)
        val progress = state.doneSets.coerceIn(0, progressMax)
        return when (shown) {
            is WorkoutLiveState.Resting -> LiveNotificationContent(
                title = texts.resting,
                text = shown.next?.let { texts.restNext.format(texts.locale, name(it, english), setLine(it, texts)) } ?: texts.restNothingNext,
                subText = title,
                chronometerBaseWallMillis = toWall(shown.restEndsAtElapsedMillis),
                chronometerCountDown = true,
                shortCriticalText = null,
                showRestActions = true,
                progress = progress,
                progressMax = progressMax,
                segments = segments,
                isResting = true,
            )
            is WorkoutLiveState.Working -> {
                val current = shown.current
                LiveNotificationContent(
                    title = current?.let { name(it, english) } ?: title,
                    text = when {
                        current != null -> setLine(current, texts)
                        state.totalSets == 0 -> texts.emptySession
                        else -> texts.setsDone.format(texts.locale, progress, progressMax)
                    },
                    subText = title,
                    chronometerBaseWallMillis = toWall(state.sessionStartElapsedMillis),
                    chronometerCountDown = false,
                    shortCriticalText = current?.takeUnless { it.isWarmup || it.isDrop }?.let {
                        (if (it.isSupersetRound) texts.chipRound else texts.chipSet).format(texts.locale, it.setNumber, it.setCount)
                    },
                    showRestActions = false,
                    progress = progress,
                    progressMax = progressMax,
                    segments = segments,
                    isResting = false,
                )
            }
        }
    }

    /** "Set 3/4 · 60 kg × 8", "Khởi động 1/2 · 20 kg × 10", "Drop set sau set 3 · 47,5 kg × 8",
     * "Vòng 2/3 · 12 lần". */
    fun setLine(set: LiveSetInfo, texts: LiveTexts): String {
        val load = if (set.weightKg > 0.0) {
            texts.load.format(texts.locale, formatKg(set.weightKg, texts.locale), set.reps)
        } else {
            texts.loadBodyweight(set.reps)
        }
        val template = when {
            set.isSupersetRound -> texts.roundLine
            set.isWarmup -> texts.warmupLine
            set.isDrop -> texts.dropLine
            else -> texts.setLine
        }
        return template.format(texts.locale, set.setNumber, set.setCount, load)
    }

    private fun name(set: LiveSetInfo, english: Boolean): String =
        if (english && set.exerciseNameEn.isNotBlank()) set.exerciseNameEn else set.exerciseNameVi

    /** "62,5" in Vietnamese, "62.5" in English, "60" for a whole number. */
    fun formatKg(kg: Double, locale: Locale): String {
        val tenths = (kg * 10).roundToLong()
        return if (tenths % 10 == 0L) (tenths / 10).toString() else String.format(locale, "%.1f", tenths / 10.0)
    }
}
