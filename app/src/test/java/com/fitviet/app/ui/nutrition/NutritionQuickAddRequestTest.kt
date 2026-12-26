package com.fitviet.app.ui.nutrition

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionQuickAddRequestTest {
    @Test
    fun `a request is consumed exactly once`() {
        NutritionQuickAddRequest.consume()
        assertFalse(NutritionQuickAddRequest.consume())
        NutritionQuickAddRequest.request()
        NutritionQuickAddRequest.request()
        assertTrue(NutritionQuickAddRequest.consume())
        assertFalse(NutritionQuickAddRequest.consume())
    }
}
