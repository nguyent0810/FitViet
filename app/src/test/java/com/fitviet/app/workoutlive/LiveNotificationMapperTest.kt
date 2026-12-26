package com.fitviet.app.workoutlive

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveNotificationMapperTest {

    private val vi = LiveTexts(
        locale = Locale.forLanguageTag("vi"),
        resting = "Đang nghỉ",
        setLine = "Set %1\$d/%2\$d · %3\$s",
        warmupLine = "Khởi động %1\$d/%2\$d · %3\$s",
        roundLine = "Vòng %1\$d/%2\$d · %3\$s",
        load = "%1\$s kg × %2\$d",
        loadBodyweight = { "$it lần" },
        restNext = "Tiếp theo: %1\$s · %2\$s",
        restNothingNext = "Sau đó: thêm bài hoặc kết thúc buổi",
        setsDone = "Set đã xong: %1\$d/%2\$d",
        emptySession = "Thêm bài để bắt đầu",
        chipSet = "Set %1\$d/%2\$d",
        chipRound = "Vòng %1\$d/%2\$d",
        dropLine = "Drop set sau set %1\$d · %3\$s",
    )
    private val en = vi.copy(
        locale = Locale.ENGLISH,
        resting = "Resting",
        warmupLine = "Warm-up %1\$d/%2\$d · %3\$s",
        loadBodyweight = { if (it == 1) "1 rep" else "$it reps" },
        restNext = "Next: %1\$s · %2\$s",
    )

    private val bench = LiveSetInfo("Đẩy ngực tạ đòn", "Barbell bench press", setNumber = 3, setCount = 4, weightKg = 60.0, reps = 8)

    // elapsedRealtime 1 000 000 ↔ wall clock 1 700 000 000 000.
    private val nowElapsed = 1_000_000L
    private val nowWall = 1_700_000_000_000L

    private fun working(current: LiveSetInfo?, done: Int = 6, total: Int = 14) = WorkoutLiveState.Working(
        sessionTitle = "Thân trên A",
        doneSets = done,
        totalSets = total,
        blockSetCounts = listOf(4, 4, 6),
        sessionStartElapsedMillis = nowElapsed - 20 * 60_000L,
        current = current,
    )

    private fun resting(next: LiveSetInfo?, endsIn: Long = 45_000L) = WorkoutLiveState.Resting(
        sessionTitle = "Thân trên A",
        doneSets = 6,
        totalSets = 14,
        blockSetCounts = listOf(4, 4, 6),
        sessionStartElapsedMillis = nowElapsed - 20 * 60_000L,
        restEndsAtElapsedMillis = nowElapsed + endsIn,
        restTotalSeconds = 60,
        next = next,
    )

    private fun map(state: WorkoutLiveState, texts: LiveTexts = vi, english: Boolean = false) =
        LiveNotificationMapper.map(state, texts, english, nowElapsed, nowWall)

    @Test
    fun `working shows the exercise as title and the set line as text`() {
        val content = map(working(bench))
        assertEquals("Đẩy ngực tạ đòn", content.title)
        assertEquals("Set 3/4 · 60 kg × 8", content.text)
        assertEquals("Thân trên A", content.subText)
        assertFalse(content.isResting)
        assertFalse(content.showRestActions)
    }

    @Test
    fun `working counts the session time up from its start`() {
        val content = map(working(bench))
        assertFalse(content.chronometerCountDown)
        assertEquals(nowWall - 20 * 60_000L, content.chronometerBaseWallMillis)
    }

    @Test
    fun `working chip shows the set, warm-ups leave the chip to the chronometer`() {
        assertEquals("Set 3/4", map(working(bench)).shortCriticalText)
        assertNull(map(working(bench.copy(isWarmup = true, setNumber = 1, setCount = 2))).shortCriticalText)
    }

    @Test
    fun `progress follows logged sets with one segment per block`() {
        val content = map(working(bench, done = 6, total = 14))
        assertEquals(6, content.progress)
        assertEquals(14, content.progressMax)
        assertEquals(listOf(4, 4, 6), content.segments)
    }

    @Test
    fun `decimal weights use the vietnamese comma and english dot`() {
        val set = bench.copy(weightKg = 62.5)
        assertEquals("Set 3/4 · 62,5 kg × 8", map(working(set)).text)
        assertEquals("Set 3/4 · 62.5 kg × 8", map(working(set), en, english = true).text)
    }

    @Test
    fun `a bodyweight set shows reps only`() {
        val pullUp = LiveSetInfo("Hít xà", "Pull-up", 1, 3, weightKg = 0.0, reps = 10)
        assertEquals("Set 1/3 · 10 lần", map(working(pullUp)).text)
        assertEquals("Set 1/3 · 10 reps", map(working(pullUp), en, english = true).text)
        assertEquals("Set 1/3 · 1 rep", map(working(pullUp.copy(reps = 1)), en, english = true).text)
    }

    @Test
    fun `warm-ups and superset rounds have their own labels`() {
        assertEquals("Khởi động 1/2 · 20 kg × 10", map(working(bench.copy(isWarmup = true, setNumber = 1, setCount = 2, weightKg = 20.0, reps = 10))).text)
        val round = bench.copy(isSupersetRound = true, setNumber = 2, setCount = 3)
        assertEquals("Vòng 2/3 · 60 kg × 8", map(working(round)).text)
        assertEquals("Vòng 2/3", map(working(round)).shortCriticalText)
    }

    @Test
    fun `a drop set names its top set and shows no status chip`() {
        val drop = bench.copy(isDrop = true, setNumber = 3, setCount = 4, weightKg = 47.5)
        assertEquals("Drop set sau set 3 · 47,5 kg × 8", map(working(drop)).text)
        assertNull(map(working(drop)).shortCriticalText)
    }

    @Test
    fun `english uses the english exercise name, falling back to vietnamese`() {
        assertEquals("Barbell bench press", map(working(bench), en, english = true).title)
        assertEquals("Đẩy ngực tạ đòn", map(working(bench.copy(exerciseNameEn = "")), en, english = true).title)
    }

    @Test
    fun `nothing to log shows progress, an empty session invites adding an exercise`() {
        val done = map(working(current = null, done = 14, total = 14))
        assertEquals("Thân trên A", done.title)
        assertEquals("Set đã xong: 14/14", done.text)
        assertEquals("Thêm bài để bắt đầu", map(working(current = null, done = 0, total = 0)).text)
        assertNull(done.shortCriticalText)
    }

    @Test
    fun `resting counts down to the deadline and offers the two actions`() {
        val content = map(resting(bench))
        assertEquals("Đang nghỉ", content.title)
        assertEquals("Tiếp theo: Đẩy ngực tạ đòn · Set 3/4 · 60 kg × 8", content.text)
        assertTrue(content.chronometerCountDown)
        assertEquals(nowWall + 45_000L, content.chronometerBaseWallMillis)
        assertTrue(content.showRestActions)
        assertTrue(content.isResting)
        // The promoted chip shows the countdown itself.
        assertNull(content.shortCriticalText)
    }

    @Test
    fun `resting with nothing after it says what to do next`() {
        assertEquals("Sau đó: thêm bài hoặc kết thúc buổi", map(resting(next = null)).text)
    }

    @Test
    fun `a rest that already ran out renders as the next set, never a negative countdown`() {
        val content = map(resting(bench, endsIn = -5_000L))
        assertFalse(content.isResting)
        assertFalse(content.chronometerCountDown)
        assertFalse(content.showRestActions)
        assertEquals("Đẩy ngực tạ đòn", content.title)
        assertEquals("Set 3/4 · 60 kg × 8", content.text)
    }

    @Test
    fun `a rest ending exactly now is over`() {
        assertFalse(map(resting(bench, endsIn = 0L)).isResting)
    }

    @Test
    fun `progress is clamped when counts disagree`() {
        val content = map(working(bench, done = 20, total = 14))
        assertEquals(14, content.progress)
        val empty = map(working(null, done = 0, total = 0))
        assertEquals(0, empty.progressMax)
    }

    @Test
    fun `extending a rest adds to the deadline, or to now when it already passed`() {
        val rest = resting(bench, endsIn = 10_000L)
        val extended = rest.extendedBy(15_000L, nowElapsed)
        assertEquals(nowElapsed + 25_000L, extended.restEndsAtElapsedMillis)
        assertEquals(75, extended.restTotalSeconds)
        val late = resting(bench, endsIn = -3_000L).extendedBy(15_000L, nowElapsed)
        assertEquals(nowElapsed + 15_000L, late.restEndsAtElapsedMillis)
    }

    @Test
    fun `skipping a rest keeps the session and shows the next set`() {
        val after = resting(bench).afterRest()
        assertEquals(bench, after.current)
        assertEquals(6, after.doneSets)
        assertEquals("Thân trên A", after.sessionTitle)
    }

    @Test
    fun `promotion is requested only on API 36+ when the user allows it`() {
        assertEquals(LivePresentation(useProgressStyle = false, requestPromoted = false), LivePresentation.of(31, canPostPromoted = true))
        assertEquals(LivePresentation(useProgressStyle = false, requestPromoted = false), LivePresentation.of(35, canPostPromoted = true))
        assertEquals(LivePresentation(useProgressStyle = true, requestPromoted = true), LivePresentation.of(36, canPostPromoted = true))
        assertEquals(LivePresentation(useProgressStyle = true, requestPromoted = false), LivePresentation.of(36, canPostPromoted = false))
        assertEquals(LivePresentation(useProgressStyle = true, requestPromoted = true), LivePresentation.of(37, canPostPromoted = true))
    }

    @Test
    fun `the session title is shown the way the app names it`() {
        val upper = working(bench).copy(sessionTitle = "Upper A")
        val content = LiveNotificationMapper.map(upper, vi, false, nowElapsed, nowWall) { if (it == "Upper A") "Thân trên A" else it }
        assertEquals("Thân trên A", content.subText)
        val empty = LiveNotificationMapper.map(working(null).copy(sessionTitle = "Upper A"), vi, false, nowElapsed, nowWall) { "Thân trên A" }
        assertEquals("Thân trên A", empty.title)
    }

    @Test
    fun `kg formatting drops a whole number's decimal`() {
        assertEquals("60", LiveNotificationMapper.formatKg(60.0, Locale.ENGLISH))
        assertEquals("1,3", LiveNotificationMapper.formatKg(1.25, Locale.forLanguageTag("vi")))
        assertEquals("102.5", LiveNotificationMapper.formatKg(102.5, Locale.ENGLISH))
    }
}
