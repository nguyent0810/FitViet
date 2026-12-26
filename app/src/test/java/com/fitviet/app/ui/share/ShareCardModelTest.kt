package com.fitviet.app.ui.share

import com.fitviet.app.domain.MuscleGroup
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareCardModelTest {
    private val date = LocalDate.of(2026, 12, 26)

    private fun input(
        title: String = "Thân trên A",
        volume: Double = 12_450.0,
        reps: Int = 186,
        prs: List<SharePr> = emptyList(),
        muscles: List<MuscleGroup> = listOf(MuscleGroup.CHEST),
        streak: Int = 3,
        duration: Int = 3_480,
    ) = ShareCardInput(title, date, duration, volume, 22, reps, prs, muscles, streak)

    @Test
    fun `short names are kept as they are`() {
        assertEquals("Thân trên A", ShareCardModel.from(input()).title)
    }

    @Test
    fun `a long session name is cut at a word boundary with an ellipsis`() {
        val model = ShareCardModel.from(input(title = "Ngày Chân Siêu Nặng Ưu Tiên Mông Đùi Sau Và Bắp Chân"))
        assertTrue(model.title.endsWith("…"))
        assertTrue(model.title.codePointCount(0, model.title.length) <= ShareCardModel.MAX_TITLE_CHARS)
        assertEquals("Ngày Chân Siêu Nặng Ưu Tiên…", model.title)
    }

    @Test
    fun `a long word without spaces is cut hard`() {
        val cut = ShareCardModel.shorten("A".repeat(50), 10)
        assertEquals("AAAAAAAAA…", cut)
    }

    @Test
    fun `decomposed Vietnamese is normalised so marks are never split from their letter`() {
        val decomposed = java.text.Normalizer.normalize("Đẩy ngực ngang với tạ đòn rất nặng", java.text.Normalizer.Form.NFD)
        val cut = ShareCardModel.shorten(decomposed, 12)
        assertEquals("Đẩy ngực…", cut)
    }

    @Test
    fun `whitespace runs collapse`() {
        assertEquals("Thân trên A", ShareCardModel.shorten("  Thân   trên\nA ".trim(), 30))
    }

    @Test
    fun `zero PRs hides the PR template and falls back to the summary`() {
        val model = ShareCardModel.from(input(prs = emptyList()))
        assertFalse(model.hasPr)
        assertEquals(listOf(ShareTemplate.SUMMARY, ShareTemplate.MINIMAL), model.availableTemplates)
        assertEquals(ShareTemplate.SUMMARY, model.coerce(ShareCardStyle(template = ShareTemplate.PR)).template)
        assertEquals(ShareTemplate.MINIMAL, model.coerce(ShareCardStyle(template = ShareTemplate.MINIMAL)).template)
    }

    @Test
    fun `at most three PRs, heaviest first, the rest counted`() {
        val prs = listOf(SharePr("Kéo xô", 60.0), SharePr("Đẩy ngực", 82.5), SharePr("Đẩy vai", 35.0), SharePr("Gánh đùi", 100.0), SharePr("Cuốn tay", 15.0))
        val model = ShareCardModel.from(input(prs = prs))
        assertEquals(listOf("Gánh đùi", "Đẩy ngực", "Kéo xô"), model.prs.map { it.exerciseName })
        assertEquals(2, model.morePrs)
        assertEquals("Gánh đùi", model.topPr?.exerciseName)
        assertEquals(ShareTemplate.entries, model.availableTemplates)
    }

    @Test
    fun `PR exercise names are shortened too`() {
        val model = ShareCardModel.from(input(prs = listOf(SharePr("Đạp đùi máy nghiêng 45 độ biên độ đầy đủ", 180.0))))
        assertTrue(model.prs.single().exerciseName.length <= ShareCardModel.MAX_EXERCISE_CHARS)
        assertTrue(model.prs.single().exerciseName.endsWith("…"))
    }

    @Test
    fun `blank or empty PRs are dropped`() {
        val model = ShareCardModel.from(input(prs = listOf(SharePr(" ", 50.0), SharePr("Hít xà", 0.0, reps = null))))
        assertFalse(model.hasPr)
    }

    @Test
    fun `a bodyweight session leads with reps, not 0 kg`() {
        val model = ShareCardModel.from(input(volume = 0.0, reps = 214, prs = listOf(SharePr("Hít xà sấp tay", 0.0, reps = 14))))
        assertEquals(HeadlineStat.REPS, model.headline)
        assertEquals(214, model.totalReps)
        assertTrue(model.topPr!!.isBodyweight)
        assertEquals(14, model.topPr!!.reps)
    }

    @Test
    fun `a loaded session leads with volume`() {
        assertEquals(HeadlineStat.VOLUME, ShareCardModel.from(input()).headline)
    }

    @Test
    fun `bodyweight PR sorts after weighted PRs and by reps among themselves`() {
        val model = ShareCardModel.from(input(prs = listOf(SharePr("Hít xà", 0.0, 10), SharePr("Chống đẩy", 0.0, 40), SharePr("Đẩy ngực", 60.0))))
        assertEquals(listOf("Đẩy ngực", "Chống đẩy", "Hít xà"), model.prs.map { it.exerciseName })
    }

    @Test
    fun `duration rounds to whole minutes and a streak of zero is hidden`() {
        val model = ShareCardModel.from(input(duration = 3_510, streak = 0))
        assertEquals(59, model.durationMinutes)
        assertNull(model.weekStreak)
        assertEquals(3, ShareCardModel.from(input(streak = 3)).weekStreak)
    }

    @Test
    fun `muscles are distinct and capped at four`() {
        val muscles = listOf(MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.CHEST, MuscleGroup.LEGS, MuscleGroup.ABS, MuscleGroup.BICEPS)
        assertEquals(listOf(MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.LEGS, MuscleGroup.ABS), ShareCardModel.from(input(muscles = muscles)).muscles)
    }

    @Test
    fun `negative inputs never reach the card`() {
        val model = ShareCardModel.from(input(volume = -5.0, reps = -1, duration = -60))
        assertEquals(0.0, model.totalVolumeKg, 0.0)
        assertEquals(0, model.totalReps)
        assertEquals(0, model.durationMinutes)
    }

    @Test
    fun `a single-record card uses the PR template's content`() {
        val model = ShareCardModel.forRecord(SharePr("Đẩy ngực ngang", 82.5), date, weekStreak = 4)
        assertTrue(model.hasPr)
        assertEquals("Đẩy ngực ngang", model.title)
        assertEquals(0, model.durationMinutes)
    }

    @Test
    fun `the card model has no body weight field`() {
        val fields = ShareCardModel::class.java.declaredFields.map { it.name.lowercase() } +
            ShareCardInput::class.java.declaredFields.map { it.name.lowercase() }
        assertTrue(fields.none { "bodyweight" in it || "bodymass" in it || it == "weightkg" })
    }

    @Test
    fun `both ratios render 1080 px wide`() {
        assertEquals(1080, ShareRatio.STORY.widthPx)
        assertEquals(1920, ShareRatio.STORY.heightPx)
        assertEquals(1080, ShareRatio.POST.widthPx)
        assertEquals(1350, ShareRatio.POST.heightPx)
    }
}
