package com.fitviet.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VietnameseTextTest {
    @Test
    fun `strips tone marks and lowercases`() {
        assertEquals("pho bo", VietnameseText.normalize("Phở bò"))
        assertEquals("uc ga", VietnameseText.normalize("Ức gà"))
        assertEquals("banh mi thit nuong", VietnameseText.normalize("Bánh mì thịt nướng"))
        assertEquals("ca phe sua da", VietnameseText.normalize("Cà phê sữa đá"))
    }

    @Test
    fun `maps d with stroke in both cases`() {
        assertEquals("dau hu", VietnameseText.normalize("Đậu hũ"))
        assertEquals("dua do", VietnameseText.normalize("đũa ĐỎ"))
    }

    @Test
    fun `handles precomposed and decomposed input alike`() {
        val decomposed = "Pho\u031B\u0309 bo\u0300" // "Phở bò" typed with combining marks
        assertEquals(VietnameseText.normalize("Phở bò"), VietnameseText.normalize(decomposed))
    }

    @Test
    fun `collapses and trims whitespace`() {
        assertEquals("com tam suon", VietnameseText.normalize("  Cơm   tấm\tsườn "))
        assertEquals("", VietnameseText.normalize("   "))
    }

    @Test
    fun `plain ASCII is unchanged except case`() {
        assertEquals("whey protein 2", VietnameseText.normalize("Whey Protein 2"))
    }

    @Test
    fun `matches every query word in any order without accents`() {
        val name = VietnameseText.normalize("Phở bò tái chín")
        assertTrue(VietnameseText.matches(name, "pho"))
        assertTrue(VietnameseText.matches(name, "bò phở"))
        assertTrue(VietnameseText.matches(name, "TAI"))
        assertTrue(VietnameseText.matches(name, ""))
        assertFalse(VietnameseText.matches(name, "pho ga"))
    }

    @Test
    fun `legacy normalizeVietnamese matches the new helper`() {
        assertEquals(VietnameseText.normalize("Ức gà luộc"), normalizeVietnamese("Ức gà luộc"))
    }
}
