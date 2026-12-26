package com.fitviet.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ShareTextTest {
    @Test
    fun `joins headline, stats, PR line and footer one per line`() {
        val text = buildSessionShareText(
            headline = "Vừa hoàn thành buổi tập: Ngực + Tay sau 💪",
            stats = "12 set · 3.450 kg · 42:10 · ~280 kcal",
            prLine = "PR MỚI · BENCH PRESS 80 KG",
            footer = "Tập cùng FitViet",
        )
        assertEquals(
            "Vừa hoàn thành buổi tập: Ngực + Tay sau 💪\n12 set · 3.450 kg · 42:10 · ~280 kcal\nPR MỚI · BENCH PRESS 80 KG\nTập cùng FitViet",
            text,
        )
    }

    @Test
    fun `omits the PR line when the session set no record`() {
        assertEquals("A\nB\nC", buildSessionShareText(headline = "A", stats = "B", prLine = null, footer = "C"))
        assertEquals("A\nB\nC", buildSessionShareText(headline = "A", stats = "B", prLine = "  ", footer = "C"))
    }
}
